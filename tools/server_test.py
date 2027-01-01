#!/usr/bin/env python3
"""Run the mod on a real dedicated server and check it from the outside.

    python3 tools/server_test.py fabric path/to/new.jar [--old path/to/0.4.0.jar] [--work DIR]

It installs the server for one loader, using the versions in gradle.properties, then:
  1. runs the built-in probe in a new world, with nuclear compatibility off and then on;
  2. with --old, builds a world with the old jar, loads it with the new jar, and restarts it;
  3. runs the built-in probe again in that upgraded world.
Needs Java 25, internet access, and accepting the Minecraft EULA (https://aka.ms/MinecraftEULA).
"""
import argparse
import gzip
import json
import os
import re
import shutil
import signal
import struct
import subprocess
import sys
import threading
import time
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
MOD = "electricity_through_the_ages"
Y = 200
failures = []


def check(ok, text):
    print(("PASS " if ok else "FAIL ") + text, flush=True)
    if not ok:
        failures.append(text)


def properties():
    lines = (ROOT / "gradle.properties").read_text().splitlines()
    return dict(line.split("=", 1) for line in lines if "=" in line and not line.startswith("#"))


def fetch(url):
    # The Forge download site refuses Python's default client name.
    return urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent": "mod-server-test"}), timeout=120)


def download(url, target):
    with fetch(url) as response, open(target, "wb") as out:
        shutil.copyfileobj(response, out)


def install(loader, home):
    """Installs a production server and returns the command that starts it."""
    p = properties()
    game = p["minecraft_version"]
    (home / "mods").mkdir(parents=True)
    (home / "eula.txt").write_text("eula=true\n")
    (home / "server.properties").write_text(
        "online-mode=false\nlevel-seed=1800\npause-when-empty-seconds=0\nview-distance=4\nmax-tick-time=-1\n")
    if loader == "fabric":
        with fetch("https://meta.fabricmc.net/v2/versions/installer") as response:
            installer = next(entry["version"] for entry in json.load(response) if entry["stable"])
        download(f"https://meta.fabricmc.net/v2/versions/loader/{game}/{p['fabric_loader_version']}/{installer}/server/jar",
                 home / "server.jar")
        api = p["fabric_version"]
        download(f"https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/{api}/fabric-api-{api}.jar",
                 home / "mods" / "fabric-api.jar")
        return ["java", "-Xmx3G", "-jar", "server.jar", "nogui"]
    if loader == "neoforge":
        version = p["neoforge_version"]
        url = f"https://maven.neoforged.net/releases/net/neoforged/neoforge/{version}/neoforge-{version}-installer.jar"
    else:
        version = f"{game}-{p['forge_version']}"
        url = f"https://maven.minecraftforge.net/net/minecraftforge/forge/{version}/forge-{version}-installer.jar"
    download(url, home / "installer.jar")
    subprocess.run(["java", "-jar", "installer.jar", "--installServer"], cwd=home, check=True,
                   stdout=subprocess.DEVNULL, timeout=900)
    (home / "user_jvm_args.txt").write_text("-Xmx3G\n")
    return ["bash", "run.sh", "--nogui"]


class Server:
    def __init__(self, command, home, label):
        self.lines = []
        self.label = label
        self.log = open(home.parent / f"{home.name}-{label}.log", "w")
        self.process = subprocess.Popen(command, cwd=home, stdin=subprocess.PIPE, stdout=subprocess.PIPE,
                                        stderr=subprocess.STDOUT, text=True, errors="replace", start_new_session=True)
        threading.Thread(target=self._read, daemon=True).start()

    def _read(self):
        for line in self.process.stdout:
            self.lines.append(line.rstrip())
            self.log.write(line)
            self.log.flush()

    def wait_line(self, pattern, start=0, timeout=30):
        end = time.time() + timeout
        index = start
        while time.time() < end:
            while index < len(self.lines):
                match = re.search(pattern, self.lines[index])
                if match:
                    return match
                index += 1
            if self.process.poll() is not None and index >= len(self.lines):
                break
            time.sleep(0.05)
        raise RuntimeError(f"{self.label}: no server line matched {pattern!r}")

    def ready(self):
        self.wait_line(r"Done \(", timeout=400)
        return self

    def ask(self, command, pattern, timeout=30):
        start = len(self.lines)
        self.process.stdin.write(command + "\n")
        self.process.stdin.flush()
        return self.wait_line(pattern, start, timeout)

    def wait_exit(self, timeout):
        try:
            self.process.wait(timeout)
        except subprocess.TimeoutExpired:
            os.killpg(self.process.pid, signal.SIGKILL)
            raise RuntimeError(f"{self.label}: the server did not stop") from None
        finally:
            errors = [line for line in self.lines if "/ERROR]" in line or "/FATAL]" in line]
            ours = [line for line in errors if "electricity" in line.lower()]
            for line in errors[:15]:
                print("  log: " + line[:300])
            check(not ours, f"{self.label}: no errors in the log that name the mod")

    def stop(self):
        self.process.stdin.write("stop\n")
        self.process.stdin.flush()
        self.wait_exit(120)

    # The machine rows built by build_rows() are at y=200 in chunk 0, 0.
    def load_rows(self):
        self.ask("forceload add 0 0", r"force loaded|forced|chunk")
        for _ in range(60):
            if self.ask(f"execute if loaded 1 {Y} 1", r"Test (passed|failed)").group(1) == "passed":
                return
            time.sleep(0.5)
        raise RuntimeError("the test chunk did not load")

    def place(self, x, z, block):
        self.ask(f"setblock {x} {Y} {z} {block}", r"Changed the block")

    def is_block(self, x, z, block):
        return self.ask(f"execute if block {x} {Y} {z} {block}", r"Test (passed|failed)").group(1) == "passed"

    def value(self, x, z, key):
        text = self.ask(f"data get block {x} {Y} {z} {key}", r"has the following block data: (.*)$").group(1)
        return text.strip('"') if key == "status" else float(text.rstrip("dDbB"))


def use_jar(home, jar):
    for old in (home / "mods").glob(f"{MOD}-*.jar"):
        old.unlink()
    dest = home / "mods" / Path(jar).name
    shutil.copy(jar, dest)
    # Release jars omit the probes. Put them back for the built-in server test.
    probes = Path(jar).with_name(Path(jar).name.replace(".jar", "-probes.jar"))
    if probes.exists():
        import zipfile
        with zipfile.ZipFile(dest, "a") as out, zipfile.ZipFile(probes) as src:
            existing = set(out.namelist())
            for info in src.infolist():
                if info.filename.endswith("/") or info.filename in existing:
                    continue
                out.writestr(info, src.read(info.filename))


def probe(command, home, label, flags=()):
    for flag in ("electricity-e2e.flag", *flags):
        (home / flag).touch()
    report = home / "electricity-e2e-report.txt"
    report.unlink(missing_ok=True)
    Server(command, home, label).wait_exit(500)
    lines = report.read_text().splitlines() if report.exists() else []
    if report.exists():
        shutil.copy(report, home.parent / f"{home.name}-{label}-report.txt")
    for line in lines:
        if line.startswith(("PASS", "FAIL", "NOTE")):
            print("  probe: " + line[:400])
    for flag in ("electricity-e2e.flag", *flags):
        (home / flag).unlink()
    check("RESULT PASS" in lines, f"{label}: built-in server probe")
    guides = [line for line in lines if " build guide " in line]
    if guides:
        check(len(guides) == 6 and all(line.startswith("PASS") for line in guides),
              f"{label}: every 3D build guide builds a structure the checker accepts ({len(guides)} controllers)")


def add_uranium(world):
    """A datapack that tags one item as uranium, which is what turns nuclear compatibility on."""
    pack = world / "datapacks" / "uranium"
    tag = pack / "data" / "c" / "tags" / "item" / "ingots" / "uranium.json"
    tag.parent.mkdir(parents=True)
    tag.write_text(json.dumps({"values": ["minecraft:iron_ingot"]}))
    shutil.copy(ROOT / "common/src/main/resources/pack.mcmeta", pack / "pack.mcmeta")


def points(world):
    """Every player's saved points. The save is a flat map, so its entries can be read without an NBT library."""
    found = {}
    for path in world.rglob("*electricity_progress*.dat"):
        data = gzip.decompress(path.read_bytes())
        for match in re.finditer(rb"\x03\x00\x24([0-9a-f-]{36})(.{4})", data, re.DOTALL):
            found[match.group(1).decode()] = struct.unpack(">i", match.group(2))[0]
    return found


def build_rows(server):
    m = MOD + ":"
    server.place(1, 1, m + "lead_acid_battery{stored:3600.0d}")
    server.place(1, 3, m + "voltaic_pile{stored:60.0d}")
    server.place(2, 3, m + "arc_lamp")
    server.place(1, 5, m + "voltaic_pile")
    server.place(2, 5, m + "dc_cable[axis=x]")
    server.place(3, 5, m + "arc_lamp")
    server.place(1, 7, m + "alternator{fuel:200000}")
    server.place(2, 7, m + "ac_three_phase_cable[axis=x]")
    server.place(3, 7, m + "ac_induction_motor")
    server.place(1, 11, "chest{Items:[{Slot:0b,id:\"" + m + "voltaite_ingot\",count:5}]}")


def check_rows(server, label):
    m = MOD + ":"
    kept = (server.is_block(1, 1, m + "lead_acid_battery") and server.is_block(1, 5, m + "voltaic_pile")
            and server.is_block(2, 5, m + "dc_cable[east=true,west=true]") and server.is_block(1, 7, m + "alternator")
            and server.is_block(2, 7, m + "ac_three_phase_cable[east=true,west=true]"))
    check(kept, f"{label}: machines and cables are still in place")
    check(server.is_block(1, 11, "chest{Items:[{Slot:0b,id:\"" + m + "voltaite_ingot\",count:5}]}"),
          f"{label}: mod items in a chest are kept")
    lamp, motor = server.value(3, 5, "status"), server.value(3, 7, "status")
    check(lamp.startswith("Running"), f"{label}: the lamp runs through DC cable: {lamp}")
    check(server.is_block(3, 5, m + "arc_lamp[lit=true]"), f"{label}: the powered lamp shines")
    check(motor.startswith("Running"), f"{label}: the motor runs through three-phase cable: {motor}")


def upgrade(command, home, old, new):
    world = home / "world"
    use_jar(home, old)
    probe(command, home, "old-version")
    before = points(world)
    check(bool(before), f"old version saved points for {len(before)} players")

    server = Server(command, home, "old-world").ready()
    server.load_rows()
    build_rows(server)
    time.sleep(6)
    print(f"NOTE old version: a battery with nothing attached went from 1 Wh to {server.value(1, 1, 'stored') / 3600:.2f} Wh")
    print(f"NOTE old version: a nearly empty voltaic pile went from 0.02 Wh to {server.value(1, 3, 'stored') / 3600:.2f} Wh")
    battery, pile = server.value(1, 1, "stored"), server.value(1, 5, "stored")
    server.stop()

    use_jar(home, new)
    server = Server(command, home, "upgraded").ready()
    server.load_rows()
    time.sleep(3)
    check_rows(server, "upgraded")
    now = server.value(1, 5, "stored")
    check(pile - 3000 < now <= pile, f"upgraded: a used pile keeps its charge: {pile:.0f} then {now:.0f} watt-seconds")
    first = server.value(1, 1, "stored")
    time.sleep(5)
    second = server.value(1, 1, "stored")
    check(first == second and first >= battery, f"upgraded: a battery alone no longer charges: {first:.0f} then {second:.0f}")

    server.ask(f"data merge block 1 {Y} 3 {{stored:60.0d}}", r"Modified block data")
    time.sleep(6)
    empty, lamp = server.value(1, 3, "stored"), server.value(2, 3, "status")
    check(empty == 0 and lamp.startswith("No power"), f"upgraded: an empty pile stays empty: {empty:.0f}, lamp {lamp}")
    check(server.is_block(2, 3, MOD + ":arc_lamp[lit=false]"), "upgraded: the unpowered lamp is dark")

    server.place(1, 9, MOD + ":steam_dynamo{fuel:200000}")
    server.place(2, 9, MOD + ":lead_acid_battery")
    server.place(1, 13, MOD + ":voltaic_pile")
    server.place(2, 13, MOD + ":knife_switch{open:1b}")
    server.place(3, 13, MOD + ":arc_lamp")
    time.sleep(5)
    charged = server.value(2, 9, "stored")
    check(charged > 0, f"upgraded: a generator charges a battery: {charged:.0f} watt-seconds")
    check(server.is_block(3, 13, MOD + ":arc_lamp[lit=false]"), "upgraded: an open switch cuts the lamp off")
    server.stop()

    server = Server(command, home, "restarted").ready()
    server.load_rows()
    time.sleep(3)
    check_rows(server, "restarted")
    check(server.value(1, 3, "stored") == 0, "restarted: the empty pile is still empty")
    check(server.value(1, 1, "stored") == second, "restarted: the battery alone kept its charge")
    check(server.value(2, 9, "stored") >= charged, "restarted: the charged battery kept its charge")
    check(server.value(2, 13, "open") == 1, "restarted: the open switch is still open")
    server.stop()

    probe(command, home, "probe-in-upgraded-world")
    after = points(world)
    check(all(after.get(player) == value for player, value in before.items()) and len(after) > len(before),
          f"players keep their points: {len(before)} before, {len(after)} after new ones joined")


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("loader", choices=("fabric", "neoforge", "forge"))
    parser.add_argument("jar", type=Path)
    parser.add_argument("--old", type=Path)
    parser.add_argument("--work", type=Path, default=ROOT / "build" / "server-test")
    args = parser.parse_args()
    home = (args.work / args.loader).resolve()
    shutil.rmtree(home, ignore_errors=True)
    command = install(args.loader, home)
    world = home / "world"

    use_jar(home, args.jar)
    probe(command, home, "nuclear-off")
    shutil.rmtree(world)
    add_uranium(world)
    probe(command, home, "nuclear-on", ("electricity-e2e-nuclear.flag",))
    shutil.rmtree(world)
    if args.old:
        upgrade(command, home, args.old, args.jar)

    print(f"{args.loader}: {len(failures)} failed checks" if failures else f"{args.loader}: all checks passed")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
