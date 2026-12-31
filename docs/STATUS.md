# Version 0.7.0 status

Checked on 31 December 2026 against Minecraft 26.4.1 and Java 25.

- Separate DC (+/−) and AC (L1, L2, L3, N) wires, several per block in lanes, with thin, medium, and thick gauges rated by voltage. 0.6.0 cables load as legacy bundled cables.
- New phase converter, isolation transformer, and DC-DC converter; step-up transformer taps.
- Station screen with recipe cards, search, and an All/Have filter; ghost outlines for incomplete multiblocks; advancement tab; config file; optional JEI and Jade support on Fabric and NeoForge.
- Dedicated servers on Fabric, NeoForge, and Forge passed all 323 built-in checks each, including loading a 0.6.0 world. With JEI and Jade installed, Fabric and NeoForge passed all 83 checks.

# Version 0.6.0 status

Checked on 25 December 2026 against Minecraft 26.4.1 and Java 25. Fabric, NeoForge, and Forge build, and the engine unit tests pass (including the shared multiblock layouts in `StructuresTest`). Each loader ran `tools/server_test.py` on a production dedicated server as for 0.5.0, now with a check that builds every multiblock in its 3D guide's order for each of the six controllers. The Fabric and NeoForge dev clients ran off-screen under Xvfb with software OpenGL: they opened the new handbook and every build guide, checked all 32 multiblock block models load, confirmed every station and machine screen registered, and saved screenshots. The Forge dev client does not start in this workspace (a module conflict in the dev run, not in the jar), so the Forge client fix for frozen client registries is the same as the verified NeoForge one but was not seen running.

# Version 0.5.0 status

Checked on 24 December 2026 against Minecraft 26.4.1 and Java 25. Fabric, NeoForge, and Forge build, and the engine unit tests pass. Each loader ran `tools/server_test.py` on a production dedicated server: the built-in probe with nuclear compatibility off and on, a world made with the released 0.4.0 jar loaded with 0.5.0 and restarted, and the probe again in that upgraded world. The results are in the 0.5.0 release notes. The new sounds and animated faces are client-side and were checked as files, not heard or seen in a running client.

- Running generators have real animated faces. Before, each running face was one frame, so nothing moved. Each generator family now has its own face: turning flywheels and water wheels, spinning windmill and turbine blades, pumping engine pistons, a flickering firebox, shimmering solar panels, and a glowing reactor core.
- The mod has its own sounds: generator hum, dynamo whir, steam engine, engine, turbine, sparks, hand crank, electric bell, and breaker trip, each with a subtitle. They are original sound effects made for the mod.

- Batteries no longer charge themselves, and single-use cells run down.
- The charging station is a machine again. It was built as a crafting station by mistake.
- Batteries, cells, charging stations, and wireless pads keep their charge when they are broken.
- Generators save their fuel while no machine or battery takes their power.
- Points from running machines return every hour. Placing the same kind of block again earns nothing. Both are saved with the world.
- Each network is solved once per cycle instead of being searched by every block. Up to 16,384 blocks are solved together, up from 256. A larger network is solved in pieces, and no block is processed twice.
- Machines share power. If each gets less than half of what it needs, they stop with "Not enough power".
- New behavior: electric furnace, motors, lamps, distribution box, charging station, wireless pad, portable battery, switch, fuses, breaker, surge protector, and separate fuels.
- Generators that burn fuel have a fuel slot. The ore crusher and electric furnace have an input and an output slot. Hoppers fill and empty them, and breaking the machine drops what is inside. The pipes of other mods are not tested.
- The electric bell, voltage regulator, grid controller, and sensor now have an effect. The original design never said what they do, so these effects are guesses based on their names, recipes, and cable types. Section 12 of the design lists them.
- The electric furnace uses the game's smelting recipes instead of a fixed list, so it smelts items from other mods.

# Version 0.4.0 status

Checked on 23 December 2026 against Minecraft 26.4.1 and Java 25.

## Builds

- Engine unit tests cover electricity math, distance loss, transformer step-up and step-down, tier levels, battery and generator progression, handbook text, alternate recipe cost, and nuclear compatibility staying off without another mod.
- Fabric, NeoForge, and Forge compile and produce 0.4.0 jars.

## End-to-end server tests

Each loader ran a dedicated-server probe with nuclear compatibility off and on, then loaded a 0.3.0 world. The probe kept the 0.3.0 checks and added oriented cable placement, the three cable types, and legacy cable migration.

| Loader | Nuclear off | Nuclear on | 0.3.0 world |
| --- | --- | --- | --- |
| Fabric development server | Pass | Pass | Pass |
| NeoForge development server | Pass | Pass | Pass |
| Forge production server | Pass | Pass | Pass |

On every passing run:

- Every registered block and item had an English name. None fell back to a raw `item.` or `block.` key.
- The creative tab title was `Electricity Through the Ages`, and all 102 items were in the tab.
- An isolated DC cable stayed a straight run. A straight run connected only along the line. A T-junction opened and closed again when the branch was removed.
- DC cable and three-phase cable did not connect. A street light ran on single-phase cable and rejected three-phase cable.
- A voltaic pile powered an arc lamp through DC cable. An alternator powered an induction motor through three-phase cable. A step-down transformer fed a street light through single-phase cable. An inverter and a rectifier bridged DC and single-phase AC.
- Legacy copper wire placed by the probe migrated to DC cable and powered the lamp.
- A 0.3.0 world with copper wire and high-voltage cable loaded. The copper wire became DC cable, and the high-voltage cable became three-phase cable. The voltaic pile, arc lamp, alternator, and induction motor stayed in place.
- With the nuclear datapack loaded, the reactor heated a steam turbine to AC 1000 V. Without it, nuclear compatibility stayed off.
- The earlier transformer, battery, station, ore, crafting, and multiblock checks still passed.

Forge was tested with the built jar on a production Forge 26.4.1-68.0.1 server.

## Handbook, station, and world screens

A Fabric client ran at 854×480 on the virtual display and joined a gallery server.

- The item wall showed the creative items, including DC cable, single-phase cable, and three-phase cable.
- Placed blocks showed the industrial machines, benches, batteries, and the three cable runs. DC, single-phase, and three-phase cables rendered as thin runs with distinct stripe colors, and a DC run did not join a neighboring three-phase cable.
- Running generators and multiblocks showed lit faces, smoke, and steam.
- The Voltaic Bench screen showed `Level 44 / needs 0` and `1 / 21  2 Voltaite Plate`.
- The Electrician's Handbook showed the Cables and phases page and the ore page.
- The steam turbine machine screen showed RUNNING, fuel ticks, AC 1000 V, and that the turbine was assembled.

## In the game

- Cables place as a straight run along the facing axis and open only the arms that touch a compatible cable or machine port.
- DC cable, single-phase cable, and three-phase cable have separate models, tooltips, recipes, and handbook text.
- Worlds saved by 0.3.0 migrate old wire and high-voltage cable to the matching new cable.
- Machines, benches, solar panels, and multiblock parts keep the industrial models from 0.3.0, with the 0.4.0 texture pass. Many machines still read as cubes with detailed faces.

## Quilt

Quilt Loader 0.31.0-beta.9 still cannot load this mod on Minecraft 26.4.1 with stock Fabric API 0.170.0+26.4.1, for the same Fabric Loader version mismatch recorded for 0.2.1. Use Fabric, NeoForge, or Forge on 26.4.1.

## Still unfinished

- Rubber comes from smelting a slimeball. The rubber tree is later work.
- Grid tie-in blocks for other mods' energy systems are later work.
- Shocks and fires are not enabled.
- Textures are original 16x16 industrial patterns.
- This mod is on GitHub Releases. It is not on Modrinth or CurseForge.
