# Create: Entity Control

Create: Entity Control 是一个面向服务器管理的 Create 附属模组，用于给移动结构的装配和移动过程增加可配置限制，并提供一个管理员使用的结构方块化命令。

## 功能

- 配置不能被 Create 结构移动的方块。
- 配置结构内特定方块的数量上限。
- 配置结构在 X/Z 和 Y 方向上的最大跨度。
- 通过不可压碎/可压碎列表调整结构挤压方块时的处理方式。
- 可选启用结构稳定值计算。
- 检测附近多个移动结构形成的结构簇，并应用聚合限制。
- 结构簇长度检查会排除 Create 列车车厢，避免长列车被误拦截。
- 保护原版矿车免受火焰/岩浆伤害，并降低非玩家来源伤害。
- 为机械轴承提供独立的最大旋转速度上限。
- 当安装 Open Parties and Claims 时，提供可选兼容钩子。
- 提供 `/cec blockify` 和 `/createentitycontrol blockify`，允许管理员在确认后将准星指向的非列车 Create 结构解体回方块。

## 支持版本

| 加载器 | Minecraft | Create 目标版本 |
| --- | --- | --- |
| Forge | 1.18.2 | 0.5.1h |
| Forge | 1.19.2 | 0.5.1i |
| Forge | 1.20.1 | 0.5.1j |
| Forge | 1.20.1 | 6.0 |
| NeoForge | 1.21.1 | 6.0.x |
| Fabric | 1.19.2 | 0.5.1i |
| Fabric | 1.20.1 | 6.0.x |

## 命令

`/cec reload`

重新读取 `config/createentitycontrol-common.toml`，无需重启。需要 4 级权限，也可从服务端控制台执行。
运行中保存文件不会自动应用；如果重载拒绝了修改，CEC 会保留当前已生效的配置。

`/cec blockify`

查找管理员准星中的 Create 移动结构，并要求二次确认。

`/cec blockify confirm`

确认并解体待处理结构。确认会在 30 秒后过期。

`/cec blockify cancel`

取消待处理操作。

同样的子命令也可通过 `/createentitycontrol` 使用。
列车车厢结构不支持使用该命令。

## 配置

模组提供以下主要配置项：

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
- 结构簇扫描与提示相关配置

方块选择器支持精确 ID（如 `minecraft:stone`）、标签（如 `#minecraft:logs`）和命名空间通配符（如 `create:*`）。例如，在 `blocks_unmoved` 中加入 `"create:*"`，即可禁止移动注册在 `create` 命名空间下的方块。

## 开发

每个 CEC 成品都包含对应 Minecraft 版本和加载器的 TorqueAPI。玩家无需单独下载 TorqueAPI。

开发时先在 TorqueAPI 仓库构建对应平台的 `1.5.0-SNAPSHOT`。将 `TORQUEAPI_ROOT` 指向该仓库，或在 CEC 根目录创建本机专用的 `torqueapi.local.properties`，写入 `torque_api_root=D:/path/to/TorqueAPI`。命令行参数 `-Ptorque_api_root=...` 优先级最高。

`build.cmd` 默认执行 `packageAllVersions`，从 TorqueAPI 的 `project/<加载器>/<Minecraft 版本>/build/libs` 读取平台包，打包后核对内嵌内容。将 `gradle/cec-common.properties` 切换至正式版本后，可移除本机路径配置，使用 TorqueAPI 的 Maven 仓库。

Fabric 1.21.1 是独立开发目标，仍在七个正式构建目标之外。在仓库根目录用 Java 21 运行
`gradlew.bat -p project/fabric/1.21.1 verifyPublishArtifact`。
此目标使用第三方移植版 [Create Reforged 6.0.10.4](https://github.com/sanufsoiii/create-unofficial/releases/tag/v6.0.10.4-fabric-1.21.1) 编译。
本次测试环境还安装了 Fabric Loader 0.19.1、Fabric API 0.116.11+1.21.1 和 Architectury API 13.0.12（Fabric）。
按[移植版资源说明](https://github.com/sanufsoiii/create-unofficial/blob/master/README.md)，把官方 Create 6.0.10 的 JAR 放在
`resourcepacks/create-1.21.1-6.0.10.jar`。请勿将这个 NeoForge 包放入 Fabric 的 `mods` 目录。

可选的 Open Parties and Claims（OPAC）0.26.3 与此移植版一起启动时会发生 Mixin 冲突。
[OPAC 0.27.6 的更新说明](https://modrinth.com/mod/open-parties-and-claims/version/YuzqKlFY)明确停用了该平台的 Create 支持。
0.34.1 可以启动，但无法为 CEC 拆解提供领地检查。依赖该保护的服务器请勿使用此组合。

本仓库使用一个多版本 Gradle 工作区维护所有发布目标。

Windows 首次构建（或本地 Gradle 缓存尚未预热时，例如 `:forge-1.18.2-0.5.1h` 所需的 `CurseForgeGradle 1.1.24` 与项目 Nexus 仓库路径不同）请先联网运行一次 `.\build.ps1`（或 `build.cmd`）预热依赖缓存，再使用 `--offline`。

```powershell
.\build.ps1 compileJavaAllVersions --console=plain --no-daemon
.\gradlew.bat compileJavaAllVersions --console=plain --no-daemon
.\gradlew.bat allworkJarJarAllVersions --console=plain --no-daemon
.\gradlew.bat publishInfoAllVersions --console=plain --no-daemon
```

当前发布目标：

- `:forge-1.18.2-0.5.1h`
- `:forge-1.19.2-0.5.1i`
- `:forge-1.20.1-0.5.1j`
- `:forge-1.20.1-6.0.x`
- `:neoforge-1.21.1`
- `:fabric-1.19.2`
- `:fabric-1.20.1`

发布日志位于 `update/changelog.md`。
