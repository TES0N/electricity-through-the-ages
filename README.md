# Electricity Through the Ages

**Electricity Through the Ages** is a progression mod for **Minecraft Java Edition** that follows the real history of electricity, from Alessandro Volta's DC voltaic pile in 1800 to modern AC and DC power grids.

Start by mining Voltaite, build your first early cells and batteries, craft plates, wires, and coils, and work your way up through historical generators (steam, wind, solar, gas, combustion, and turbines), transformers, and long-distance transmission lines. Circuits model voltage, current, resistance, frequency, and loss over distance, so how you build your network matters.

## Supported versions

| | |
| --- | --- |
| Minecraft | **26.4.1** |
| Loaders | **Fabric**, **NeoForge**, **Forge** |
| Java | 25 |

Download the jar for your loader from the [Releases](https://github.com/TES0N/electricity-through-the-ages/releases) page and drop it into your `mods` folder:

| Loader | File |
| --- | --- |
| Fabric | `electricity_through_the_ages-fabric-26.4.1-0.7.0.jar` (also needs Fabric API) |
| NeoForge | `electricity_through_the_ages-neoforge-26.4.1-0.7.0.jar` |
| Forge | `electricity_through_the_ages-forge-26.4.1-0.7.0.jar` |

Quilt is not supported on Minecraft 26.4.1 right now.

## The five tiers

Each tier follows a real era and is crafted at its own station, built from the station before it.

```mermaid
flowchart LR
    T1["<b>Tier 1 · 1800</b><br/>First sources · DC<br/>Voltaic Bench · level 0<br/>Voltaic pile, galvanic and Daniell cells, hand crank"]
    T2["<b>Tier 2 · 1831</b><br/>Early DC power · DC<br/>Dynamo Workbench · level 5<br/>Steam, water, and wind dynamos, lead-acid battery, DC motor"]
    T3["<b>Tier 3 · 1888</b><br/>AC power · AC<br/>Alternator Workbench · level 12<br/>Alternator, transformers, three-phase lines, induction motor"]
    T4["<b>Tier 4 · 1902</b><br/>Conversion · AC and DC<br/>Converter Workbench · level 20<br/>Rectifier, inverter, rotary converter, gas and diesel engines"]
    T5["<b>Tier 5 · 1954</b><br/>Modern electricity · AC and DC<br/>Modern Electrical Station · level 30<br/>Turbines, solar arrays, lithium batteries, HVDC, grid controller"]
    T1 --> T2 --> T3 --> T4 --> T5
    style T1 fill:#5c4028,color:#fff
    style T2 fill:#3a3e42,color:#fff
    style T3 fill:#34503c,color:#fff
    style T4 fill:#4a4a6a,color:#fff
    style T5 fill:#2878c8,color:#fff
```

## Quick survival progression

1. **Handbook:** Craft the **Electrician's Handbook** from a book, a copper ingot, and paper. It has a chapter sidebar, search, a progress ladder through the five tiers, recipe cards, an ore depth chart, basic electricity training, batteries, generators, wiring (separate DC and AC conductors, wire thickness, and converters), and an advancement tab that follows the tiers.

   ![Electrician's Handbook](docs/images/handbook.png)
2. **Ore:** Mine **Voltaite ore** or **Deepslate Voltaite ore** with an iron pickaxe to get Raw Voltaite (Silk Touch drops the ore block).
3. **Smelting or crushing:** Smelt or blast the ore, raw ore, or dust into Voltaite ingots, or run it through a powered **Ore Crusher** for double output (1 raw ore → 2 dust → 2 ingots).
4. **Plates and wires:** Early on, use the **Engineer's Hammer** (1 ingot → 1 plate) and **Wire Cutters** (1 plate → 2 wires).
5. **Voltaic Bench:** Upgrade to the **Voltaic Bench** for better yields (1 ingot → 2 plates, 1 plate → 3 wires).
6. **Power:** Build batteries, generators, and the matching wires (red + and black − for DC; L1, L2, L3, and neutral for AC), then use transformers to step AC voltage up for long-distance lines and back down for your machines. Right-click a machine, or use the multimeter, to read the circuit.
7. **Multiblocks:** Later machines such as the steam turbine, diesel and gas generators, and the industrial wind turbine are built from the layouts in the handbook. Each one has a 3D build guide that drops the blocks in layer by layer: click **Show me how to build** on its handbook page, or press **G** over the block in your inventory. Early machines stay single blocks.

   ![3D build guide](docs/images/build-guide.gif)

All blocks and items appear in the **Electricity Through the Ages** Creative tab and in Creative search.

## Using your power

- **Ore Crusher:** right-click with ore. A running motor against it crushes up to 32 at once.
- **Electric Furnace:** right-click with anything a normal furnace can smelt, including items from other mods, to smelt up to 8 at a time.
- **Hoppers:** a hopper can feed fuel to a generator, or items to the crusher and electric furnace, from any side. A hopper underneath the crusher or furnace takes the result out. Right-click with an empty hand to see the slots.
- **Lamps:** arc lamps and street lights shine while powered.
- **Electric bell:** rings while it has power.
- **Voltage regulator:** holds AC machines at their rated voltage at the end of a long line.
- **Grid controller:** when power runs short, switches off the biggest machines so the others keep running.
- **Sensor:** gives a redstone signal for the charge of the batteries on its DC network.
- **DC distribution box:** holds a DC network at 120 V, so batteries can run any DC machine.
- **Protection:** knife switches, fuses, circuit breakers, and surge protectors cut off their own branch.
- **Portable Battery:** refill it at a charging station or wireless pad, then empty it into any battery.
- **Fuel:** steam burns coal or wood, gas engines burn coal gas or biogas, and combustion engines burn alcohol or seed oil. The handbook lists the times.

## Sights and sounds

- Running generators show animated faces: flywheels and water wheels turn, windmill and turbine blades spin, engine pistons pump, fireboxes flicker, and solar panels shimmer.
- Generators hum, whir, chuff, chug, or whine while they run, and converters and alternators spark now and then.
- The electric bell rings like a real electric bell, breakers clack when they trip, fuses spark when they blow, and the hand crank ratchets when you turn it. Every sound has a subtitle.

## Wires

Since 0.7.0 every conductor is its own small, color-coded wire, so you plan and manage your cable runs:

| Circuit | Wires |
| --- | --- |
| **DC** | red **+** and black **−**; a DC machine needs both |
| **Single-phase AC** | one line (brown **L1**, black-with-white-stripe **L2**, or grey **L3**) plus the blue **neutral N**, or two lines (line to line) |
| **Three-phase AC** | **L1 + L2 + L3**; with the neutral it runs as wye, without it as delta. A missing line runs the machine on two phases at reduced power; with one line it does not run |

Several wires share one block, and each joins only the same wire in the same lane of the next block, so wires side by side never short. Right-click with a wire to add it; wire cutters, or sneaking with an empty hand, take one back out.

Thickness follows voltage:

| Wire | Rated up to | Per block |
| --- | --- | --- |
| Thin (LV) | 1,000 V | 4 |
| Medium (MV) | 5,000 V | 2 |
| Thick (HV) | above 5,000 V | 1 |

A wire too thin for its line shows **Insulation failure** and carries nothing.

### Power conversion

- **Step-up transformer** with taps 1:2, 1:5, or 1:10 (right-click with the engineer's hammer to change), and the **step-down transformer**.
- **Phase converter**: single-phase to three-phase.
- **Isolation transformer**: 1:1 single-phase, keeps a branch separate.
- **DC-DC converter** (buck/boost): 12, 24, 48, 120, or 240 V (hammer to change).
- **Rectifier**, **inverter**, and **rotary converter** bridge AC and DC.

A diagram of the wires and converters is in [docs/images/wiring-0.7.0.excalidraw](docs/images/wiring-0.7.0.excalidraw).

### Older worlds

Cables from 0.6.0 stay in place as **legacy bundled cables** that carry all of their circuit's wires and connect to the new wires. They no longer have recipes, and breaking one gives back the separate thin wires.

## Optional JEI and Jade support

On Fabric and NeoForge, **JEI** shows each crafting station's recipes, multiblock block counts, and wire info pages, and **Jade** shows machine status, missing-wire warnings, tap settings, and the wires in a wire block. Both are optional. JEI and Jade have no Forge builds for Minecraft 26.4.1, and EMI and WTHIT have no 26.4.1 builds yet.

## Config

`config/electricity_through_the_ages.properties` is written on first start. It sets the electricity level each tier needs and multipliers for wire loss, conversion loss, and points earned. The defaults match 0.6.0.

## Feedback, bug reports, and ideas

Players are welcome to help shape the mod! Please open an issue in the [**Issues**](https://github.com/TES0N/electricity-through-the-ages/issues) tab:

- 🐞 Found a bug or crash? Open a [**Bug report**](https://github.com/TES0N/electricity-through-the-ages/issues/new?template=bug_report.md).
- 💡 Have an idea, or want a change or update? Open a [**Feature request**](https://github.com/TES0N/electricity-through-the-ages/issues/new?template=feature_request.md).

Every request is reviewed to see whether it can be added to a future release.

## Building from source

```bash
./gradlew :engine:test :fabric:jar :neoforge:jar :forge:jar
```

The jars are written under `fabric/build/libs`, `neoforge/build/libs`, and `forge/build/libs`.

See [`docs/DESIGN.md`](docs/DESIGN.md) for the design and [`docs/STATUS.md`](docs/STATUS.md) for what this version does and does not do yet.

## License

Copyright (c) 2026 Hector Portillo (TES0N). **All rights reserved.** See [`LICENSE`](LICENSE).
