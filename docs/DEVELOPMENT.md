# Development

This page covers only what differs from [Building and GameTests](https://github.com/brainage04/MinecraftModConventions/blob/main/docs/GRADLE_RUN_TASKS.md).

Minecraft 1.16.1 is obfuscated and has no NeoForge, so this repo applies only MinecraftModConventions' `java-quality-conventions` plugin and uses a plain Fabric Loom project with Mojang mappings. It has no GameTests, because Fabric API's client GameTest module does not exist for 1.16.1.

Checkstyle runs on Java 25 (`build.gradle`), because Checkstyle 13 cannot run on the Java 8 toolchain the mod compiles with.

The project layout, the test instances and the screenshot comparison with 26.4 are in [Project layout and test instances](PROJECT.md).
