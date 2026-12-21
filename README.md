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
| Fabric | `electricity_through_the_ages-fabric-26.4.1-0.2.2.jar` (also needs Fabric API) |
| NeoForge | `electricity_through_the_ages-neoforge-26.4.1-0.2.2.jar` |
| Forge | `electricity_through_the_ages-forge-26.4.1-0.2.2.jar` |

Quilt is not supported on Minecraft 26.4.1 right now.

## Quick survival progression

1. **Handbook:** Craft the **Electrician's Handbook** from a book, a copper ingot, and paper. It covers recipes, materials, basic electricity training, ore depths, batteries, and generators.
2. **Ore:** Mine **Voltaite ore** or **Deepslate Voltaite ore** with an iron pickaxe to get Raw Voltaite (Silk Touch drops the ore block).
3. **Smelting or crushing:** Smelt or blast the ore, raw ore, or dust into Voltaite ingots, or run it through a powered **Ore Crusher** for double output (1 raw ore → 2 dust → 2 ingots).
4. **Plates and wires:** Early on, use the **Engineer's Hammer** (1 ingot → 1 plate) and **Wire Cutters** (1 plate → 2 wires).
5. **Voltaic Bench:** Upgrade to the **Voltaic Bench** for better yields (1 ingot → 2 plates, 1 plate → 3 wires).
6. **Power:** Build batteries, generators, and wire networks, then use transformers to step AC voltage up for long-distance lines and back down for your machines. Right-click a machine, or use the multimeter, to read the circuit.

All blocks and items appear in the **Electricity Through the Ages** Creative tab and in Creative search.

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
