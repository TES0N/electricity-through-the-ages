# Electricity Through the Ages: updated design

This is the approved design, updated on 20 December 2026 with Hector Portillo's additions. The working name stays **Electricity Through the Ages**. The mineral stays **voltaite**.

Nothing in this repository is published to Modrinth or CurseForge.

## 1. The pitch

Most tech mods treat power as one number. This mod makes electricity the puzzle. Power is direct current (DC) or alternating current (AC). It has voltage, current, resistance, and frequency. Wires lose power over distance. Machines run well only on the kind of power they were built for.

Progress follows history. The player starts in 1800 with Volta's voltaic pile, which produced steady DC. Later tiers add dynamos, AC alternators and transformers, conversion between AC and DC, and modern solar, wind, batteries, and grids.

## 2. How electricity behaves

| Idea | In the game |
| --- | --- |
| DC | Steady current in one direction. Made by piles, batteries, solar panels, and dynamos. |
| AC | Current that switches direction. Made by alternators and wind turbines. Default frequency is 60 Hz. |
| Voltage | The push behind the current. Too low and a machine slows or stops. Too high and it can be damaged. |
| Current | How much electricity flows. Wires and machines have a current limit. |
| Resistance | Longer, thinner, or weaker wire holds current back and loses more power. |
| Power | Voltage times current, in watts. |
| Loss | Heat lost in the wire grows with current and distance. Raising voltage lowers current, so less is lost. |

Voltage bands:

- Low: up to 120 V. Piles, batteries, lamps, motors, household machines.
- Medium: about 1,000 V. Local AC distribution.
- High: about 10,000 V. Long-distance transmission.

Conversion:

- A transformer changes AC voltage and cannot make DC.
- A rectifier turns AC into DC.
- An inverter turns DC into AC.
- Conversion loses about 8 percent. A transformer loses about 5 percent.

The multimeter reads current type, voltage, current, and power. The Electrician's Handbook teaches the same ideas.

## 3. The five tiers

| Tier | Era | Current | Station | Level to craft or place |
| --- | --- | --- | --- | --- |
| 1 | First sources, 1800 | DC | Voltaic Bench | 0 |
| 2 | Early DC power, 1830s to 1880s | DC | Dynamo Workbench | 5 |
| 3 | AC power, 1880s to 1890s | AC | Alternator Workbench | 12 |
| 4 | Conversion, 1900s onward | AC and DC | Converter Workbench | 20 |
| 5 | Modern electricity | AC and DC | Modern Electrical Station | 30 |

Each station is built from the station before it, plus parts from that earlier tier. The Voltaic Bench is made at a normal crafting table.

Electricity level is separate from vanilla experience. It starts at 0. Points come from crafting at stations, placing machines, and from machines that are running. Idle machines give no points. Running-machine points are capped per hour. A player below the required level sees "Requires Electricity level X" when crafting or placing.

## 4. Voltaite

Voltaite is the mod's own mineral, named after Alessandro Volta.

- Voltaite ore generates in the Overworld from Y -32 to Y 48, most often from Y 0 to Y 16.
- Deepslate voltaite ore generates from Y -59 to Y 0 and drops the same raw voltaite.
- Veins are about 4 to 8 blocks. An iron pickaxe or better is required.
- Raw voltaite smelts into a voltaite ingot. Ingots become plates, wire, and coils.
- Nine ingots make a block of voltaite.

The Electrician's Handbook repeats these depths so the player knows where to mine.

## 5. Recipe book and training

The Electrician's Handbook is both a recipe book and a short course.

It shows:

- What materials to collect for each recipe, including alternate recipes.
- Basic training: DC, AC, voltage, current, resistance, frequency, conversion, and safe use.
- The Y levels of voltaite ore and deepslate voltaite ore.
- Every battery, with its year and capacity.
- Every steam, wind, solar, gas, combustion, and turbine generator, with its output and the previous machine it requires.

## 6. Batteries

Batteries follow history. Each battery after the first requires the previous battery. Capacities are game values, chosen so later batteries clearly store more.

| Battery | Year | Tier | Capacity | Voltage | Rechargeable | Requires |
| --- | --- | --- | --- | --- | --- | --- |
| Voltaic pile | 1800 | 1 | 40 Wh | 12 V | No | Nothing |
| Galvanic cell | 1800 | 1 | 120 Wh | 12 V | No | Voltaic pile |
| Daniell cell | 1836 | 2 | 400 Wh | 12 V | No | Galvanic cell |
| Lead-acid battery | 1859 | 2 | 2,000 Wh | 24 V | Yes | Daniell cell |
| Nickel-iron battery | 1901 | 3 | 4,500 Wh | 24 V | Yes | Lead-acid battery |
| Nickel-cadmium battery | 1899 | 4 | 8,000 Wh | 24 V | Yes | Nickel-iron battery |
| Nickel-metal hydride battery | 1967 | 4 | 12,000 Wh | 48 V | Yes | Nickel-cadmium battery |
| Lithium-ion battery | 1991 | 5 | 25,000 Wh | 48 V | Yes | Nickel-metal hydride battery |
| Lithium iron phosphate bank | 1996 | 5 | 60,000 Wh | 48 V | Yes | Lithium-ion battery |

All batteries store DC.

## 7. Generators

Each family has a historical line. Each later machine requires the previous machine in that family.

### Steam

| Machine | Year | Output | Requires |
| --- | --- | --- | --- |
| Steam dynamo | 1882 | DC 120 V, 800 W | Nothing in this family |
| Compound steam dynamo | 1890 | DC 240 V, 2,500 W | Steam dynamo |
| Steam turbine | 1884 design, built at tier 5 | AC 1,000 V, 8,000 W | Compound steam dynamo |

### Wind

| Machine | Year | Output | Requires |
| --- | --- | --- | --- |
| Windmill dynamo | 1887 | DC 48 V, 200 W | Nothing in this family |
| Wind alternator | 1891 | AC 240 V, 1,200 W | Windmill dynamo |
| Modern wind turbine | 1980 | AC 1,000 V, 4,000 W | Wind alternator |

### Solar

| Machine | Year | Output | Requires |
| --- | --- | --- | --- |
| Selenium solar cell | 1883 | DC 12 V, 40 W | Nothing in this family |
| Silicon solar panel | 1954 | DC 48 V, 200 W | Selenium solar cell |
| Modern solar panel | 2000 | DC 120 V, 600 W | Silicon solar panel |
| High-efficiency solar array | 2015 | DC 120 V, 1,500 W | Modern solar panel |

### Gas

| Machine | Year | Output | Requires |
| --- | --- | --- | --- |
| Early gas generator | 1860 | DC 120 V, 600 W | Nothing in this family |
| Gas engine generator | 1920 | AC 240 V, 2,200 W | Early gas generator |
| Modern gas generator | 1990 | AC 1,000 V, 6,000 W | Gas engine generator |

### Combustion

| Machine | Year | Output | Requires |
| --- | --- | --- | --- |
| Early combustion generator | 1890 | DC 120 V, 700 W | Early gas generator, as the first engine step |
| Diesel generator | 1925 | AC 240 V, 2,800 W | Early combustion generator |
| Modern combustion generator | 2000 | AC 1,000 V, 7,000 W | Diesel generator |

### Turbine

| Machine | Year | Output | Requires |
| --- | --- | --- | --- |
| Water wheel dynamo | 1882 | DC 120 V, 500 W | Nothing in this family |
| Water turbine | 1895 | AC 1,000 V, 3,500 W | Water wheel dynamo |
| Gas turbine | 1939 | AC 1,000 V, 6,500 W | Water turbine |
| Combined-cycle turbine | 1960 | AC 10,000 V, 12,000 W | Gas turbine |

Solar panels make DC. Wind turbines, after the first windmill, make AC. Steam, gas, and combustion start as DC and later drive AC machines.

Early machines stay single blocks: the voltaic pile, hand crank, voltaic bench, basic batteries, solar panels, and the ore crusher. The larger mid and late machines are multiblocks.

Cables are thin runs, not full blocks. A newly placed cable follows the facing direction. It opens another side only when a compatible cable or machine port touches that side, and power flows only on those connections. DC cable serves piles, batteries, dynamos, and DC machines. Single-phase cable serves street lights and household loads after a step-down transformer, distribution panel, or inverter. Three-phase cable serves alternators, industrial generators, and transmission. The three cables do not join each other.

- Steam turbine: a 3 by 2 by 2 frame of boiler fireboxes, steel casings, copper coil blocks, and exhaust stacks. It makes AC only after the frame is assembled.
- Diesel, gas-engine, modern combustion, and modern gas generators: a 3 by 2 by 2 frame of radiator vents, an engine block, steel casings, copper coil blocks, and exhaust pipes.
- Modern wind turbine: the hub on five steel tower posts, with clear sky above. Output rises with altitude.

Right-clicking the controller, or using an Engineer's Hammer, reports whether the machine is assembled or which block is missing. The handbook shows the layouts layer by layer.

## 8. Nuclear compatibility

This mod does not add uranium and does not require a nuclear mod.

If another installed mod adds uranium, or a known nuclear mod is loaded, the player can craft a peaceful nuclear reactor and control rods. The reactor makes heat for a steam turbine. It does not explode, and it is not a weapon. Without that other mod, the reactor recipe stays unavailable and the rest of the mod still works.

Known mod ids that turn the compatibility on include Mekanism, Bigger Reactors, NuclearCraft, Create Nuclear, Oritech, Tech Reborn, Modern Industrialization, Powah, and ReactorCraft. Any loaded mod whose id contains `nuclear` or `reactor` also counts. An item in the `c:ingots/uranium` tag counts even if the mod id is unknown.

## 9. Alternate recipes

Recipes that use voltaite have an alternate that accepts matching materials from other mods through common tags such as `c:ingots/tin` and `c:ingots/silver`. The alternate costs about twice as much, so voltaite stays the cheaper choice.

On Fabric and Quilt, the same `c:` tags are used. Fabric's conventional tags line up with those names when mods publish them.

## 10. Other mods' energy

Optional Grid Tie-In and Grid Tie-Out blocks are planned. They are not required for the mod to run. The first version keeps this mod's own DC and AC networks separate from other mods' energy numbers. Tie-in blocks are listed as remaining work.

## 11. Loaders

One shared codebase builds separate files:

- Fabric
- NeoForge
- Forge
- Quilt, using the Fabric file, because Quilt can load Fabric mods

Quilt caveat, checked 20 December 2026: Quilt Loader 0.31.0-beta.9 can start Minecraft 26.4.1, but it reports Fabric Loader 0.19.5. Fabric API 0.170.0+26.4.1 requires Fabric Loader 0.20.0 or newer, and this mod requires Fabric Loader 0.20.1 or newer, so the Fabric jar does not load on Quilt for 26.4.1. A Quilt build that still depends on stock Fabric API cannot clear that Fabric API requirement. Quilt 26.3 can load Fabric API 0.170.0+26.3, but this 26.4.1 mod does not start on 26.3. Use Fabric, NeoForge, or Forge on 26.4.1. The Fabric jar remains the Quilt file if a later Quilt Loader reports a Fabric Loader version that Fabric API accepts.

Target: Minecraft 26.4.1, Java 25.

## 12. Decisions used for the first version

The original design left some choices open. The first version uses these defaults so the mod can be built and tested:

- Name: Electricity Through the Ages.
- Mineral: voltaite.
- Levels: 0, 5, 12, 20, and 30.
- Level checks apply to both crafting and placing.
- Shocks and fires are not on yet. Fuses and current limits are part of the simulation.
- An overloaded network stops. A fuse, breaker, or surge protector opens first and cuts off only its own branch.
- Batteries drain when used, and only generators recharge them. Single-use cells run down and are renewed with a voltaite plate.
- Placing a kind of block earns points once. Points from running machines have an hourly cap.
- A DC distribution box holds a DC network at 120 V.
- An electric bell rings while it has power.
- A voltage regulator holds AC machines at their rated voltage when the supply is between 50 and 150 percent of it. Outside that range a transformer is needed.
- A grid controller switches off the biggest machines when the network is short of power or overloaded, so the rest keep running.
- A sensor gives a redstone signal for the combined charge of its DC network: 0 empty, 15 full. Without a cell or battery it gives 15 while there is DC power.
- The electric furnace uses the game's smelting recipes, so datapacks and other mods work in it.
- Combustion, gas, and steam generators have separate fuel lists.
- A machine below its rated voltage runs slower, and stops below half voltage.
- Frequency stays 60 Hz.
- Rubber is smelted from a slimeball. The rubber tree is later work.
- Energy tie-ins to other mods are later work.
- Nuclear content is peaceful generation only, and only when another mod supplies it.
- The Electrician's Handbook is the recipe book and the training book. It can be crafted on day one from a book, a copper ingot, and paper. On a dedicated server it shows the Electricity level the server sent for that player.
- Voltaite ore drops raw voltaite. A furnace or blast furnace makes one ingot. A powered ore crusher makes two dust, and each dust smelts into one ingot. An engineer's hammer and wire cutters make the first plates and wires. The Voltaic Bench makes plates and wires more efficiently.
- Each tier station opens a crafting screen. Previous and Next choose a recipe, and Craft makes the selected recipe if the player has the materials and the Electricity level.
- A peaceful reactor, when compatibility is on, heats a neighboring steam turbine. It does not add its own explosion or weapon.
