# ClickTP for CatLean (Minecraft 26.2)

A CatLean addon port of ThunderHack's ClickTP.

## Features
- Aim at a block and press the pick-block (middle mouse) key.
- Raycast range configurable up to 256 blocks.
- Teleport to the selected block center with configurable Y offset.
- Configurable spoof packet count (0–40) and on-ground flag.
- Five-tick activation cooldown.

## Build
Requires Java 25. Run `gradle build`; the jar is written to `build/libs/`.
GitHub Actions builds the addon on pushes and supports manual runs.

## Install
Copy `clicktp-catlean-<version>.jar` into the Minecraft `mods` directory with CatLean installed.
