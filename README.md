# Star Spot (NeoForge 1.21.1)

## Build the mod
1. Install Java 21 (JDK).
2. In this folder run `gradlew.bat build` (Windows) or `./gradlew build` (Mac/Linux). The first run downloads a lot.
3. Copy `build/libs/starspot-0.1.0.jar` into the `mods` folder of a NeoForge 1.21.1 install.

To test without installing: `gradlew runClient`.

## Play
Craft a Radio Receiver (iron ingots, redstone, copper) and an Optical Telescope (glass, redstone, copper).

| Tier | Radio receiver adds | Optical telescope adds | Discoveries needed |
|---|---|---|---|
| 1 | iron block below, iron bars on 4 sides | iron block below, glass on top | 0 |
| 2 | iron bars on the diagonals | glass on 4 sides | 5 |
| 3 | emerald blocks 2 out, N S E W | same | 10 |
| 4 | gold blocks at the far corners | same | 16 |

- Right-click to observe. Sneak and right-click for your catalog.
- The radio hands you each blueprint as a book once you have enough discoveries.
- Optical telescopes work only on clear nights.
- From tier 3, right-click the radio with a Space Probe to launch it.
