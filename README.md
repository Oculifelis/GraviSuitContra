# GraviSuit Contra

![GraviSuit Contra](https://raw.githubusercontent.com/Oculifelis/mod-media/main/gravisuitcontra/banner.png)

Endgame powered gear for FTB Industrial Contraptions on Minecraft 26.1.2 (NeoForge).

## Requirements

- Minecraft 26.1.2
- NeoForge 26.1.2.73 or newer
- FTB Industrial Contraptions 26.1.2.20 or newer

## Gear

- Gravitation Chestplate with creative-style flight, inventory charging, and a Quantum Shield when worn with a full quantum armor set.
- Advanced Carbon Chestplate and Advanced Jetpack with vertical thrust and hover.
- Advanced, Ultimate, and Epic Lappacks that charge worn and carried gear.
- Advanced Drill with six modes up to 7 by 7 area mining and tool levels.
- Advanced Chainsaw with Treecapitator mode and shearing.
- Vajra for near-instant mining with a Silk Touch mode.
- Seven crafting parts built from FTB Industrial Contraptions materials.

Press G to toggle flight or hover, and M to cycle tool modes or switch the Quantum Shield.

## Data-driven config

Datapacks can edit capacities, transfer rates, flight and shield costs, mining speeds, modes, and drill levels through the `gravisuitcontra:gear` item data map. The Quantum Shield armor pieces come from the item tags `gravisuitcontra:shield_helmet`, `gravisuitcontra:shield_leggings`, and `gravisuitcontra:shield_boots`.

`config/gravisuitcontra-common.toml` has an on/off switch for each gear group: Gravitation Chestplate, jetpacks, lappacks, mining tools, and Vajra. Changes need a restart. Switching a group off removes its items from existing worlds, and the Gravitation Chestplate cannot be crafted while lappacks are off.

Every energy item accepts FE from other mods, and carries Thaumaturge aspects when Thaumaturge is installed.

## Building

Place `ftb-industrial-contraptions-26.1.2.20.jar` in `libs/` and run `./gradlew build`.

## License

Licensed under the LGPL-3.0-or-later. See [LICENSE](LICENSE) and [COPYING](COPYING).

Made by Oculifelis. Inspired by GraviSuite by SeNtiMeL and Chocohead.
