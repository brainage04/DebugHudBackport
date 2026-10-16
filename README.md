# DebugHudBackport

A client-only Fabric mod for Minecraft 1.16.1 that replaces the debug screen (F3) with the grouped design from Minecraft 26.4 Snapshot 2.

It comes in two editions, built from the same source:
  - **DebugHudBackport** (`debughudbackport-<version>.jar`): the full port described below. Needs Fabric API.
  - **DebugHudBackport (Speedrun)** (`debughudbackport-speedrun-<version>.jar`): the same layout showing only what vanilla 1.16.1's F3 shows. See [Speedrun edition](#speedrun-edition).

The layout is ported from the 26.4 Snapshot 2 client:
  - Information is split into titled boxes ("Position", "Performance Impactors", "Memory", "System Specs", ...), each with a coloured accent stripe on the screen edge.
  - Facts are drawn as `Name: value`, with the colons aligned and values in white.
  - Boxes fill two columns and stay in the column they were in on the previous frame, so they do not jump sides as their heights change.
  - The fps and version lines sit at the top of the left and right columns.

As in 26.4, you pick what is shown per entry:
  - `F3 + F6` opens the Debug Options screen, where each entry can be set to `Always`, `In Overlay` (only while F3 is open) or `Off`. Entries are listed in two sections, Debug Screen Text and Debug Renderers.
  - The `Default profile` and `Performance profile` buttons restore 26.4's built-in presets. The Performance profile keeps the fps line visible with F3 closed.
  - The `GUI Scale` button sets 26.4's separate GUI scale for the debug overlay (text, charts and pie): `Auto` (the default, half the largest scale that fits the window), a fixed scale, or `Unchanged`. It only ever makes the overlay smaller than the rest of the GUI, and is saved as `debugGuiScale` in `options.txt`, as in 26.4. As on 26.4's buttons, a caption wider than the button (German `GUI-Größe: Automatisch`) is clipped to it and slides back and forth instead of overflowing.
  - The screen's texts (title, warning, section headings, `Always`, `In Overlay`, the profile buttons, the search hint, the GUI Scale tooltip and the `F3 + Q` help line) use 26.4's own translations in every language that both 1.16.1 and 26.4 have (121 besides English), so a translated game shows them translated. The entry ids and the overlay's own text stay English, as 26.4's do.
  - The choice of entries is saved to `config/debughudbackport.json` in 26.4's `debug-profile.json` format.
  - Entries that 26.4 hides when debug info is reduced are hidden here too, and shown in italics in the options screen.

Where and when the overlay is drawn, as in 26.4:
  - It is drawn once per frame over everything else: after the HUD, any open screen (the pause screen included) and the toasts, not under them as 1.16.1's F3 screen is. It is crisp text on top of the pause screen's darkening.
  - It needs no world. `Always` entries show on the title screen, in the world selection and server list, and while a world loads, with entries that have nothing to show without a world (position, biome, looking at, ...) left out. `In Overlay` entries follow 1.16.1's F3 flag, so they show over any screen while F3 is open (1.16.1 only lets F3 be pressed with no screen open, and clears it on the title screen). Nothing is drawn before the game's first resource load has finished.
  - F1 hides it together with the HUD, but not while a screen is open.
  - The Debug Options screen (`F3 + F6`) draws the overlay itself, under its own background, instead of over the screen.
  - As in 26.4, the fps/tps charts, chunk map and profiler pie are part of the overlay and only show while at least one entry is shown.

Debug keys:
  - `F3 + 1` toggles the profiler pie chart and `F3 + 2` toggles the fps (and tps) charts, as in 26.4. Vanilla 1.16.1's `Shift + F3` and `Alt + F3` still work.
  - `F3 + B` and `F3 + G` switch the `entity_hitboxes` and `chunk_borders` renderers, as in 26.4: with F3 open between `In Overlay` and `Off`, with it closed between `Always` and `Off`. Unlike 1.16.1's versions, the choice is saved.
  - `F3 + F6` is listed in the `F3 + Q` help.
  - The profiler pie is 26.4's: drawn with the debug screen at the debug overlay's scale, with dotted node paths wrapped over several lines, and moved up above the fps/tps charts when both are shown. As in 26.4, digit keys only walk the pie's tree while F3 is not held, so `F3 + 1` and `F3 + 2` no longer also open slice 1 or 2.
  - The fps and tps charts are 26.4's (`30 fps`/`60 fps` and frame limit lines, `min`/`avg`/`max` in whole milliseconds, colour by frame time). 1.16.1 records only how long each server tick ran, not 26.4's split into tick, scheduled tasks, other work and idle time, so the tps chart shows each 50 ms tick slot with the tick's own time stacked on it and no task or other segments.

All 15 of 26.4's debug renderers are ported, drawn the way 26.4 draws them (lines a fixed number of pixels wide and faded into the fog like the terrain, translucent fills, camera-facing labels):
  - `3d_crosshair` (in the default profile, so it shows with F3 open, as in 1.16.1; drawn after the hand with the hand's projection and no fog, as in 26.4, so Speed and sprint field of view changes do not resize it and lava does not hide it), `chunk_borders`, `entity_hitboxes`, `visualize_water_levels`, `visualize_collision_boxes`, `visualize_block_light_levels`, `visualize_sky_light_levels`, `visualize_sky_light_sections` and `visualize_chunks_on_server` (with 26.4's chunk status map in the middle of the screen, F3 open or not) work as in 26.4.
  - `visualize_heightmap` shows the client's heightmaps. 1.16.1 does not send `MOTION_BLOCKING_NO_LEAVES` to the client, so it is computed from the client's blocks the first time a chunk is drawn.
  - `visualize_solid_faces` works as in 26.4, but glass hides its red faces: 26.4 draws glass after the debug fills, 1.16.1 before.
  - `chunk_section_paths` and `chunk_section_visibility` draw 1.16.1's own section graph, which records one source direction per section where 26.4 records several. As in 26.4, sections without blocks are left out.
  - `chunk_section_octree` draws 26.4's octree built from the sections with blocks that 1.16.1 renders that frame; 1.16.1 itself has no octree.
  - `visualize_entity_supporting_blocks` works out the block each entity stands on with 26.4's rule, because 1.16.1 entities do not track it.
  - `visualize_chunks_on_server` labels chunks with 1.16.1's own server chunk debug text (ticket level and status).
  - Lines and labels are fogged the way 26.4 fogs them (quads, fans and points are not, and neither is the 3D crosshair, which 26.4 draws with fog off): towards the frame's fog colour by the larger of an environmental ramp over the distance from the camera and a render distance ramp over the larger of the horizontal and vertical distance, with lava, blindness, water, rain, Nether and boss fog environments. 26.4's line shader gets the distances per vertex and interpolates them along the line, so a tall guide whose ends are both far away is faded along its whole length. 1.16.1's world is 256 blocks tall where 26.4's is 384 (Y -64 to 320), so a chunk border guide spans less height here, and at the same Y it can be less faded than in 26.4.

Entries use 1.16.1's data where 26.4's does not exist:
  - `fps` names the present mode from the VSync setting (`fifo` on, `immediate` off) and shows the monitor refresh rate in whole hertz.
  - `simple_performance_impactors` shows Graphics (Fabulous! is 1.16's transparency shader), Clouds, Biome Blend and Mipmaps.
  - `chunk_generation_stats` shows the chunk generator, biome source and sea level. It also shows the four climate noise values when the biome source is multi-noise (the Nether in 1.16.1). 1.16.1 has no density functions to list.
  - `heightmap` shows the worldgen (WG) heightmaps only when a chunk still has them, because 1.16.1 discards them once a chunk is generated.
  - `chunk_source_stats` and `entity_render_stats` show entity totals; 1.16.1 has no entity sections or simulation distance.
  - `gpu_utilization` times each frame on the GPU with OpenGL timestamp queries, as 26.4 does. It needs OpenGL 3.3 or `ARB_timer_query` and shows 0% without them.
  - `sound_cache` counts 1.16.1's cache of decoded sounds. Their size is recorded when a sound is decoded, because 1.16.1 drops the data once it is handed to OpenAL.
  - The Help box leaves out 26.4's `F3 + 3` (ping chart) and `F3 + 4` (lightmap) line; neither chart exists here.

## Compatibility with other mods

The chunk statistics, entity statistics and chunk cache entries read vanilla's own `LevelRenderer.getChunkStatistics()`, `getEntityStatistics()` and `gatherChunkSourceStats()` strings, so a renderer mod that replaces them shows its own numbers: with Sodium, `Chunk Sections` reads `83 / 4624` (visible / total sections) with no View Distance, Queued or Avail Buffers, as Sodium's `C:` line has none. Tested with Sodium 2.4.1, Starlight v7, Lithium 0.6.6, SpeedRunIGT 15.1 and speedrunapi 1.2.1 (the speedrun.com legal builds) loaded together with the full edition and Fabric API.

  - Sodium replaces 1.16.1's render section graph, so the octree (`chunk_section_octree`) and section visibility (`chunk_section_visibility`) renderers read Sodium's instead: the sections its last graph update reached, and each one's face to face visibility. Sodium's classes are read by reflection (`SodiumWorldRenderer` to `ChunkRenderManager`), with no dependency on it. Sodium keeps no record of the path through the sections, so `chunk_section_paths` draws nothing with it. If Sodium's graph cannot be read, the octree and visibility renderers draw nothing either. In both cases the debug screen says so in a `Renderer Notices` box while the entry is shown, rather than leaving the renderer empty.
  - Starlight replaces 1.16.1's light engine, which then reports no section data (`n/a`). The light levels that `visualize_block_light_levels` and `visualize_sky_light_levels` print are unchanged, but the per-section state they print in large red digits is left out, and `visualize_sky_light_sections` draws nothing; a `Renderer Notices` line says so.
  - Lithium and SpeedRunIGT need no special handling.
  - The full edition does not show the lines other mods add to vanilla's F3 text (Sodium's version line, for instance); 26.4 has no place for them. The speedrun edition does.

# Speedrun edition

Built to be eligible for speedrun.com's legal-mods review. It is not on the legal-mods list (`legal-builds.csv`) unless that list says so; until then it is not allowed in leaderboard runs.

  - It needs only Fabric Loader. Speedrun rules ban Fabric API (rule A.8.2.c), so its few strings are built in instead of loaded from a language file.
  - It shows exactly the information vanilla 1.16.1's F3 screen shows, in the 26.4 layout, and only while F3 is open. There is no Debug Options screen, no `Always` mode and no configuration file.
    - It is drawn where vanilla draws F3: inside the in-game HUD, under any open screen (so under the pause screen's darkening), and only with a world. The full edition's draw-over-everything layering does not apply to it.
    - There is no Debug Options screen on purpose. Choosing entries would let a run keep a small F3 with just, say, the coordinates open while playing, which vanilla 1.16.1's full-screen F3 does not allow; legal-mods reviewers treat that kind of information display as an advantage. The same goes for the debug overlay GUI scale: the overlay is drawn at the game's GUI scale. When the titled boxes would not all fit on screen, the two columns would overlap, or a box would sit under vanilla's profiler pie or fps/tps charts, vanilla 1.16.1's own F3 text is drawn instead, so nothing vanilla shows is left out or hidden and the overlay never covers less of the view than vanilla's. That choice holds until F3 is closed or the window or GUI scale changes, so it cannot flicker.
    - The debug renderers are vanilla's: `F3 + B` hitboxes, `F3 + G` chunk borders and the 3D crosshair with F3 open look and behave as in 1.16.1. The other renderers show information vanilla does not, so they are left out, as are `gpu_utilization` and `sound_cache`.
  - Where the full edition shows more than vanilla, the speedrun edition shows vanilla's version:
    - `fps` is vanilla's own line (frame limit, VSync, graphics, clouds, biome blend).
    - The version line keeps vanilla's launcher version type; the server tick time is rounded to whole milliseconds; the mood is a whole percentage.
    - `particle_render_stats` is the total only, `chunk_source_stats` has no server entity count (and no server line with reduced debug info), `player_position` has no region file, `looking_at_entity` shows the type only, and `memory` and `system_specs` leave out the allocation rate and window size.
  - It also shows what vanilla prints and the full edition does not: Server Light, the smart-cull `(s)` marker, pending chunk uploads, culled entities, Java bitness and `Forced Chunks: 0`, and it keeps the particle count with reduced debug info.
  - It follows vanilla's conditions: "Outside of world..." or "Waiting for chunk..." until the camera's chunk has arrived on the client, Day only where vanilla's Local Difficulty line appears, and in multiplayer Local Difficulty and the server heightmaps read from the client, as vanilla does.
  - It reads vanilla's own F3 chunk cache, quirks included, so switching to vanilla's text never changes a value: the chunk under the camera is looked up once per chunk position and kept until you cross a chunk border or close F3. After a far teleport, "Waiting for chunk..." can stay until then, and after a dimension change at the same X/Z the previous dimension's heightmaps stay, exactly as in vanilla.
  - It shows what vanilla's F3 shows with the same other mods installed, in boxes or in vanilla's text alike:
    - The numbers come from the sources vanilla's own F3 lines print: the `C:` line's `LevelRenderer.getChunkStatistics()` (a renderer mod that replaces it, such as Sodium, gets its own totals: `C: 83/4624` shows as `Chunk Sections: 83 / 4624` with no View Distance, Queued, Uploads or Avail Buffers, as vanilla shows none), the `E:` line's `getEntityStatistics()` and the chunk cache lines' `gatherChunkSourceStats()`.
    - Vanilla's `drawGameInformation` and `drawSystemInformation` are run with their lists swapped for empty ones as each is stored, so nothing is drawn and every mod's change to the lists (a redirect of the getter, an injected line) is in the lists that are read. Vanilla prints each kind of line once: the first line of a kind (`XYZ:`, `CPU:`, `Biome:`, ...) is the one the entries account for, and every other line, whether of no vanilla kind (Sodium's `MCSR Sodium 2.4.1`, another mod's statistics) or another of a kind (a second `CPU:` line), is shown as it is in a `Mods` box. If a mod removes a vanilla line (`Biome:`), the entries that print only that line are left out, as vanilla's own text lacks it. If a list cannot be taken, vanilla's text is drawn. Two cases are not covered: a mod that rewrites the text of one of vanilla's own lines without changing where its value comes from (the entries still print the value from its source), and one that draws its own text through other means than these two lists (it is not boxed). An entry that prints several vanilla lines is left out only when all of them are gone.
  - `looking_at_entity_tags`, `chunk_generation_stats`, `detailed_memory`, `player_speed` and `simple_performance_impactors` are left out, because vanilla 1.16.1 does not show them.
  - The profiler pie, the fps/tps charts and all debug keys are vanilla's: `Shift + F3` and `Alt + F3` work as in 1.16.1, and `F3 + 1`, `F3 + 2` and `F3 + F6` do nothing extra.
  - The Help box shows vanilla's last two F3 lines.
  - It cannot be installed together with the full edition.

# Development

Minecraft 1.16.1 is obfuscated and has no NeoForge, so this mod does not use the multi-loader conventions plugin from ModernMinecraftModTemplate. It is a plain Fabric Loom project using Mojang mappings.

The two editions are Gradle subprojects that each compile `common/` into their own jar:
  - `common/`: the layout, groups and entries shared by both, the shared mixin, and the shared access widener lines (`common/debughudbackport.accesswidener`). It is not a project of its own.
  - `full/`: the full edition: the configurable entry list, Debug Options screen, 26.4 pie and debug keys, the entries only it shows, and its language files (`en_us.json` by hand; the translations are generated, see below). It needs Fabric API (`0.18.0+build.387-1.16.1`), whose resource loader loads them.
  - `speedrun/`: the speedrun edition's fixed entry list and entrypoint.
  - Shared entries take an `InfoParity`: `MODERN` for the full edition, `VANILLA` for the speedrun edition.
  - An edition's own access widener lines go in `<edition>/debughudbackport.accesswidener`; the build appends them to the shared file.
  - `gradle/generate-lang.py` writes the full edition's translations (`full/src/main/resources/assets/debughudbackport/lang/<code>.json`) from 26.4's language files: every key of `en_us.json` is mapped to the 26.4 key with the same text, and each language that 1.16.1 and 26.4 both ship gets 26.4's translation of it. A key 26.4 does not translate in a language is left out, so Minecraft falls back to English, as 26.4 does (for the current keys there is none). It reads the 26.4 jar and assets that `./gradlew runSnapshotTestInstance` downloads into `run/instances/.portablemc` and 1.16.1's asset index from Loom's cache, needs only Python 3, and rewrites the same files every time. Add a mod key to `en_us.json` and to `KEY_MAP` in the script, then run `python3 gradle/generate-lang.py`; `--help` lists the paths it can be pointed at instead.
  - Each edition ships its own icon (`<edition>/src/main/resources/assets/debughudbackport/icon.png`); `docs/icon/` describes how both were made and regenerates them.

Commands:
  - `./gradlew --no-daemon build` builds both JARs (`full/build/libs/debughudbackport-<version>.jar`, `speedrun/build/libs/debughudbackport-speedrun-<version>.jar`), compiled for Java 8, and collects only their remapped release JARs in root `build/libs`. `./gradlew --no-daemon :full:build` or `:speedrun:build` builds one.
  - `./gradlew :full:runClient` (or `:speedrun:runClient`) launches a development client. It runs on Java 17 because Loom passes the classpath in an argument file that the Java 8 launcher cannot read.
  - `./gradlew :full:runProductionClient` (or `:speedrun:runProductionClient`) launches the release JAR the way a launcher does: the obfuscated vanilla client and Fabric Loader (plus Fabric API for the full edition), on Java 8. `-PproductionRunDir=<dir>` changes its game directory.
  - Gradle itself needs Java 21 or newer (Loom 1.16.3 is built for Java 21); `.java-version` selects Java 25, matching CI. Foojay downloads missing Java 8 and 17 toolchains for compilation/production and development clients respectively.

Test instances (`gradle/test-instances.gradle`) launch four clients straight into the same pre-generated world, so each edition can be compared with the version it imitates side by side (full with vanilla 26.4, speedrun with vanilla 1.16.1):
  - `./gradlew :full:runTestInstance`: Fabric 1.16.1 with Fabric API and the full edition.
  - `./gradlew :speedrun:runTestInstance`: Fabric 1.16.1 with the speedrun edition only.
  - `./gradlew runVanillaTestInstance`: 1.16.1 with no mod but `testworld/` (on Fabric Loader, so the version line says `fabric`, as in the speedrun instance).
  - `./gradlew runSnapshotTestInstance`: vanilla 26.4-snapshot-2, launched with [portablemc](https://github.com/mindstorm38/portablemc) (from `PATH`, otherwise `nix run nixpkgs#portablemc`; `-Pportablemc='<command>'` overrides it). The first launch downloads the snapshot, its assets and Mojang's Java 25 runtime into `run/instances/.portablemc`.
  - `./gradlew runTestInstances`: all four at once.
  - `./gradlew syncTestInstances`: teleports every running instance to the dimension, position and camera angle of the Minecraft window you used last (or `-Pfrom=full|speedrun|vanilla|snapshot`), so the F3 screens can be compared on the same spot. `-Pcommand='<command>'` instead runs one command in every running instance. It talks to a command bridge in each game (a loopback port, written to `test-instance-bridge.port` in the instance directory), so it works on unfocused windows; a game with the pause menu open can't answer. Instances never pause when they lose focus.
  - `./gradlew compareWithSnapshot` (`gradle/compare.gradle`, scenarios in `gradle/compare-scenarios.json`) compares the full edition with vanilla 26.4 by screenshots and needs no display of yours: it starts a private Xvfb, launches both games on it side by side (full left, 26.4 right, 960x540 each, `-PcompareWidth`/`-PcompareHeight`) in their own `run/instances/compare-*` directories with a fixed options file per version (FOV 70, GUI scale 2, render distance 8, no clouds, bobbing, shadows or vsync, minimal particles, sound off), and runs the scenarios through the command bridges. Run it through `heavy`, since it starts two games. Needs `Xvfb`, `xdotool`, `ffmpeg` with x11grab, ImageMagick and portablemc, each from `PATH` or else Nix.
    - A scenario is a camera pose, a game mode, the overlay on or off and the debug entries to show: `text-entries` (every text entry in the overlay) one per debug renderer (only that renderer on, overlay off), and `3d_crosshair_lava` and `3d_crosshair_speed`, which check that the 3D crosshair is neither hidden by lava fog nor resized by the Speed effect's field of view change. `-Pscenario=<name>[,<name>]` runs only those.
    - Each scenario is captured in both games as a baseline (`debug none`, overlay off) and in its own state, into `build/compare/<scenario>/{full,snapshot}-{base,on}.png`, with `diff.png` (the two scenario frames, differing pixels in red), `pair.png` (side by side) and `isolated/` (what each version changed against its own baseline, compared between the versions).
    - `build/compare/report.md` and `report.json` list per scenario the share of differing pixels (raw, and overlay-isolated), the RMSE and the changed pixels of each version. `build/compare/recording.mp4` is the whole run with the scenario names burned in. Both games and the display are stopped at the end, also on failure.
    - The command bridge also takes `debug set <id> <alwaysOn|inOverlay|never>`, `debug none`, `debug profile <default|performance>`, `overlay <on|off>` and `screenshot <absolute path.png>` (writes the main framebuffer, GUI included), one line per connection to the port in `test-instance-bridge.port`. The `debug` requests work only in the full edition and in 26.4; elsewhere they answer `error`.
  - The worlds (`DHBTestWorld`) are superflat and identical in both versions: void biome (no animals), no structures, lakes or features, grass at Y 3, frozen at noon with clear weather and no mob spawning. Next to the spawn at (0, 4, 0) is a test area for the F3 sections: water and lava, stairs and a chest, a pillar under a leaf canopy, a glass hut with a torch, a villager and an armor stand (`gradle/test-world-build.mcfunction`). Each version's dedicated server generates its world (`generateTestWorld1161`, `generateTestWorldSnapshot`) and runs the same build commands, with cheats on and a spawn radius of 0; any rejected command fails the build.
  - Every launch starts from a fresh copy of the world; `-PkeepTestWorld` keeps the instance's copy. The player is `DHBTester` (offline).
  - As with FabricModdingConventions' `runClient`, the file named by `fabricmoddingconventions.devClientOptions` in `~/.gradle/gradle.properties` is copied over each instance's `options.txt` on every launch.
  - On KDE Plasma the instances open windowed and KWin tiles them in quarters: vanilla 26.4 top-left, the full edition top-right, vanilla 1.16.1 bottom-left and the speedrun edition bottom-right (`gradle/test-instance-window.js`, loaded over D-Bus with `qdbus` while each game runs). `-PtestInstanceLayout=false` turns this off and keeps the options file's full-screen setting.
  - `testworld/` is a test-only mod that is never published. 1.16.1 has no `--quickPlaySingleplayer`, so in the 1.16.1 instances it opens the world from the title screen, and it runs their command bridge. `-Ddhb.testworld.join=false` (for instance in `JAVA_TOOL_OPTIONS`) keeps the game on the title screen with the bridge running, to check what the overlay shows outside a world. The same jar is a Java agent for vanilla 26.4, where it runs the bridge only: 26.x is not obfuscated, so it calls the game by name and transforms nothing.
  - `-Ddhb.f3probe=<flag>[,<flag>]` makes testworld change vanilla 1.16.1's F3 lists the way other mods do, to try the speedrun edition's handling of them: `removeBiome` (a vanilla line is gone), `addCpu` and `addXyz` (a second line of a vanilla kind in the system or game list) and `addPlain` (a line of no vanilla kind). Vanilla's own text and the boxes should then agree on all of them.
  - Instances live in `run/instances/<name>`, worlds in `run/test-worlds/<version>`; both are git-ignored.

CI and releases reuse FabricModdingConventions' generic build, release preparation and two-artifact GitHub publisher, not its incompatible modern Minecraft build plugins. The testworld helper and source JARs are excluded from root release artifacts. See [release procedure and workflow compatibility](docs/RELEASE.md) and [listing description](docs/MODRINTH.md).
