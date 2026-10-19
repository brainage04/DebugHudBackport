# Create a new release

1. Update `mod_version` in `gradle.properties`.
2. Commit that change.
3. Push that commit.
4. Create a matching annotated git tag in the form `vX.Y.Z` so the tag message becomes the GitHub release notes.
5. For a short release note, run `git tag -a v1.0.1 -m "Summarise the release here"`.
6. For longer release notes, put them in a file and run `git tag -a v1.0.1 -F RELEASE_NOTES.md`.
7. Push the tag with `git push origin v1.0.1`.

The release workflow reads the annotated tag message and uses it as the GitHub release body.
If the tag has no annotation text, GitHub auto-generated release notes are used as a fallback.
GitHub Actions checks out tag pushes in a way that can obscure annotated tag contents, so the workflow fetches the remote tag object before reading the notes.

## Two Fabric editions, one GitHub release

The release workflow builds **both edition JARs** for Minecraft 1.16.1:

- `debughudbackport-<version>.jar` (full edition; requires Fabric API).
- `debughudbackport-speedrun-<version>.jar` (Speedrun edition; no Fabric API).

The root `collectReleaseArtifacts` task copies only these remapped JARs to `build/libs`; `build` runs it automatically. Source JARs and the `testworld` test helper are never collected for publication. The primary archive name lives in root `gradle.properties`, and each edition keeps its own identity in its properties file.

`build.yml` calls MinecraftModConventions' reusable build workflow. `release.yml` calls reusable release preparation with bootstrap tag notes, followed by reusable GitHub bootstrap publication, which supports two artifacts. All reusable jobs are pinned to MinecraftModConventions **3.0.1** and run on the workflows' default GitHub-hosted runner (`ubuntu-24.04`), as the fleet's public repositories do; self-hosted runners must not run a public repository's pull requests. Release jobs use the workflow's `GITHUB_TOKEN` with `contents: write`; no extra secret is needed.

The runtime Java version is 25 (`.java-version`), while Minecraft compilation/production clients use Java 8 and development clients use Java 17. Foojay provisions missing toolchains. `org.gradle.daemon=false` keeps reusable release invocations non-persistent even where the shared workflow omits `--no-daemon`.

## Why this differs from the modern fleet

Minecraft 1.16.1 is obfuscated and predates NeoForge and Fabric API's client GameTests. The modern multi-loader/Fabric build conventions and GameTest workflows cannot build or test it. Keep the remapping Fabric Loom build and its existing seeded client instances; do not apply those conventions plugins or introduce a NeoForge artifact.

The reusable multi-loader distribution workflow assumes Fabric and NeoForge variants of one mod, not two mutually exclusive Fabric editions. Only GitHub publication is automated here. MinecraftModConventions' Modrinth/CurseForge workflows invoke `mod-publishing` tasks, which this project does not define; they cannot be used unchanged. No third-party publication credentials are consumed by these workflows.

For manual Modrinth publication, publish the editions separately with Minecraft **1.16.1**, loader **Fabric** and client-only/server-unsupported metadata; require Fabric API for the full edition only. Use `docs/MODRINTH.md` for the description, `.modrinth/project.json` for the full edition's utility category and Fabric resource-loader dependency mapping, `docs/icon/icon.png` for full, and `docs/icon/icon-speedrun.png` for Speedrun. Preserve the Speedrun edition's lack of Fabric API and its legal-mods approval disclaimer. CurseForge publication, if desired, is also manual.

## Before tagging

Run `./gradlew --no-daemon build test generateTestWorld1161 generateTestWorldSnapshot` and actionlint on the workflows. `test` currently has no unit-test sources; the seeded-world/client harness is the runtime check. Launch `:full:runTestInstance` and `:speedrun:runTestInstance`, compare against `runVanillaTestInstance` / `runSnapshotTestInstance`, and exercise `syncTestInstances -Pfrom=full`. See [DEVELOPMENT.md](DEVELOPMENT.md) for commands, toolchains and the snapshot launcher's requirements. Do not publish the test helper or call an unavailable GameTest task.
