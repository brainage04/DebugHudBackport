# Development

This page covers only what differs from [Building and GameTests](https://github.com/brainage04/MinecraftModConventions/blob/main/docs/GRADLE_RUN_TASKS.md).

Minecraft 1.16.1 is obfuscated and has no NeoForge, so this repo applies only MinecraftModConventions' `java-quality-conventions` plugin and uses a plain Fabric Loom project with Mojang mappings. It has no GameTests, because Fabric API's client GameTest module does not exist for 1.16.1.

Checkstyle runs on Java 25 (`build.gradle`), because Checkstyle 13 cannot run on the Java 8 toolchain the mod compiles with.

The project layout, the test instances and the screenshot comparison with 26.4 are in [Project layout and test instances](PROJECT.md).

## Releases

Two remapped Fabric 1.16.1 edition jars ship from one repo, which the shared multi-loader release does not model:

- `debughudbackport-<version>.jar` is the full edition and needs Fabric API
- `debughudbackport-speedrun-<version>.jar` is the speedrun edition and needs only Fabric Loader

The root `collectReleaseArtifacts` task copies only these two remapped jars to `build/libs`, and `build` runs it. Source jars and the `testworld` helper are never collected.

Before tagging, run `./gradlew --no-daemon build test generateTestWorld1161 generateTestWorldSnapshot` and run `actionlint` on the workflows. `test` has no unit-test sources, so the seeded-world and client harness is the runtime check. Launch `:full:runTestInstance` and `:speedrun:runTestInstance`, compare them against `runVanillaTestInstance` and `runSnapshotTestInstance`, and run `syncTestInstances -Pfrom=full`. [Project layout and test instances](PROJECT.md) has the commands, toolchains and the snapshot launcher's requirements. Do not publish the `testworld` helper.

To release, set `mod_version` in `gradle.properties`, push the commit, then push an annotated tag `vX.Y.Z`. The tag message becomes the GitHub release notes, and `release.yml` publishes both jars to GitHub only. Modrinth and CurseForge are uploaded by hand, because the shared publishing workflows call `mod-publishing` tasks that this project does not define. Upload each edition separately with Minecraft 1.16.1, loader Fabric and client-only metadata, and require Fabric API for the full edition only. The full edition's listing metadata is in `.modrinth/project.json`. The speedrun edition is not on the speedrun.com legal-mods list until that list says so.
