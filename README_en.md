# Create: Entity Control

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

Each CEC jar includes TorqueAPI for its Minecraft version and loader. Players
can install the CEC jar without downloading TorqueAPI separately.

For the current `1.5.0-SNAPSHOT`, build the matching platform jars in TorqueAPI
first. Set `TORQUEAPI_ROOT` to that checkout or put `torque_api_root=D:/path/to/TorqueAPI`
in an untracked `torqueapi.local.properties` at the CEC root. The Gradle property
`-Ptorque_api_root=...` takes precedence. CEC reads the original jars from
`project/<loader>/<minecraft>/build/libs` and checks their contents after packaging.
For a release version in `gradle/cec-common.properties`, omit the local setting
to resolve from the TorqueAPI Maven repository.

Fabric 1.21.1 is a separate development target outside the seven release builds.
Run `gradlew.bat -p project/fabric/1.21.1 verifyPublishArtifact` from the
repository root with Java 21. This target compiles against
[Create Reforged 6.0.10.4 for Fabric](https://github.com/sanufsoiii/create-unofficial/releases/tag/v6.0.10.4-fabric-1.21.1),
a third-party port. For the tested setup, install that port, Fabric Loader
0.19.1, Fabric API 0.116.11+1.21.1 and Architectury API 13.0.12 (Fabric).
Follow the [port's asset instructions](https://github.com/sanufsoiii/create-unofficial/blob/master/README.md)
and put the official Create 6.0.10 jar in `resourcepacks/create-1.21.1-6.0.10.jar`.
Keep the NeoForge jar out of the Fabric `mods` folder.

Open Parties and Claims (OPAC) 0.26.3 has a startup mixin conflict with this port.
[OPAC 0.27.6](https://modrinth.com/mod/open-parties-and-claims/version/YuzqKlFY)
disabled Create support on Fabric 1.21.1. OPAC 0.34.1 starts alongside CEC,
but its claim checks are unavailable during disassembly. Avoid this combination
on servers that require those checks.

This repository is maintained as one multi-version Gradle workspace.

On Windows with a fresh Gradle cache (for example `:forge-1.18.2-0.5.1h`, which requires `CurseForgeGradle 1.1.24` via the project Nexus/repository setup), warm the cache online once with `.\build.ps1` (or `build.cmd`) before running `--offline` builds.

```powershell
.\build.ps1 compileJavaAllVersions --console=plain --no-daemon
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
