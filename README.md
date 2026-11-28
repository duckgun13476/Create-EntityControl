# Create: Entity Control

## Building

Use `build.cmd` on Windows or `./build.sh` on POSIX to package all supported
versions; both default to `packageAllVersions`. An optional owner-local config
at `~/.gradle/nexus-build.properties` may contain only:

```properties
baseUrl=https://nexus.example.org/repository
```

Without that file, the build uses the project's official repositories. A Nexus
dependency-transfer failure may fall back online once; `--offline` never goes
online. Use the native Gradle wrapper directly for `publish`, `run*`, or `test`
tasks. Nested Gradle processes require the owner's machine-level init bridge;
third-party checkouts without it are not promised full Nexus routing for child
processes. Per-repository routing requires Gradle 5.1+; older child wrappers
continue using their official repositories.

Create: Entity Control is a Create add-on for server-side control of moving contraptions.
It adds configurable checks for contraption assembly and movement, plus a small operator command for safely disassembling a targeted Create contraption.

## Features

- Configure blocks that cannot be moved by Create contraptions.
- Configure per-block count limits for contraptions.
- Configure X/Z and Y span limits for assembled contraptions.
- Configure crush behavior through uncrushable and crushable block lists.
- Optionally calculate a stability value for assembled contraptions.
- Detect nearby contraption clusters and apply aggregate limit checks.
- Exclude Create train carriage contraptions from cluster length checks.
- Protect vanilla minecarts from fire/lava damage and reduce non-player damage.
- Add a dedicated maximum rotation speed cap for Mechanical Bearings.
- Provide optional OPAC compatibility hooks when Open Parties and Claims is present.
- Provide `/cec blockify` and `/createentitycontrol blockify` for operators to disassemble the targeted non-train Create contraption after confirmation.

## Supported Builds

| Loader | Minecraft | Create target |
| --- | --- | --- |
| Forge | 1.18.2 | 0.5.1h |
| Forge | 1.19.2 | 0.5.1i |
| Forge | 1.20.1 | 0.5.1j |
| Forge | 1.20.1 | 6.0 |
| NeoForge | 1.21.1 | 6.0.x |
| Fabric | 1.19.2 | 0.5.1i |
| Fabric | 1.20.1 | 6.0.x |

## Commands

`/cec reload`

Reloads `config/createentitycontrol-common.toml` without restarting. Requires permission level 4 and can run from the server console.
File edits do not apply automatically while the game is running. If the reload rejects an edit, CEC keeps the currently active settings.

`/cec blockify`

Finds the Create contraption in the operator's crosshair and asks for confirmation.

`/cec blockify confirm`

Disassembles the pending targeted contraption. The confirmation expires after 30 seconds.

`/cec blockify cancel`

Cancels the pending operation.

The same subcommands are also available under `/createentitycontrol`.
Train carriage contraptions are intentionally not supported by this command.

## Configuration

The mod exposes loader config entries for:

- `blocks_limit`
- `blocks_unmoved`
- `blocks_uncrushable`
- `blocks_crushable`
- `blocks_ignore`
- `block entity max length XZ`
- `block entity max length Y`
- `calculate block stabilize para`
- `block entity max stabilize para`
- `minecart improve`
- `mechanical bearing gear max speed`
- contraption cluster scan and notification settings

Block selectors accept exact block IDs such as `minecraft:stone`, tags such as `#minecraft:logs`, and namespace wildcards such as `create:*`. For example, adding `"create:*"` to `blocks_unmoved` prevents blocks registered under the `create` namespace from being moved.

## Development

This repository is maintained as one multi-version Gradle workspace.

```powershell
.\gradlew.bat compileJavaAllVersions --console=plain --no-daemon
.\gradlew.bat allworkJarJarAllVersions --console=plain --no-daemon
.\gradlew.bat publishInfoAllVersions --console=plain --no-daemon
```

The publishable subprojects are:

- `:forge-1.18.2-0.5.1h`
- `:forge-1.19.2-0.5.1i`
- `:forge-1.20.1-0.5.1j`
- `:forge-1.20.1-6.0.x`
- `:neoforge-1.21.1`
- `:fabric-1.19.2`
- `:fabric-1.20.1`

Release notes are kept in `update/changelog.md`.
