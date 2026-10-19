# DebugHudBackport

A client-only Fabric mod for **Minecraft 1.16.1** that backports the grouped F3 debug HUD from Minecraft 26.4 Snapshot 2. Information is arranged in coloured boxes in two columns, with aligned names and values.

## Pick one edition

- **DebugHudBackport** (`debughudbackport-<version>.jar`): the full backport. `F3 + F6` opens the native Debug Options screen, with Always / In Overlay / Off settings and Default / Performance profiles. It also backports the profiler pie and modern debug-key shortcuts. Requires Fabric Loader **0.19.3 or newer** and Fabric API **0.18.0+build.387-1.16.1** (the 1.16.1 build).
- **DebugHudBackport (Speedrun)** (`debughudbackport-speedrun-<version>.jar`): the same grouped layout, but only vanilla 1.16.1's information and only while F3 is open. It has no configuration screen, no extra information and no Fabric API dependency. Requires Fabric Loader **0.16.0 or newer**. The profiler, charts and shortcuts remain vanilla 1.16.1's.

**Do not install both editions together.** Put the chosen JAR in the client's `mods` directory; nothing is installed on the server. The mod is compiled for Java 8. Neither edition runs on other Minecraft versions.

The Speedrun edition is intended for legal-mods review, not a claim of approval: it is not allowed in leaderboard runs unless speedrun.com's legal-mods list explicitly includes it.

## Full edition details

The full edition saves its selection to `config/debughudbackport.json`. `F3 + 1` toggles the profiler pie, `F3 + 2` toggles the charts, and `F3 + F6` appears in the `F3 + Q` help. Data that does not exist in Minecraft 1.16.1, such as GPU utilisation, sound-cache statistics and modern debug-renderer toggles, is not invented.

For the complete differences between editions and vanilla, see the [speedrun edition documentation](https://github.com/brainage04/DebugHudBackport/blob/main/docs/SPEEDRUN.md).

## Downloads and support

Both edition JARs are attached to the same [GitHub Release](https://github.com/brainage04/DebugHudBackport/releases). [Report issues here](https://github.com/brainage04/DebugHudBackport/issues); include Minecraft, Fabric Loader and edition versions.

The code is MIT licensed. The Speedrun icon's vanilla clock texture is Mojang's and is excluded from that licence; see [icon provenance](https://github.com/brainage04/DebugHudBackport/blob/main/docs/icon/README.md).
