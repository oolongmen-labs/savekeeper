# SaveKeeper

## 中文

### 简介

SaveKeeper 是一个 **Fabric 模组模板**，采用 Gradle 多项目（子母项目）结构，按 Minecraft 版本拆分独立子项目。模板同时支持**客户端与服务端**（单人整合的集成服务端、专用服务端均可加载），并预留了**存档备份**模块的占位入口；当前版本不含具体业务功能。

### 特性

- 双端通用入口（`main` entrypoint）：集成服务端与专用服务端均会加载。
- 客户端入口（`client` entrypoint）：仅物理客户端加载。
- 公共代码抽取到 `common` 纯 Java 模块，各版本子项目复用。
- 存档备份管理器 `WorldBackupManager` 仅保留接口形状与 TODO，**尚未实现任何备份/恢复逻辑**。

### 支持版本

各版本的 Loom、Fabric Loader、Fabric API、Java 版本均对照官方 [FabricMC/fabric-example-mod](https://github.com/FabricMC/fabric-example-mod) 对应分支核实。

| 请求支持范围 | 子项目目录 | Minecraft | Fabric Loader | Fabric API | Java |
| --- | --- | --- | --- | --- | --- |
| 1.20.1 | `versions/1.20.1` | 1.20.1 | 0.20.1 | 0.92.13+1.20.1 | 17 |
| 1.20.4 | `versions/1.20.4` | 1.20.4 | 0.20.1 | 0.97.3+1.20.4 | 17 |
| 1.21.1 | `versions/1.21.1` | 1.21.1 | 0.20.1 | 0.116.19+1.21.1 | 21 |
| 1.21.4 | `versions/1.21.4` | 1.21.4 | 0.20.1 | 0.119.4+1.21.4 | 21 |
| 1.21.11 | `versions/1.21.11` | 1.21.11 | 0.20.1 | 0.141.7+1.21.11 | 21 |
| 26.1.x | `versions/26.1.2` | 26.1.2 | 0.20.1 | 0.155.5+26.1.2 | 25 |
| 26.2 | `versions/26.2` | 26.2 | 0.20.1 | 0.161.2+26.2 | 25 |
| 26.3 | `versions/26.3` | 26.3 | 0.20.1 | 0.170.0+26.3 | 25 |
| 26.4.x | `versions/26.4.1` | 26.4.1 | 0.20.1 | 0.170.0+26.4.1 | 25 |

> 映射说明：1.20.1–1.21.11 使用官方 Mojang 官方映射（`loom.officialMojangMappings()`）；26.x 沿用官方模板默认映射方案。

### 目录结构

```
savekeeper/
├── settings.gradle                  # 子项目注册：common + versions/*
├── build.gradle                     # 根项目公共配置
├── gradle.properties
├── common/                          # 双端共享纯 Java 模块（不依赖 Minecraft）
│   └── src/main/java/labs/oolongmen/savekeeper/common/
│       ├── SaveKeeperConstants.java
│       └── backup/WorldBackupManager.java
└── versions/                        # 每个目录对应一个 Minecraft 版本
    ├── 1.20.1/
    │   ├── build.gradle
    │   ├── gradle.properties
    │   └── src/
    │       ├── main/java/labs/oolongmen/savekeeper/SaveKeeperMod.java
    │       ├── main/resources/fabric.mod.json
    │       └── client/java/labs/oolongmen/savekeeper/client/SaveKeeperClient.java
    ├── 1.20.4/
    ├── 1.21.1/
    ├── 1.21.4/
    ├── 1.21.11/
    ├── 26.1.2/
    ├── 26.2/
    ├── 26.3/
    └── 26.4.1/
```

### 构建

首次在本地生成 Gradle Wrapper（仓库未内置 wrapper jar）：

```bash
gradle wrapper --gradle-version 9.9.4
```

编译指定版本子项目（产物在 `versions/<目录>/build/libs/`）：

```bash
./gradlew :versions:1.20.1:build
```

也可直接在 IntelliJ IDEA / Android Studio 中以 Gradle 项目导入。

### 入口与占位说明

- `SaveKeeperMod`（main 入口）：双端通用，集成服务端与专用服务端均加载。
- `SaveKeeperClient`（client 入口）：仅客户端加载。
- `WorldBackupManager`：存档备份占位实现，`listWorlds()` 返回空列表，`backupWorld(...)` 抛出 `UnsupportedOperationException`；具体备份、压缩、保留策略与恢复逻辑待在 `common` 模块实现。

### 新增功能指引

1. 双端通用代码写入 `common` 模块；仅客户端代码写入对应版本子项目的 `src/client/`。
2. 新增 Minecraft 版本时，在 `versions/` 下复制一个现有版本子项目，按上表更新 `gradle.properties` 与 `build.gradle` 中的 Java 版本、插件与依赖配置。
3. 模组 ID、包名、显示名集中在 `SaveKeeperConstants`；`fabric.mod.json` 中的 `id` 需与常量保持一致。

### 更新记录

- **初始版本**：创建多版本 Fabric 模组模板，覆盖 1.20.1 / 1.20.4 / 1.21.1 / 1.21.4 / 1.21.11 / 26.1.2 / 26.2 / 26.3 / 26.4.1；含双端入口、公共 `common` 模块与存档备份占位管理器。

---

## English

### Overview

SaveKeeper is a **Fabric mod template** organized as a Gradle multi-project build, with one subproject per Minecraft version. It ships with both a **common (server/client) entrypoint** and a **client entrypoint**, and works on both integrated (single-player) servers and dedicated servers. A world-save backup manager is reserved as a placeholder; no concrete gameplay features are included yet.

### Features

- Common entrypoint loaded on both integrated and dedicated servers.
- Client entrypoint loaded only on physical clients.
- Shared code lives in the plain-Java `common` module, reused by every version subproject.
- `WorldBackupManager` is a placeholder: no backup/restore logic is implemented yet.

### Supported versions

Loom, Fabric Loader, Fabric API and Java versions were verified against the matching branches of the official [FabricMC/fabric-example-mod](https://github.com/FabricMC/fabric-example-mod) repository.

| Requested range | Subproject directory | Minecraft | Fabric Loader | Fabric API | Java |
| --- | --- | --- | --- | --- | --- |
| 1.20.1 | `versions/1.20.1` | 1.20.1 | 0.20.1 | 0.92.13+1.20.1 | 17 |
| 1.20.4 | `versions/1.20.4` | 1.20.4 | 0.20.1 | 0.97.3+1.20.4 | 17 |
| 1.21.1 | `versions/1.21.1` | 1.21.1 | 0.20.1 | 0.116.19+1.21.1 | 21 |
| 1.21.4 | `versions/1.21.4` | 1.21.4 | 0.20.1 | 0.119.4+1.21.4 | 21 |
| 1.21.11 | `versions/1.21.11` | 1.21.11 | 0.20.1 | 0.141.7+1.21.11 | 21 |
| 26.1.x | `versions/26.1.2` | 26.1.2 | 0.20.1 | 0.155.5+26.1.2 | 25 |
| 26.2 | `versions/26.2` | 26.2 | 0.20.1 | 0.161.2+26.2 | 25 |
| 26.3 | `versions/26.3` | 26.3 | 0.20.1 | 0.170.0+26.3 | 25 |
| 26.4.x | `versions/26.4.1` | 26.4.1 | 0.20.1 | 0.170.0+26.4.1 | 25 |

> Mappings: 1.20.1–1.21.11 use official Mojang mappings (`loom.officialMojangMappings()`); 26.x follow the default mappings used by the official template.

### Layout

```
savekeeper/
├── settings.gradle                  # Registers common + versions/* subprojects
├── build.gradle                    # Root project common configuration
├── gradle.properties
├── common/                          # Shared plain-Java module (no Minecraft dependency)
│   └── src/main/java/labs/oolongmen/savekeeper/common/
│       ├── SaveKeeperConstants.java
│       └── backup/WorldBackupManager.java
└── versions/                        # One directory per Minecraft version
    ├── 1.20.1/
    │   ├── build.gradle
    │   ├── gradle.properties
    │   └── src/
    │       ├── main/java/labs/oolongmen/savekeeper/SaveKeeperMod.java
    │       ├── main/resources/fabric.mod.json
    │       └── client/java/labs/oolongmen/savekeeper/client/SaveKeeperClient.java
    └── ... (eight more version subprojects)
```

### Build

Generate the Gradle Wrapper locally first (the wrapper jar is not bundled):

```bash
gradle wrapper --gradle-version 9.9.4
```

Build a specific version (output jars go to `versions/<dir>/build/libs/`):

```bash
./gradlew :versions:1.20.1:build
```

You can also import the directory directly as a Gradle project in IntelliJ IDEA / Android Studio.

### Entrypoints and placeholders

- `SaveKeeperMod` (main entrypoint): shared by integrated and dedicated servers.
- `SaveKeeperClient` (client entrypoint): loaded only on physical clients.
- `WorldBackupManager`: placeholder backup implementation. `listWorlds()` returns an empty list and `backupWorld(...)` throws `UnsupportedOperationException`; backup snapshots, archiving, retention and restore are to be implemented in the `common` module.

### Adding features

1. Put shared code in the `common` module; client-only code goes into `src/client/` of the matching version subproject.
2. To add a Minecraft version, copy an existing subproject under `versions/` and update `gradle.properties` plus the Java version, plugin and dependencies in `build.gradle`.
3. Mod ID, package and display name are centralized in `SaveKeeperConstants`; the `id` in `fabric.mod.json` must match the constant.

### Changelog

- **Initial release**: multi-version Fabric mod template covering 1.20.1 / 1.20.4 / 1.21.1 / 1.21.4 / 1.21.11 / 26.1.2 / 26.2 / 26.3 / 26.4.1, with common and client entrypoints, a shared `common` module and a placeholder world-save backup manager.
