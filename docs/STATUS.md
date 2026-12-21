# Version 0.2.2 status

Checked on 21 December 2026 against Minecraft 26.4.1 and Java 25.

## Builds

- Engine unit tests cover electricity math, distance loss, transformer step-up and step-down, tier levels, battery and generator progression, handbook text, alternate recipe cost, and nuclear compatibility staying off without another mod.
- Fabric, NeoForge, and Forge compile and produce 0.2.2 jars.

## End-to-end server tests

Each loader ran a dedicated-server probe with nuclear compatibility off and on. The probe kept the 0.2.1 checks and added the survival loop: English names, the creative tab, ore loot, smelting, blasting, crafting-table recipes, hammer durability, and the powered ore crusher.

| Loader | Nuclear off | Nuclear on |
| --- | --- | --- |
| Fabric development server | Pass | Pass |
| NeoForge development server | Pass | Pass |
| Forge production server | Pass | Pass |

On every passing run:

- Every registered block and item had an English name. None fell back to a raw `item.` or `block.` key.
- The creative tab title was `Electricity Through the Ages`, the icon was the voltaite ingot, and all 96 items were in the tab and in the creative search tab.
- Voltaite ore and deepslate voltaite ore dropped raw voltaite with an iron pickaxe. Silk Touch dropped the ore block. Both ores require a pickaxe and an iron-tier tool. Every other block dropped itself.
- Smelting and blasting raw voltaite, voltaite ore, deepslate voltaite ore, and voltaite dust each produced a voltaite ingot.
- The Electrician's Handbook, Engineer's Hammer, copper plate, copper wire, and Voltaic Bench crafted from a crafting grid. Crafting a copper plate left the hammer in place with 1 durability used.
- A voltaic pile powered an ore crusher at 12 V and 24 W, and one raw voltaite became two voltaite dust.
- The earlier transformer, battery, station, and nuclear checks still passed. A long AC line stayed at 151 V and 252 W without transformers, and reached 239 V and 400 W with them.

Minecraft 26.4.1 ore loot tables use `condition` and `modifier`, matching the vanilla iron ore table. The older `conditions` and `functions` keys are not the 26.4.1 format.

Forge's development `runServer` task is still avoided. Forge was tested with the built jar on a production Forge 26.4.1-68.0.1 server. The Forge jar does not declare a Mixin config. Hammer and wire-cutter durability on Forge is restored from the crafting event, because that event fires before the crafting grid is consumed.

## Handbook and station screens

A Fabric client ran at 854×480 on the virtual display.

- The creative inventory showed the Electricity Through the Ages tab, the voltaite ingot icon, and the English name Raw Voltaite. Creative search also found Raw Voltaite and labeled it with the mod tab name.
- The Voltaic Bench screen showed `Level 5 / needs 0` and `1 / 23  2 Voltaite Plate` without cutting the text off. The panel stayed clear of the top-right chat notice.
- The Electrician's Handbook page `From ore to usable metal` showed the path from the day-one handbook through ore, smelting, the crusher, the engineer's hammer, wire cutters, and the Voltaic Bench. The page text stayed readable at 854×480.

The handbook no longer prints its pages, or a request to open the screen, in chat.

## In the game

- The creative tab lists ores and minerals, then tools and the handbook, then plates, wires, and components, then workbenches, batteries, generators, distribution and transformers, then machines and loads.
- Block items use the block name prefix, and every block and item also has an English `item.` name.
- Survival starts with the handbook from a book, a copper ingot, and paper. Plates and wires can be made with the hammer and wire cutters, then made more efficiently on the Voltaic Bench.
- Recipe unlock advancements cover the crafting, smelting, and blasting recipes.

## Quilt

Quilt Loader 0.31.0-beta.9 still cannot load this mod on Minecraft 26.4.1 with stock Fabric API 0.170.0+26.4.1, for the same Fabric Loader version mismatch recorded for 0.2.1. Use Fabric, NeoForge, or Forge on 26.4.1.

## Still unfinished

- Rubber comes from smelting a slimeball. The rubber tree is later work.
- Grid tie-in blocks for other mods' energy systems are later work.
- Shocks and fires are not enabled.
- Generator fuel is coal or charcoal. Gas and combustion machines do not yet burn a separate fuel.
- Textures are original 16x16 patterns, not finished art.
- This mod has not been released, and it is not on Modrinth or CurseForge.
