# DebugHudBackport icons

## Overview

* `icon.png`: the DebugHudBackport icon, 1024 x 1024 PNG, SHA-256
  `c914a07ee8977cdb2aa9475358642aa6a640cd43efb8bc480b5ee9d8b780895b`. Shipped as
  `full/src/main/resources/assets/debughudbackport/icon.png`.
* `icon-speedrun.png`: the DebugHudBackport (Speedrun) icon, the same image with the vanilla clock
  item added, 1024 x 1024 PNG, SHA-256
  `195828de1b383be10b3e52da78ca901eb2c383b30769f723681bf153f1c0800c`. Shipped as
  `speedrun/src/main/resources/assets/debughudbackport/icon.png`.

## How it was made

An in-game capture of the full edition, from a real client rather than a mock-up or a re-drawing.

* Client: the full edition jar (`debughudbackport-1.0.0.jar`, SHA-256
  `b36af20e58e8166e1642b391f941c4053b93f3233bc4c721cfb6bf90ee0c03a9`, built from commit `0173de8`)
  in a production Minecraft 1.16.1 client with Fabric Loader 0.19.3 and Fabric API
  0.18.0+build.387-1.16.1, on Java 8, under Xvfb.
* Entries: `provenance/debughudbackport.json` sets fps, game_version, chunk_source_stats,
  particle_render_stats, simple_performance_impactors, memory and system_specs to Always, so they
  are drawn with F3 closed (no Help box). Window 512 x 512, GUI scale 1.
* Scene: spectator mode (no hotbar or crosshair), `/time set 1000`, `/weather clear`, chat cleared
  with F3 + D. `/locatebiome minecraft:jungle` gave `[-1600, ~, 5920]`;
  `/tp @s -1600 100 5920 -135 75` (the server placed the camera at -1599.5, 100.0, 5920.5).
  `provenance/capture.sh` is the script that did this (it drives the local playtest harness, so
  its paths are specific to that machine). The F2 screenshot is `provenance/capture-jungle-p75.png`
  (SHA-256 `8a836229f65162d493ecd2112225ada4573c6a402f74185d379588bab367c998`).
* Icon: the top-right 256 x 256 GUI pixels of the capture (version line, Performance Impactors,
  Memory, System Specs), enlarged 4x with nearest-neighbour scaling, metadata stripped.
* Speedrun badge: `assets/minecraft/textures/item/clock_00.png` from the Minecraft 1.16.1 client jar
  (`~/.gradle/caches/fabric-loom/1.16.1/minecraft-client.jar`), unmodified, enlarged 16x and
  placed 16 px from the left edge, vertically centred. The copy is `provenance/assets/clock_00.png`
  (SHA-256 `1b3584e5aebe038af9f7274aa4edd93bcb93729b0510fe952288d612e48e9386`, identical to the jar
  member). It is a timing cue only; it does not claim speedrun.com or MCSR Ranked approval.
  The texture is Mojang's, used under Mojang's usage guidelines, and is not covered by this
  repository's MIT license (see `NOTICE.md`).
* The values on screen are real: the capture machine's CPU, Mesa's llvmpipe software renderer under
  Xvfb, and the 512 x 512 window.

The background was chosen from 31 captures over 15 biomes at three camera pitches.

## How to regenerate

From `<repo>/docs/icon/provenance`:

```sh
./compose.sh capture-jungle-p75.png /tmp/icon
```

This writes `/tmp/icon-1024.png` (identical to `icon.png`), `/tmp/icon-512.png` and
`/tmp/icon-speedrun-1024.png` (identical to `icon-speedrun.png`). It needs Nix (it runs ImageMagick
through `nix shell nixpkgs#imagemagick`).

## Provenance files

* `capture.sh`: teleports the spectator camera to a biome and takes the screenshot.
* `compose.sh`: crop, 4x enlargement and clock badge.
* `debughudbackport.json`: the full edition's entry configuration used for the capture.
* `capture-jungle-p75.png`: the unedited 512 x 512 capture.
* `assets/clock_00.png`: the vanilla clock texture.
