# DebugHudBackport

A client-only Fabric mod for Minecraft 1.16.1 that replaces the debug screen (F3) with the grouped design from Minecraft 26.4 Snapshot 2.

The layout is ported from the 26.4 Snapshot 2 client:
  - Information is split into titled boxes ("Position", "Performance Impactors", "Memory", "System Specs", ...), each with a coloured accent stripe on the screen edge.
  - Facts are drawn as `Name: value`, with the colons aligned and values in white.
  - Boxes fill two columns and stay in the column they were in on the previous frame, so they do not jump sides as their heights change.
  - The fps and version lines sit at the top of the left and right columns.

As in 26.4, you pick what is shown per entry:
  - `F3 + F6` opens the Debug Options screen, where each entry can be set to `Always`, `In Overlay` (only while F3 is open) or `Off`.
  - The `Default profile` and `Performance profile` buttons restore 26.4's built-in presets. The Performance profile keeps the fps line visible with F3 closed.
  - The choice is saved to `config/debughudbackport.json` in 26.4's `debug-profile.json` format.
  - Entries that 26.4 hides when debug info is reduced are hidden here too, and shown in italics in the options screen.

Debug keys:
  - `F3 + 1` toggles the profiler pie chart and `F3 + 2` toggles the fps (and tps) charts, as in 26.4. Vanilla 1.16.1's `Shift + F3` and `Alt + F3` still work.
  - `F3 + F6` is listed in the `F3 + Q` help.
  - The profiler pie is 26.4's: drawn with the debug screen at the GUI scale, with dotted node paths wrapped over several lines, and moved up above the fps/tps charts when both are shown. As in 26.4, digit keys only walk the pie's tree while F3 is not held, so `F3 + 1` and `F3 + 2` no longer also open slice 1 or 2.

Entries use 1.16.1's data where 26.4's does not exist:
  - `fps` names the present mode from the VSync setting (`fifo` on, `immediate` off) and shows the monitor refresh rate in whole hertz.
  - `simple_performance_impactors` shows Graphics (Fabulous! is 1.16's transparency shader), Clouds, Biome Blend and Mipmaps.
  - `chunk_generation_stats` shows the chunk generator, biome source and sea level. It also shows the four climate noise values when the biome source is multi-noise (the Nether in 1.16.1). 1.16.1 has no density functions to list.
  - `heightmap` shows the worldgen (WG) heightmaps only when a chunk still has them, because 1.16.1 discards them once a chunk is generated.
  - `chunk_source_stats` and `entity_render_stats` show entity totals; 1.16.1 has no entity sections or simulation distance.
  - `gpu_utilization`, `sound_cache` and the debug-renderer toggles are not included, because 1.16.1 has no data for them.

# Development

Minecraft 1.16.1 is obfuscated and has no NeoForge, so this mod does not use the multi-loader conventions plugin from ModernMinecraftModTemplate. It is a plain Fabric Loom project using Mojang mappings. It needs Fabric API (`0.18.0+build.387-1.16.1`), whose resource loader loads the mod's language file.

  - `./gradlew build` builds the mod JAR (`build/libs/debughudbackport-<version>.jar`), compiled for Java 8.
  - `./gradlew runClient` launches a development client. It runs on Java 17 because Loom passes the classpath in an argument file that the Java 8 launcher cannot read.
  - `./gradlew runProductionClient` launches the release JAR the way a launcher does: the obfuscated vanilla client, Fabric Loader and Fabric API, on Java 8. `-PproductionRunDir=<dir>` changes its game directory.
  - Gradle itself needs Java 17 or newer, and Java 8 and 17 must be installed for the toolchains.
