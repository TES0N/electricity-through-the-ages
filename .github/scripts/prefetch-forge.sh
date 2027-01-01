#!/usr/bin/env bash
# Pre-fetch the Forge Gradle plugin's own tool jar and the Forge Maven artifacts that
# Minecraft Mavenizer needs, using curl with long timeouts and retries.
#
# Why: ForgeGradle 7 and Mavenizer download from https://maven.minecraftforge.net with a
# fixed 5 second HTTP timeout and no timeout setting. When that Maven is slow, the build
# fails with "Failed to download default tool: minecraft-mavenizer-..." or
# "HttpTimeoutException" while fetching forge-...-userdev.jar. Both tools reuse a file that
# is already in their cache, so downloading those files first with curl avoids the timeout.
# Every download is checked against the SHA-1 published next to it on Forge Maven.
set -uo pipefail

FORGE_MAVEN=https://maven.minecraftforge.net
GRADLE_HOME_DIR="${GRADLE_USER_HOME:-$HOME/.gradle}"
FG_DIR="$GRADLE_HOME_DIR/caches/minecraftforge/forgegradle"
MAVENIZER_MAVEN="$FG_DIR/mavenizer/caches/maven/forge"
# curl retries timeouts and connection errors itself. A 404 is final, because some libraries in
# the Forge userdev metadata are no longer hosted on Forge Maven (for example JarJarFileSystems
# 0.4.2) and Mavenizer gets those elsewhere. Other HTTP errors are retried by download().
CURL=(curl --proto '=https' --tlsv1.2 --silent --show-error --location
      --retry 5 --retry-delay 5 --retry-all-errors --connect-timeout 30 --max-time 600
      --write-out '%{http_code}')

# download <url> <output>: prints the HTTP status, returns 0 only for HTTP 200.
download() {
  local url="$1" out="$2" code="" attempt
  for attempt in 1 2 3 4; do
    # Forge Maven sits behind a CDN that has been seen caching a 404 for a file that exists.
    # A unique query string skips that cached answer; the SHA-1 check still verifies the file.
    code="$("${CURL[@]}" --output "$out" "$url?ci=$RANDOM$attempt$$")"
    if [ "$code" = 200 ]; then echo "$code"; return 0; fi
    case "$code" in
      404|403|401) echo "$code"; return 22 ;;
    esac
    [ "$attempt" -lt 4 ] && sleep $((attempt * 10))
  done
  echo "${code:-000}"
  return 1
}

prop() { grep -E "^$1=" gradle.properties | head -1 | cut -d= -f2 | tr -d '\r'; }
MC="$(prop minecraft_version)"
FV="$(prop forge_version)"
FORGE="$MC-$FV"

failed=0

# sha1_of <url>: the SHA-1 Forge Maven publishes for a file, or empty.
sha1_of() {
  local tmp code
  tmp="$(mktemp)"
  code="$(download "$1.sha1" "$tmp")"
  if [ "$code" = 200 ]; then tr -d '\r\n' < "$tmp" | cut -c1-40 | tr 'A-F' 'a-f'; fi
  rm -f "$tmp"
}

# fetch <url> <destination> [sha1]
fetch() {
  local url="$1" dest="$2" want="${3:-}" got code
  if [ -s "$dest" ]; then
    if [ -z "$want" ] || [ "$(sha1sum "$dest" | cut -d' ' -f1)" = "$want" ]; then
      return 0
    fi
    echo "Cached file has the wrong SHA-1, downloading again: $dest"
  fi
  mkdir -p "$(dirname "$dest")"
  code="$(download "$url" "$dest.part")"
  if [ "$code" != 200 ]; then
    echo "::warning::Could not download $url (HTTP $code)"
    rm -f "$dest.part"
    failed=1
    return 1
  fi
  if [ -n "$want" ]; then
    got="$(sha1sum "$dest.part" | cut -d' ' -f1)"
    if [ "$got" != "$want" ]; then
      echo "::warning::SHA-1 mismatch for $url (expected $want, got $got)"
      rm -f "$dest.part"
      failed=1
      return 1
    fi
  fi
  mv "$dest.part" "$dest"
  echo "Fetched $url"
}

# 1. The Mavenizer tool jar that ForgeGradle downloads before it runs Mavenizer.
#    ForgeGradle reads the version from its own jar, so look it up there.
plugin_jar="$(find "$GRADLE_HOME_DIR/caches/modules-2/files-2.1/net.minecraftforge/forgegradle" -name 'forgegradle-*.jar' 2>/dev/null | head -1)"
mavenizer_version=""
if [ -n "$plugin_jar" ]; then
  mavenizer_version="$(unzip -p "$plugin_jar" net/minecraftforge/gradle/internal/Tools.class 2>/dev/null \
    | tr -c '[:print:]' '\n' | grep -oE 'net\.minecraftforge:minecraft-mavenizer:[0-9][0-9A-Za-z.-]*' | head -1 | awk -F: '{print $3}')"
fi
mavenizer_version="${mavenizer_version:-0.5.21}"
tool_url="$FORGE_MAVEN/net/minecraftforge/minecraft-mavenizer/$mavenizer_version/minecraft-mavenizer-$mavenizer_version.jar"
tool_dest="$FG_DIR/tools/minecraft-mavenizer-$mavenizer_version.jar"
if fetch "$tool_url" "$tool_dest" "$(sha1_of "$tool_url")"; then
  # ForgeGradle keeps the tool only while this file records the SHA-1 of its download URL.
  printf 'url=%s\n' "$(printf '%s' "$tool_url" | sha1sum | cut -d' ' -f1)" > "$tool_dest.cache"
fi

# 2. Maven artifacts from Forge Maven, stored where Mavenizer caches them.
fetch_artifact() { # group:artifact:version[:classifier][@ext]
  local coord="$1" ext=jar
  case "$coord" in *@*) ext="${coord##*@}"; coord="${coord%@*}";; esac
  local group artifact version classifier
  IFS=: read -r group artifact version classifier <<< "$coord"
  local file="$artifact-$version${classifier:+-$classifier}.$ext"
  local path="${group//.//}/$artifact/$version/$file"
  local url="$FORGE_MAVEN/$path"
  fetch "$url" "$MAVENIZER_MAVEN/$path" "$(sha1_of "$url")" || true
}

fetch_artifact "net.minecraftforge:forge:$FORGE:userdev"
fetch_artifact "net.minecraftforge:forge:$FORGE:sources"
fetch_artifact "net.minecraftforge:forge:$FORGE:universal"

userdev="$MAVENIZER_MAVEN/net/minecraftforge/forge/$FORGE/forge-$FORGE-userdev.jar"
if [ -s "$userdev" ] && command -v python3 >/dev/null; then
  tmp="$(mktemp -d)"
  unzip -q -o "$userdev" config.json -d "$tmp"
  mapfile -t coords < <(python3 - "$tmp/config.json" <<'PY'
import json, sys
c = json.load(open(sys.argv[1]))
out = list(c.get("libraries", []))
for v in c.get("extraDependencies", {}).values():
    out += v
for key in ("mcp", "sources", "universal"):
    if isinstance(c.get(key), str):
        out.append(c[key])
bp = c.get("binpatcher", {}).get("version")
if bp:
    out.append(bp)
for coord in dict.fromkeys(out):
    print(coord)
PY
)
  rm -rf "$tmp"
  for coord in "${coords[@]}"; do fetch_artifact "$coord"; done

  # Tools named by mcp_config (decompiler, merge tool) and the extra compile libraries.
  mcp="$(unzip -p "$userdev" config.json | python3 -c 'import json,sys; print(json.load(sys.stdin).get("mcp",""))')"
  if [ -n "$mcp" ]; then
    mcp="${mcp%@*}"
    IFS=: read -r g a v _ <<< "$mcp"
    mcp_zip="$MAVENIZER_MAVEN/${g//.//}/$a/$v/$a-$v.zip"
    if [ -s "$mcp_zip" ]; then
      mapfile -t tools < <(unzip -p "$mcp_zip" config.json | python3 -c '
import json, sys
c = json.load(sys.stdin)
for f in c.get("functions", {}).values():
    if isinstance(f, dict) and "version" in f and "minecraftforge" in f.get("repo", "https://maven.minecraftforge.net"):
        print(f["version"])
for libs in c.get("libraries", {}).values():
    for lib in libs:
        print(lib)
')
      mcp_tools="$FG_DIR/mavenizer/caches/maven/mcp-tools"
      for coord in "${tools[@]}"; do
        fetch_artifact "$coord"
        case "$coord" in
          net.minecraftforge:installertools:*|net.minecraftforge:mergetool:*|org.vineflower:*)
            base="${coord%@*}"
            IFS=: read -r g a v cl <<< "$base"
            file="$a-$v${cl:+-$cl}.jar"
            path="${g//.//}/$a/$v/$file"
            if [ -s "$MAVENIZER_MAVEN/$path" ]; then
              mkdir -p "$(dirname "$mcp_tools/$path")"
              cp --update=none "$MAVENIZER_MAVEN/$path" "$mcp_tools/$path"
            fi
            ;;
        esac
      done
    fi
  fi
fi

# 3. Gradle resolves the Forge libraries through the repository that Mavenizer generates in
#    .gradle/mavenizer/repo, and falls back to Forge Maven for anything missing there. Put the
#    POM, jar and Gradle metadata of every locked Forge dependency into that repository, so a
#    slow or CDN-broken Forge Maven cannot make Gradle report them as "Could not find".
REPO_DIR="$PWD/.gradle/mavenizer/repo"
mkdir -p "$GRADLE_HOME_DIR"
# Only the Forge lockfile: its libraries are the ones served through the Mavenizer repository.
grep -v '^#' forge/gradle.lockfile | grep -v '^empty=' | cut -d= -f1 | sort -u > "$GRADLE_HOME_DIR/.etta-locked-deps" || true
while IFS=: read -r group artifact version; do
  [ -n "${version:-}" ] || continue
  # These are built by Mavenizer itself; leave them to it.
  case "$group:$artifact" in
    net.minecraftforge:forge|net.minecraft:*) continue ;;
  esac
  case "$group" in
    maven.modrinth) repos="https://api.modrinth.com/maven" ;;
    mezz.jei) repos="https://maven.blamejared.com" ;;
    *) repos="$FORGE_MAVEN https://libraries.minecraft.net https://repo.maven.apache.org/maven2" ;;
  esac
  dir="${group//.//}/$artifact/$version"
  for ext in pom jar; do
    dest="$REPO_DIR/$dir/$artifact-$version.$ext"
    [ -s "$dest" ] && continue
    for base in $repos; do
      url="$base/$dir/$artifact-$version.$ext"
      if fetch "$url" "$dest" "$(sha1_of "$url")"; then break; fi
    done
  done
  # Gradle metadata is optional; fetch it quietly from the repository that had the POM.
  dest="$REPO_DIR/$dir/$artifact-$version.module"
  if [ ! -s "$dest" ]; then
    for base in $repos; do
      url="$base/$dir/$artifact-$version.module"
      mkdir -p "$(dirname "$dest")"
      if [ "$(download "$url" "$dest.part")" = 200 ]; then mv "$dest.part" "$dest"; break; fi
      rm -f "$dest.part"
    done
  fi
done < "$GRADLE_HOME_DIR/.etta-locked-deps"
rm -f "$GRADLE_HOME_DIR/.etta-locked-deps"

# The Access Transformer fat jar is a Mavenizer tool that is not listed in the userdev metadata.
fetch_artifact "net.minecraftforge:accesstransformers:8.2.17:fatjar"

if [ "$failed" -ne 0 ]; then
  echo "::warning::Some Forge downloads failed; Gradle will try them itself."
fi
exit 0
