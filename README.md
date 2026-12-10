# DebugHudBackport

DebugHudBackport is a client-side Fabric mod for Minecraft 1.16.1 that replaces the debug screen (F3) with the grouped design from Minecraft 26.4 Snapshot 2.

## Features

- **Grouped layout**: information is split into titled boxes with a coloured accent stripe, drawn as `Name: value` in two columns that keep their sides between frames
- **Debug Options screen**: `F3 + F6` sets each entry to `Always`, `In Overlay` or `Off`, with 26.4's default and performance profiles and its own debug GUI scale
- **Overlay over everything**: drawn once per frame over the HUD, any open screen and the toasts, and it needs no world
- **Debug renderers**: all 15 of 26.4's debug renderers, drawn the way 26.4 draws them
- **Speedrun edition**: a second jar that needs only Fabric Loader and shows exactly what vanilla 1.16.1's F3 screen shows, in the 26.4 layout

## Requirements

- Minecraft 1.16.1
- Java 8+
- Fabric Loader 0.19.3+ w/ [Fabric API](https://modrinth.com/mod/fabric-api)

## Commands/Keybinds

- `F3 + F6` - opens the Debug Options screen
- `F3 + 1` - toggles the profiler pie chart
- `F3 + 2` - toggles the fps and tps charts
- `F3 + B` and `F3 + G` - switch the `entity_hitboxes` and `chunk_borders` renderers

## Config

- `config/debughudbackport.json` - the choice of entries, in 26.4's `debug-profile.json` format
- `debugGuiScale` in `options.txt` - the debug overlay GUI scale, as in 26.4

## Compatibility

- The speedrun edition needs only Fabric Loader 0.16.0+, has no configuration file and cannot be installed together with the full edition
- The full edition declares BetterF3 as a conflict, because both own the F3 screen
- Tested with Sodium, Starlight, Lithium, SpeedRunIGT, speedrunapi, Atum and ReplayMod, and each mod's handling is in the compatibility page

## Documentation

- [Building and GameTests](https://github.com/brainage04/MinecraftModConventions/blob/main/docs/GRADLE_RUN_TASKS.md)
- [Releases](https://github.com/brainage04/MinecraftModConventions/blob/main/docs/RELEASE.md)
- [Modrinth publishing](https://github.com/brainage04/MinecraftModConventions/blob/main/docs/MODRINTH.md)
- [CurseForge publishing](https://github.com/brainage04/MinecraftModConventions/blob/main/docs/CURSEFORGE.md)
- [Overview](docs/OVERVIEW.md) - both editions, the layout, the overlay, the renderers and every debug key
- [Full edition](docs/FULL-EDITION.md) - each renderer and entry compared with 26.4
- [Speedrun edition](docs/SPEEDRUN.md) - what it shows compared with vanilla 1.16.1
- [Compatibility](docs/COMPATIBILITY.md) - how each tested mod is handled
- [Development](docs/DEVELOPMENT.md) - what differs from the shared build docs
- [Project layout and test instances](docs/PROJECT.md) - the source layout, the test instances and the screenshot comparison
- [Icon](docs/icon/README.md) - how the icons were made
