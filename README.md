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
| Fabric | `electricity_through_the_ages-fabric-26.4.1-0.6.0.jar` (also needs Fabric API) |
| NeoForge | `electricity_through_the_ages-neoforge-26.4.1-0.6.0.jar` |
| Forge | `electricity_through_the_ages-forge-26.4.1-0.6.0.jar` |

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

1. **Handbook:** Craft the **Electrician's Handbook** from a book, a copper ingot, and paper. It has a chapter sidebar, search, a progress ladder through the five tiers, recipe cards, an ore depth chart, basic electricity training, batteries, generators, and the three cable types.

   ![Electrician's Handbook](docs/images/handbook.png)
2. **Ore:** Mine **Voltaite ore** or **Deepslate Voltaite ore** with an iron pickaxe to get Raw Voltaite (Silk Touch drops the ore block).
3. **Smelting or crushing:** Smelt or blast the ore, raw ore, or dust into Voltaite ingots, or run it through a powered **Ore Crusher** for double output (1 raw ore → 2 dust → 2 ingots).
4. **Plates and wires:** Early on, use the **Engineer's Hammer** (1 ingot → 1 plate) and **Wire Cutters** (1 plate → 2 wires).
5. **Voltaic Bench:** Upgrade to the **Voltaic Bench** for better yields (1 ingot → 2 plates, 1 plate → 3 wires).
6. **Power:** Build batteries, generators, and the matching cable, then use transformers to step AC voltage up for long-distance lines and back down for your machines. Right-click a machine, or use the multimeter, to read the circuit.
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

## Cables

The mod uses three cables that never join each other:

| Cable | Use |
| --- | --- |
| **DC cable** | Piles, batteries, dynamos, and DC machines |
| **AC single-phase cable** | Street lights and household loads, after a step-down transformer, distribution panel, or inverter |
| **AC three-phase cable** | Alternators, industrial generators, and transmission |

A newly placed cable is a straight run along the facing direction. It opens another side only when a matching cable or machine port touches that side, and power flows only on those real connections. A rectifier or inverter bridges AC and DC.

Worlds saved with older wire migrate on load: copper, insulated, rubber, and voltaite wire become DC cable, and high-voltage cable becomes three-phase cable. A legacy run that only touches single-phase ports becomes single-phase cable.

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
