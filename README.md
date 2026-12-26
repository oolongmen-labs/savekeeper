# SaveKeeper

## 中文

### 简介

SaveKeeper 是一个 **Fabric 模组模板**，采用 Gradle 多项目（子母项目）结构，按 Minecraft 版本拆分独立子项目。模板同时支持**客户端与服务端**（单人整合的集成服务端、专用服务端均可加载），并实现了一套**停机备份**方案：游戏内命令触发，先把世界数据刷盘，再在世界静止的状态下复制存档文件夹（不打 zip）。

### 备份功能

**触发命令**：`/savekeeper backup`。

**权限**：集成服务端（单人）权限等级 0，所有玩家可用；专用服务端需要 OP（等级 2）。

**备份位置**：程序运行目录下的 `backup/` 文件夹，命名为 `<存档文件夹名>-<yyyy-MM-dd>`；同一天重名时自动追加 `-2`、`-3` … 序号。备份为**文件夹整目录复制**，不打包压缩。复制时会**跳过 `session.lock`**，避免恢复备份时残留锁文件。

**保留上限（每世界独立）**：上限存放在**存档文件夹内**的 `savekeeper.properties` 中，因此每个世界单独设定、没有全局限制。

```properties
# 最多保留的备份个数；0 表示不限制（默认）
max-backups=5
```

- 未配置或配置为 `0` 时**不限制**，永不自动删除。
- 超过上限时在备份完成后删除**最旧的**备份，直到数量回到上限；排序按备份名中的日期与同日序号（不依赖文件时间）。
- 只统计与当前世界同名前缀的备份（`<世界名>-<日期>[-序号]`），多世界共用 `backup/` 时互不影响。
- 配置也可以在游戏内修改：`/savekeeper config`（查看当前值与配置文件路径）、`/savekeeper config max-backups [个数]`（查看/设置，0 = 不限制）。

> 该配置文件是 Minecraft 的未知文件，原版加载存档时会直接忽略，**卸载模组后存档仍可正常加载**；模组不会改动 `level.dat` 等原版文件。当前世界路径取自服务端自身的世界路径（`MinecraftServer#getWorldPath(LevelResource.ROOT)`），因此客户端存在多个世界时也能准确定位到正在游玩的那一个。

#### 专用服务端流程（停机备份 + 外部脚本复制 + 自动重启）

1. 执行命令后，模组先调用服务端把世界数据强制刷盘；
2. 写出备份任务描述文件（源目录、目标目录、工作目录、重启命令、当前进程 PID），同时生成 shell 与 batch 两种格式；
3. 拉起脱离当前进程的外部跨平台脚本（`.sh` / `.bat`），脚本按 PID 等待服务端进程真正退出后复制存档，再按记录的启动命令重启服务端；
4. 模组随后请求服务端停止（`halt`），主循环退出后由服务端自身完成收尾保存与线程清理，进程退出，世界文件句柄随之释放；
5. 服务端随脚本自动重启，启动完成后按存档内配置的上限清理多余的最旧备份。

> 重启命令由模组在启动时记录自身的 Java 可执行文件、**JVM 启动参数（如 `-Xmx`、`-D`）**、启动方式（`-jar` / `-cp`）与主类/参数；调试代理参数（`-agentlib:jdwp` 等）会被剔除，避免重启时端口冲突。若服务端由特定脚本或容器拉起，建议在外部脚本中维护启动命令。

#### 集成服务端流程（单人游戏暂停后模组内复制）

1. 模拟按下 Esc 打开暂停菜单，冻结集成服务端 tick；
2. 保存世界；
3. 模组内递归复制存档文件夹到 `backup/`（跳过 `session.lock`）；
4. 复制完成后立即按本世界配置上限清理最旧备份；
5. 无论成功与否，最终都关闭暂停菜单、恢复游戏。

### 特性

- 双端通用入口（`main` entrypoint）：集成服务端与专用服务端均会加载。
- 客户端入口（`client` entrypoint）：仅物理客户端加载。
- 公共代码抽取到 `common` 纯 Java 模块，各版本子项目复用；`common` 不直接引用 Minecraft 类，平台能力通过 `PlatformServices` 接口隔离。各版本子项目通过 `include project(':common')` 把 `common` 以嵌套 jar（`META-INF/jars/common-1.0.0.jar`）形式打入模组 jar（JiJ）。
- 备份流程由 `BackupOrchestrator` 编排，带进行中互斥锁，避免重复触发。
- 备份数量上限按世界独立配置（存于存档内 `savekeeper.properties`），`BackupRetention` 按日期与同日序号排序删除最旧备份。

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
├── LICENSE                          # MIT
├── common/                          # 双端共享纯 Java 模块（不依赖 Minecraft）
│   └── src/main/
│       ├── java/labs/oolongmen/savekeeper/
│       │   ├── common/SaveKeeperConstants.java
│       │   └── common/backup/
│       │       ├── BackupOrchestrator.java   # 备份流程编排
│       │       ├── BackupNaming.java         # 备份目录命名与序号
│       │       ├── BackupRetention.java      # 备份数量上限与最旧备份清理
│       │       ├── WorldSettings.java        # 存档内每世界配置（max-backups）
│       │       ├── BackupTask.java          # 任务描述文件（shell / batch 双格式）
│       │       ├── BackupResult.java
│       │       ├── PlatformServices.java     # 平台能力抽象接口
│       │       ├── LaunchInfo.java           # 进程启动信息捕获
│       │       ├── Scripts.java               # 脚本资源解压
│       │       ├── ScriptLauncher.java      # 拉起脱离进程的外部脚本
│       │       ├── WorldCopier.java          # 整目录递归复制
│       │       ├── ClientPauseHook.java
│       │       └── ClientPauseHolder.java
│       └── resources/scripts/
│           ├── backup.sh             # Linux/macOS 停机备份脚本
│           └── backup.bat             # Windows 停机备份脚本
└── versions/                        # 每个目录对应一个 Minecraft 版本
    └── <版本>/
        ├── build.gradle
        ├── gradle.properties
        └── src/
            ├── main/java/labs/oolongmen/savekeeper/
            │   ├── SaveKeeperMod.java          # 命令注册入口
            │   └── FabricPlatformServices.java  # 平台能力实现
            ├── main/resources/fabric.mod.json
            └── client/java/labs/oolongmen/savekeeper/client/SaveKeeperClient.java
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

`.gitignore` 只忽略 `build/` 下的中间件：`**/build/libs/*.jar` 会入库（`-sources.jar` / `-javadoc.jar` 除外），因此每次编译后可把新的模组 jar 一并提交，`versions/<目录>/build/libs/savekeeper-<版本>.jar` 随仓库分发。

也可直接在 IntelliJ IDEA 中以 Gradle 项目导入。

### 已实现与待核对

**已实现**

- 命令与权限：`/savekeeper backup`；集成服务端权限等级 0（所有玩家），专用服务端需 OP（等级 2）。
- 专用服务端：刷盘 → 写任务文件 → 拉起外部脚本 → 请求停机；脚本按 PID 等待进程退出后复制存档并按记录命令重启。
- 集成服务端：暂停 → 刷盘 → 模组内整目录复制 → 按上限清理 → 恢复。
- 备份目录命名、同日序号递增；文件夹复制（跳过 `session.lock`），不打 zip。
- 每世界独立的备份保留上限（存档内 `savekeeper.properties`，`0` = 不限制），超限删除最旧备份；命令 `/savekeeper config max-backups <个数>` 可查看/设置。
- 跨平台脚本 `backup.sh` / `backup.bat`，随 `common` jar 打包并在运行时解压到 `.savekeeper-scripts/`。
- 整仓 MIT 协议。

**1.20.1 专用服务端已在虚拟环境实测通过**

- 命令触发后跨维度刷盘成功；任务文件同时写出 shell（`KEY='value'`）与 batch（`set "KEY=value"`）两种格式。
- 脚本经 `setsid` 脱离父进程存活；服务端经 `halt(false)` 正常收尾退出，未出现主循环空转挂起。
- 整目录复制出 `backup/<存档名>-<yyyy-MM-dd>`，文件中不含 `session.lock`；任务文件复制后被删除。
- 重启命令完整保留 `-Xmx1G -Xms512M` 等 JVM 参数，服务端按 `-jar` 方式自动重启，模组与嵌套 `common` 均正常加载。
- 保留上限：`/savekeeper config max-backups 2` 写入 `world/savekeeper.properties`；启动时按上限清理，同日 `-2` 序号按数字排序（`-10` 优先级高于 `-2`，不依赖文件时间），其他世界的备份不受影响。
- 移除模组 jar 后重新启动，带 `savekeeper.properties` 的存档仍能正常加载。

**26.4.1 专用服务端已在虚拟环境实测通过**

- 启动加载正常（Fabric Loader 0.20.1 + Fabric API 0.170.0+26.4.1 + Java 25），`/savekeeper config` 回显绝对路径与当前上限。
- `/savekeeper config max-backups 1` 写入 `world/savekeeper.properties`；`/savekeeper backup` 触发跨维度刷盘 → `halt(false)` 停机 → 外部脚本按 PID 等待后复制出 `backup/world-2026-12-26`（不含 `session.lock`，任务文件复制后删除）→ 自动重启，`-Xmx1G -Xms512M` 与 truststore 参数均被保留。
- 重启后启动钩子按存档内上限清理，日志打印「已按存档内配置上限清理 2 个最旧备份」，同批次的 `otherworld-*` 备份未被误删。
- 移除模组 jar 后重启，带 `savekeeper.properties` 的 26.4.1 存档仍能正常加载（0.677s 完成启动）。

**26.x 与旧版本的 API 差异（26.4.1 已核对）**

- 权限：`CommandSourceStack#hasPermission(int)` 已移除，改为 `PermissionSet`（`source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)` 等价于原等级 2）。
- 命令注册：Brigadier 的 `requires(...)` 谓词必须是 vanilla 的 `PermissionProviderCheck` 或 Fabric 的 `PermissionPredicates` 包装，直接传普通 lambda 会在注册时抛 `UnsupportedOperationException`；本模组按「集成端放行、专用端要求 GAMEMASTERS」动态判断，使用 `PermissionPredicates.custom(...)` 包装。
- 参数类型：`com.mojang.brigadier.arguments.IntegerArgumentType` 不再是合法命令参数，改用 `net.minecraft.commands.arguments.IntegerArgument`（`integer(int)` / `getInteger(ctx, name)`），否则注册时报 `Invalid argument type: integer(0)`。
- 客户端：`Minecraft#setScreen` 改为 `setScreenAndShow`，暂停菜单仍为 `PauseScreen(boolean)`。
- 构建：26.4.1 首次编译需要联网（下载 MC 26.4.1 依赖与 Loom 插件）；Java 侧 TLS 若不信任沙箱出口 CA 会报 `PKIX path building failed`，需为本机 JVM 指定包含该 CA 的 truststore。

**1.20.4 与 1.21.1 专用服务端已在虚拟环境实测通过**

| 版本 | 运行 JDK | 启动 | 配置读写 | 停机备份 | 自动重启 | 启动清理 | 备份内容 |
|---|---|---|---|---|---|---|---|
| 1.20.4 | 17 | `Done (36.287s)` | 回显 + 写入 `max-backups=1` | `backup/world-2026-12-26` | 保留 `-Xmx1G -Xms512M` 与 truststore 参数 | 清理 2 个最旧备份，`otherworld-*` 未动 | 无 `session.lock`，含 `DIM-1`/`DIM1` |
| 1.21.1 | 25 | `Done (14.680s)` | 同上 | `backup/world-2026-12-26` | 同上 | 同上 | 无 `session.lock`，含 `DIM-1`/`DIM1` |

- 两版本均使用 Fabric Loader 0.20.1 + 对应 Fabric API（1.20.4 用 `0.97.3+1.20.4`，1.21.1 用 `0.116.19+1.21.1`），`fabric.mod.json` 的 `java >=25` 约束只在 26.x 版本上生效。
- 1.21.1 官方要求 Java 21，本次直接用 Java 25 运行通过（编译 `release=21` 不变）。
- 停机备份后由脚本重启的进程写入同一目录，清理日志落在 `.savekeeper-scripts/backup.log`。

**其余版本与场景待逐版本核对/实测**

- 1.20.1 / 1.20.4 / 1.21.1 / 26.4.1 已构建出 jar 并完成专用端实测；1.21.4 / 1.21.11 / 26.1.2 / 26.2 / 26.3 尚未编译，需联网后逐个核对（26.1.2 / 26.2 / 26.3 与 26.4.1 同属 26.x，预计需要同样的三处 API 适配）。
- 客户端 `PauseScreen` 构造参数：1.20.1 与 1.20.4/1.21.1 均为 `PauseScreen(boolean)`，26.4.1 同为 `PauseScreen(boolean)` 但入口改为 `Minecraft#setScreenAndShow`；其余版本未核对。
- 集成服务端（单人暂停 → 模组内复制 → 清理 → 恢复）流程尚未在无头环境实测。
- 1.20.1 已核对的官方映射：`MinecraftServer#saveAllChunks(boolean, boolean, boolean)`、`#halt(boolean)`、`#isDedicatedServer()`、`#getWorldPath(LevelResource)` 与 `LevelResource.ROOT`；命令侧 `net.minecraft.commands.CommandSourceStack#getServer()`、`#hasPermission(int)`、`#sendSuccess(Supplier<Component>, boolean)`。
- Windows 批处理为尽力支持：PID 等待用 `tasklist` 轮询，值中含 `%`、`&` 等特殊字符时可能解析异常，复杂启动命令建议在外部脚本中维护。

### 新增功能指引

1. 双端通用代码写入 `common` 模块；仅客户端代码写入对应版本子项目的 `src/client/`。
2. 新增 Minecraft 版本时，在 `versions/` 下复制一个现有版本子项目，按上表更新 `gradle.properties` 与 `build.gradle` 中的 Java 版本、插件与依赖配置。
3. 模组 ID、包名、显示名集中在 `SaveKeeperConstants`；`fabric.mod.json` 中的 `id` 需与常量保持一致。

### 更新记录

- **初始版本**：创建多版本 Fabric 模组模板，覆盖 1.20.1 / 1.20.4 / 1.21.1 / 1.21.4 / 1.21.11 / 26.1.2 / 26.2 / 26.3 / 26.4.1；含双端入口、公共 `common` 模块与存档备份占位管理器。
- **停机备份功能**：实现专用服务端“刷盘 → 外部脚本停机复制 → 自动重启”与集成服务端“暂停 → 刷盘 → 模组内复制 → 恢复”两条流程；新增备份目录命名、整目录复制、跨平台备份脚本与进程启动信息捕获；协议由 CC0 改为 MIT。
- **1.20.1 专用端实测修复**：停机改为请求 `halt(false)`（原先误调 `stopServer()` 导致主循环不退出、进程空转挂起）；任务文件改为单引号 `KEY='value'` 赋值行并由脚本 source 读取；外部脚本以 `setsid` 脱离父进程存活；重启命令按 `-jar` / `-cp` 方式正确重建；各版本子项目统一 `include` 嵌套打包 `common`。1.20.1 专用服务端在虚拟环境完成“停机 → 复制 → 自动重启”全流程复测。
- **1.20.4 与 1.21.1 构建并入测**：两个版本 `:versions:<ver>:build` 均产出 jar，并在虚拟环境走通「启动 → `/savekeeper config` → `max-backups 1` → 停机备份 → 自动重启 → 启动清理」全流程；1.21.1 直接在 Java 25 上运行通过。构建侧确认：之前 `fabric-loom-remap` 解析失败的真实原因是 JVM 未信任沙箱出口 CA（错误信息伪装成 `Plugin ... was not found`），为本机 JVM 指定含该 CA 的 truststore 后 1.20.1 / 1.20.4 / 1.21.1 均可正常构建。
- **编译产物入库**：`.gitignore` 改为只忽略 `build/` 中间件、保留 `**/build/libs/*.jar`（不含 sources / javadoc），与 `sc-era`、`serverlang` 等仓库一致；已提交 1.20.1 与 26.4.1 的模组 jar 以及 `common` 公共 jar。
- **26.4.1 适配与实测**：按 26.x 新 API 修正三处——权限改用 `PermissionSet` + `PermissionPredicates.custom(...)` 包装的动态谓词（普通 lambda 会让命令注册抛 `UnsupportedOperationException`）、命令整数参数改用 `net.minecraft.commands.arguments.IntegerArgument`、客户端改用 `Minecraft#setScreenAndShow` 配 `PauseScreen(boolean)`；`:versions:26.4.1:build` 产出 jar，并在虚拟环境的 26.4.1 专用服务端完成「加载 → 配置读写 → 停机备份 → 自动重启 → 启动清理 → 卸载模组后存档仍可加载」全流程实测。
- **保留上限与权限调整**：新增存档内每世界配置 `savekeeper.properties`（`max-backups`，`0` = 不限制，默认不限制）与 `/savekeeper config [max-backups [个数]]` 命令；超限时按日期与同日序号删除最旧备份；集成端权限降为 0、专用端保持 OP 2；备份跳过 `session.lock`；专用端脚本改为按 PID 等待进程退出（含 `/proc` 僵尸进程判断与超时兜底）；重启命令记录并还原 JVM 启动参数（剔除调试代理）；新增 shell / batch 双格式任务文件；1.20.4 与 1.21.1 子项目同步修正并编译通过。

---

## English

### Overview

SaveKeeper is a **Fabric mod template** organized as a Gradle multi-project build, with one subproject per Minecraft version. It ships with both a **common (server/client) entrypoint** and a **client entrypoint**, and works on both integrated (single-player) servers and dedicated servers. It implements a **stop-the-world backup**: triggered by an in-game command, the world is flushed to disk first, then the save folder is copied while the world is quiesced (folder copy, no zip).

### Backup feature

**Command**: `/savekeeper backup`.

**Permission**: integrated (single-player) server uses permission level 0, so every player can use it; a dedicated server requires OP (level 2).

**Location**: the `backup/` folder under the program working directory, named `<save-folder-name>-<yyyy-MM-dd>`; same-day name collisions get `-2`, `-3`, … suffixes. Backups are copied as **whole folders**, never zipped. `session.lock` is **skipped** during the copy so a restored backup carries no stale lock.

**Retention limit (per world)**: the limit lives in `savekeeper.properties` **inside the save folder**, so each world has its own value and there is no global cap.

```properties
# Maximum number of backups to keep; 0 means unlimited (default)
max-backups=5
```

- Unset or `0` means **unlimited**; nothing is deleted automatically.
- When the limit is exceeded, the **oldest** backups are deleted after a backup completes until the count is back at the limit. Ordering uses the date and same-day sequence embedded in the name, not file timestamps.
- Only backups whose name matches the current world prefix (`<world>-<date>[-seq]`) are counted, so worlds sharing `backup/` do not affect each other.
- The value can also be changed in game: `/savekeeper config` (show value and config path), `/savekeeper config max-backups [count]` (show/set, 0 = unlimited).

> The config file is an unknown file to Minecraft, which ignores it when loading a world, so **saves still load normally after the mod is uninstalled**; the mod never touches vanilla files such as `level.dat`. The current world path comes from the server itself (`MinecraftServer#getWorldPath(LevelResource.ROOT)`), so the right world is used even when the client has several.

#### Dedicated server flow (stop the world → external script copies → auto restart)

1. On command, the mod first forces the server to flush world data to disk.
2. It writes backup task files (source dir, target dir, working dir, restart command, current PID) in both shell and batch formats.
3. It launches a detached cross-platform script (`.sh` / `.bat`); the script waits for the server process to actually exit (PID polling), copies the save, then relaunches the server with the recorded start command.
4. The mod then requests the server to halt; once the main loop exits, the server itself finishes final saves and thread cleanup, the process exits, and world file handles are released.
5. The server restarts automatically; on startup it prunes the oldest backups beyond the per-world limit.

> The restart command is captured at startup: Java executable, **JVM flags (e.g. `-Xmx`, `-D`)**, launch style (`-jar` / `-cp`), and main class/jar plus arguments. Debug agent flags (`-agentlib:jdwp`, …) are stripped to avoid port conflicts on restart. If the server is launched by a custom script or container, maintain the start command in that external script.

#### Integrated server flow (pause, copy in-mod, prune, resume)

1. Simulate pressing Esc to open the pause menu and freeze the integrated server tick.
2. Save the world.
3. Recursively copy the save folder into `backup/` inside the mod (skipping `session.lock`).
4. Prune the oldest backups beyond this world's limit right after the copy.
5. Always close the pause menu and resume the game in the `finally` block.

### Features

- Common entrypoint loaded on both integrated and dedicated servers.
- Client entrypoint loaded only on physical clients.
- Shared code lives in the plain-Java `common` module, reused by every version subproject; `common` never references Minecraft classes directly, and platform capabilities are isolated behind the `PlatformServices` interface. Each version subproject nests `common` into the mod jar as a nested jar (`META-INF/jars/common-1.0.0.jar`) via `include project(':common')` (JiJ).
- The flow is orchestrated by `BackupOrchestrator` with an in-progress mutex to prevent concurrent triggers.
- The retention limit is configured per world (in-save `savekeeper.properties`); `BackupRetention` deletes the oldest backups by date and same-day sequence.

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
├── LICENSE                          # MIT
├── common/                          # Shared plain-Java module (no Minecraft dependency)
│   └── src/main/
│       ├── java/labs/oolongmen/savekeeper/
│       │   ├── common/SaveKeeperConstants.java
│       │   └── common/backup/
│       │       ├── BackupOrchestrator.java
│       │       ├── BackupNaming.java
│       │       ├── BackupRetention.java
│       │       ├── WorldSettings.java
│       │       ├── BackupTask.java
│       │       ├── BackupResult.java
│       │       ├── PlatformServices.java
│       │       ├── LaunchInfo.java
│       │       ├── Scripts.java
│       │       ├── ScriptLauncher.java
│       │       ├── WorldCopier.java
│       │       ├── ClientPauseHook.java
│       │       └── ClientPauseHolder.java
│       └── resources/scripts/
│           ├── backup.sh
│           └── backup.bat
└── versions/                        # One directory per Minecraft version
    └── <version>/
        ├── build.gradle
        ├── gradle.properties
        └── src/
            ├── main/java/labs/oolongmen/savekeeper/
            │   ├── SaveKeeperMod.java
            │   └── FabricPlatformServices.java
            ├── main/resources/fabric.mod.json
            └── client/java/labs/oolongmen/savekeeper/client/SaveKeeperClient.java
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

`.gitignore` only ignores intermediates under `build/`: `**/build/libs/*.jar` is committed (`-sources.jar` / `-javadoc.jar` excluded), so a freshly built mod jar can be pushed with the code and `versions/<dir>/build/libs/savekeeper-<version>.jar` ships with the repository.

You can also import the directory directly as a Gradle project in IntelliJ IDEA.

### Implemented and pending verification

**Implemented**

- Commands and permissions: `/savekeeper backup`; permission level 0 on integrated servers (every player), OP (level 2) on dedicated servers.
- Dedicated server: flush → write task files → launch external script → request halt; the script waits for the process by PID, copies the save and restarts with the recorded command.
- Integrated server: pause → flush → in-mod whole-folder copy → prune → resume.
- Backup directory naming and same-day sequence suffix; folder copy (skipping `session.lock`), no zip.
- Per-world retention limit in the in-save `savekeeper.properties` (`0` = unlimited), oldest backups deleted beyond the limit; `/savekeeper config max-backups <count>` shows/sets it.
- Cross-platform `backup.sh` / `backup.bat`, bundled in the `common` jar and extracted to `.savekeeper-scripts/` at runtime.
- Repository-wide MIT license.

**1.20.1 dedicated server verified end-to-end in a virtual environment**

- After the command, all dimensions are flushed to disk; task files are written in both shell (`KEY='value'`) and batch (`set "KEY=value"`) formats.
- The script survives the parent process via `setsid`; the server exits cleanly through `halt(false)` with no main-loop spin/hang.
- The whole save folder is copied to `backup/<save-name>-<yyyy-MM-dd>` with no `session.lock`; the task files are deleted after copy.
- The restart command keeps `-Xmx1G -Xms512M` (and other JVM flags); the server auto-restarts via `-jar` and both the mod and the nested `common` load normally.
- Retention: `/savekeeper config max-backups 2` writes `world/savekeeper.properties`; pruning runs on startup, same-day `-2` sequences are ordered numerically (`-10` newer than `-2`, timestamps ignored), and backups of other worlds are untouched.
- Removing the mod jar and restarting still loads the world that contains `savekeeper.properties`.

**26.4.1 dedicated server verified end-to-end in a virtual environment**

- Loads normally (Fabric Loader 0.20.1 + Fabric API 0.170.0+26.4.1 + Java 25); `/savekeeper config` prints the absolute path and the current limit.
- `/savekeeper config max-backups 1` writes `world/savekeeper.properties`; `/savekeeper backup` flushes all dimensions, exits through `halt(false)`, lets the external script wait by PID and copy `backup/world-2026-12-26` (no `session.lock`, task files deleted), then auto-restarts with `-Xmx1G -Xms512M` and the truststore flags preserved.
- After the restart the startup hook prunes by the in-world limit ("cleaned 2 oldest backups") and leaves `otherworld-*` backups untouched.
- Removing the mod jar and restarting still loads the 26.4.1 world containing `savekeeper.properties` (startup finished in 0.677s).

**26.x API differences versus older versions (verified on 26.4.1)**

- Permissions: `CommandSourceStack#hasPermission(int)` is gone; use `PermissionSet` (`source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)` equals the old level 2).
- Command registration: Brigadier `requires(...)` predicates must be vanilla `PermissionProviderCheck` or wrapped by Fabric `PermissionPredicates`; a plain lambda throws `UnsupportedOperationException` during registration. This mod wraps the dynamic "integrated = allow, dedicated = GAMEMASTERS" check with `PermissionPredicates.custom(...)`.
- Argument types: `com.mojang.brigadier.arguments.IntegerArgumentType` is no longer accepted for commands; use `net.minecraft.commands.arguments.IntegerArgument` (`integer(int)` / `getInteger(ctx, name)`), otherwise registration fails with `Invalid argument type: integer(0)`.
- Client: `Minecraft#setScreen` became `setScreenAndShow`; the pause menu is still `PauseScreen(boolean)`.
- Build: the first 26.4.1 compile needs network access (MC 26.4.1 dependencies and the Loom plugin); the JVM must trust the sandbox egress CA or it fails with `PKIX path building failed`, so point it at a truststore containing that CA.

**1.20.4 and 1.21.1 dedicated servers verified end-to-end in a virtual environment**

| Version | Runtime JDK | Startup | Config | Stop-the-world backup | Auto restart | Startup pruning | Backup content |
|---|---|---|---|---|---|---|---|
| 1.20.4 | 17 | `Done (36.287s)` | prints path, wrote `max-backups=1` | `backup/world-2026-12-26` | kept `-Xmx1G -Xms512M` and truststore flags | pruned 2 oldest, `otherworld-*` untouched | no `session.lock`, contains `DIM-1`/`DIM1` |
| 1.21.1 | 25 | `Done (14.680s)` | same | `backup/world-2026-12-26` | same | same | no `session.lock`, contains `DIM-1`/`DIM1` |

- Both use Fabric Loader 0.20.1 with their own Fabric API (`0.97.3+1.20.4` and `0.116.19+1.21.1`); the `java >=25` dependency in `fabric.mod.json` only applies to the 26.x builds.
- 1.21.1 officially asks for Java 21 and ran fine on Java 25 here (compile target stays `release=21`).
- The restart performed by the external script logs its pruning line into `.savekeeper-scripts/backup.log`.

**Other versions and scenarios still to verify per version**

- 1.20.1 / 1.20.4 / 1.21.1 / 26.4.1 all build jars and passed the dedicated-server test; 1.21.4 / 1.21.11 / 26.1.2 / 26.2 / 26.3 are still unbuilt and need a networked environment (26.1.2 / 26.2 / 26.3 are 26.x too and likely need the same three API adjustments).
- Client `PauseScreen` constructor: 1.20.1 and 1.20.4/1.21.1 take `PauseScreen(boolean)`; 26.4.1 also takes `PauseScreen(boolean)` but the entry point is now `Minecraft#setScreenAndShow`; other versions unchecked.
- The integrated-server (single-player pause → in-mod copy → prune → resume) flow has not been tested in a headless environment.
- Verified 1.20.1 official mappings: `MinecraftServer#saveAllChunks(boolean, boolean, boolean)`, `#halt(boolean)`, `#isDedicatedServer()`, `#getWorldPath(LevelResource)` with `LevelResource.ROOT`; command-side `net.minecraft.commands.CommandSourceStack#getServer()`, `#hasPermission(int)`, `#sendSuccess(Supplier<Component>, boolean)`.
- Windows batch support is best-effort: PID waiting polls `tasklist`, and values containing `%`, `&` etc. may parse incorrectly — keep complex start commands in an external script.

### Adding features

1. Put shared code in the `common` module; client-only code goes into `src/client/` of the matching version subproject.
2. To add a Minecraft version, copy an existing subproject under `versions/` and update `gradle.properties` plus the Java version, plugin and dependencies in `build.gradle`.
3. Mod ID, package and display name are centralized in `SaveKeeperConstants`; the `id` in `fabric.mod.json` must match the constant.

### Changelog

- **Initial release**: multi-version Fabric mod template covering 1.20.1 / 1.20.4 / 1.21.1 / 1.21.4 / 1.21.11 / 26.1.2 / 26.2 / 26.3 / 26.4.1, with common and client entrypoints, a shared `common` module and a placeholder world-save backup manager.
- **Stop-the-world backup**: dedicated-server "flush → external script copies on shutdown → auto restart" and integrated-server "pause → flush → in-mod copy → resume" flows; added backup directory naming, whole-folder copy, cross-platform backup scripts and process launch-info capture; license changed from CC0 to MIT.
- **1.20.1 dedicated-side fixes verified**: shutdown now requests `halt(false)` (previously calling `stopServer()` kept the main loop running and the process spun); the task file uses single-quoted `KEY='value'` lines sourced by the script; the external script detaches from the parent via `setsid`; the restart command is rebuilt correctly as `-jar` / `-cp`; every version subproject now nests `common` via `include`. The 1.20.1 dedicated server completed the "shutdown → copy → auto restart" flow retest in a virtual environment.
- **1.20.4 and 1.21.1 built and verified**: `:versions:1.20.4:build` and `:versions:1.21.1:build` produce jars, and both passed the full dedicated-server flow (start → `/savekeeper config` → `max-backups 1` → stop-the-world backup → auto restart → startup pruning); 1.21.1 ran on Java 25. Root cause of the earlier `fabric-loom-remap` resolution failures was the JVM not trusting the sandbox egress CA (surfaced as a misleading `Plugin ... was not found`); after pointing the JVM at a truststore containing that CA, 1.20.1 / 1.20.4 / 1.21.1 all build normally.
- **Build artifacts tracked**: `.gitignore` now ignores only `build/` intermediates and keeps `**/build/libs/*.jar` (no sources / javadoc), matching the `sc-era` and `serverlang` repositories; the 1.20.1 and 26.4.1 mod jars plus the `common` jar are committed.
- **26.4.1 support and verification**: three fixes for the new 26.x API — permissions moved to `PermissionSet` with a dynamic predicate wrapped by `PermissionPredicates.custom(...)` (plain lambdas made command registration throw `UnsupportedOperationException`), command integer arguments moved to `net.minecraft.commands.arguments.IntegerArgument`, and the client uses `Minecraft#setScreenAndShow` with `PauseScreen(boolean)`; `:versions:26.4.1:build` produces the jar, and the 26.4.1 dedicated server in the virtual environment passed the full flow (load → config read/write → stop-the-world backup → auto restart → startup pruning → world still loads after removing the mod).
- **Retention limit and permission change**: added the per-world `savekeeper.properties` inside the save (`max-backups`, `0` = unlimited, unlimited by default) and the `/savekeeper config [max-backups [count]]` command; the oldest backups are deleted beyond the limit by date and same-day sequence; permission lowered to level 0 on integrated servers while dedicated servers keep OP 2; backups skip `session.lock`; the dedicated-side script now waits for the process by PID (`/proc` zombie detection with timeout fallback); the restart command records and restores JVM flags (debug agents stripped); task files come in both shell and batch formats; the 1.20.4 and 1.21.1 subprojects were synced and compile cleanly.
