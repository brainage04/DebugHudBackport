# DebugHudBackport

DebugHudBackport is a client-side only Fabric mod for Minecraft 1.16.1 that replaces the debug screen (F3) with the grouped design from Minecraft 26.4 Snapshot 2.

It comes in two editions, built from the same source:
  - **DebugHudBackport** (`debughudbackport-<version>.jar`): the full port described below. Needs Fabric API.
  - **DebugHudBackport (Speedrun)** (`debughudbackport-speedrun-<version>.jar`): the same layout showing only what vanilla 1.16.1's F3 shows. See [Speedrun edition](#speedrun-edition).

## Features

### Layout

The layout is ported from the 26.4 Snapshot 2 client:
  - Information is split into titled boxes ("Position", "Performance Impactors", "Memory", "System Specs", ...), each with a coloured accent stripe on the screen edge.
  - Facts are drawn as `Name: value`, with the colons aligned and values in white.
  - Boxes fill two columns and stay in the column they were in on the previous frame, so they do not jump sides as their heights change.
  - The fps and version lines sit at the top of the left and right columns.

### Debug Options screen

As in 26.4, you pick what is shown per entry:
  - `F3 + F6` opens the Debug Options screen, where each entry can be set to `Always`, `In Overlay` (only while F3 is open) or `Off`. Entries are listed in two sections, Debug Screen Text and Debug Renderers.
  - The `Default profile` and `Performance profile` buttons restore 26.4's built-in presets. The Performance profile keeps the fps line visible with F3 closed.
  - The `GUI Scale` button sets 26.4's separate GUI scale for the debug overlay (text, charts and pie): `Auto` (the default, half the largest scale that fits the window), a fixed scale, or `Unchanged`. It only ever makes the overlay smaller than the rest of the GUI.
  - The screen's texts use 26.4's own translations in every language that both 1.16.1 and 26.4 have (121 besides English).
  - Entries that 26.4 hides when debug info is reduced are hidden here too, and shown in italics in the options screen.

### Where the overlay is drawn

Where and when the overlay is drawn, as in 26.4:
  - It is drawn once per frame over everything else: after the HUD, any open screen (the pause screen included) and the toasts, not under them as 1.16.1's F3 screen is.
  - It needs no world. `Always` entries show on the title screen, in the world selection and server list, and while a world loads.
  - F1 hides it together with the HUD, but not while a screen is open.
  - As in 26.4, the fps/tps charts, chunk map and profiler pie are part of the overlay and only show while at least one entry is shown.

### Debug renderers

All 15 of 26.4's debug renderers are ported, drawn the way 26.4 draws them (lines a fixed number of pixels wide and faded into the fog like the terrain, translucent fills, camera-facing labels): `3d_crosshair`, `chunk_borders`, `entity_hitboxes`, `visualize_water_levels`, `visualize_heightmap`, `visualize_collision_boxes`, `visualize_solid_faces`, `visualize_block_light_levels`, `visualize_sky_light_levels`, `visualize_sky_light_sections`, `visualize_chunks_on_server`, `visualize_entity_supporting_blocks`, `chunk_section_paths`, `chunk_section_visibility` and `chunk_section_octree`.

Entries and renderers use 1.16.1's data where 26.4's does not exist. [docs/FULL-EDITION.md](docs/FULL-EDITION.md) lists where they differ from 26.4.

### Speedrun edition

Built to be eligible for speedrun.com's legal-mods review. It is not on the legal-mods list (`legal-builds.csv`) unless that list says so; until then it is not allowed in leaderboard runs.

  - It needs only Fabric Loader. Speedrun rules ban Fabric API (rule A.8.2.c), so its few strings are built in instead of loaded from a language file.
  - It shows exactly the information vanilla 1.16.1's F3 screen shows, in the 26.4 layout, and only while F3 is open. There is no Debug Options screen, no `Always` mode and no configuration file.
  - It is drawn where vanilla draws F3: inside the in-game HUD, under any open screen (so under the pause screen's darkening), and only with a world.
  - When the titled boxes would not all fit on screen, vanilla 1.16.1's own F3 text is drawn instead, so nothing vanilla shows is left out or hidden.
  - The debug renderers are vanilla's: `F3 + B` hitboxes, `F3 + G` chunk borders and the 3D crosshair with F3 open look and behave as in 1.16.1.
  - It shows what vanilla's F3 shows with the same other mods installed, in boxes or in vanilla's text alike.

See [docs/SPEEDRUN.md](docs/SPEEDRUN.md) for the details.

## Getting started

- Full edition: Fabric Loader >=0.19.3 with Fabric API 0.18.0+build.387-1.16.1.
- Speedrun edition: Fabric Loader >=0.16.0 only.
- Install on the client. Install one edition; they cannot be installed together.

## Commands

No commands. The debug keys:

- `F3 + F6` - opens the Debug Options screen.
- `F3 + 1` - toggles the profiler pie chart, as in 26.4.
- `F3 + 2` - toggles the fps (and tps) charts, as in 26.4.
- `F3 + B` and `F3 + G` - switch the `entity_hitboxes` and `chunk_borders` renderers, as in 26.4: with F3 open between `In Overlay` and `Off`, with it closed between `Always` and `Off`. Unlike 1.16.1's versions, the choice is saved.
- `Shift + F3` and `Alt + F3` - still work, as in vanilla 1.16.1.

Over a screen, `F3` and its combinations work as in 26.4 instead of 1.16.1's "debug keys only with no screen open". In the speedrun edition all debug keys are vanilla's.

## Configuration

- The choice of entries is saved to `config/debughudbackport.json` in 26.4's `debug-profile.json` format.
- The debug overlay GUI scale is saved as `debugGuiScale` in `options.txt`, as in 26.4.
- The speedrun edition has no configuration file.

## Compatibility

Tested with Sodium 2.4.1, Starlight v7, Lithium 0.6.6, SpeedRunIGT 15.1 and speedrunapi 1.2.1 (the speedrun.com legal builds) loaded together with the full edition and Fabric API. Also tried with the full edition: BetterF3 1.5.0 with Cloth Config 4.17.101, Atum 2.7.2 with speedrunapi 2.2, Sodium 2.5.1, Sodium Mac 3.5.1 and ReplayMod 2.6.20.

- Sodium replaces 1.16.1's render section graph, so the octree, section path and section visibility renderers read Sodium's instead.
- Starlight replaces 1.16.1's light engine: the per-section state the light level renderers print is left out, and `visualize_sky_light_sections` draws nothing; a `Renderer Notices` line says so.
- BetterF3 and the full edition cannot both own the F3 screen, so `fabric.mod.json` declares BetterF3 as a conflict: Fabric Loader prints a warning at startup and the game still starts. The full edition wins.
- Atum binds Create New World to F6. With `F3` held, `F6` toggles the Debug Options screen and does not reset the world; `F6` on its own still reaches Atum.
- ReplayMod's recording indicator is drawn in the upper left corner of the screen, where the overlay's fps line and first box are, so they overlap.
- The full edition does not show the lines other mods add to vanilla's F3 text (Sodium's version line, for instance); 26.4 has no place for them. The speedrun edition does.

[docs/COMPATIBILITY.md](docs/COMPATIBILITY.md) has the details.

## Documentation

- [docs/FULL-EDITION.md](docs/FULL-EDITION.md) - the full edition in detail: the Debug Options screen, when the overlay is drawn, the debug keys, and each renderer and entry compared with 26.4.
- [docs/SPEEDRUN.md](docs/SPEEDRUN.md) - the speedrun edition in detail: what it shows compared with vanilla 1.16.1, and how it handles other mods' F3 lines.
- [docs/COMPATIBILITY.md](docs/COMPATIBILITY.md) - how each tested mod is handled.
- [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md) - project layout, building, test instances and the screenshot comparison with 26.4.
- [docs/RELEASE.md](docs/RELEASE.md) - release procedure and workflow compatibility.
- [docs/MODRINTH.md](docs/MODRINTH.md) - listing description.
- [docs/icon/README.md](docs/icon/README.md) - how the icons were made.
