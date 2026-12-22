package labs.oolongmen.savekeeper.common.backup;

import java.nio.file.Path;

/**
 * 平台相关能力抽象，由各版本子项目用 Minecraft/Fabric 接口实现。
 * common 引擎只依赖本接口，不直接引用 Minecraft 类。
 */
public interface PlatformServices {

	/** @return 是否为专用服务端（非单人集成服务端）。 */
	boolean isDedicated();

	/** @return 服务端/程序运行目录。 */
	Path getWorkingDir();

	/** @return 存档文件夹名称（对应 server.properties 的 level-name）。 */
	String getLevelName();

	/** @return 存档文件夹在磁盘上的完整路径。 */
	Path getWorldSourceDir();

	/** 强制把世界数据刷盘。 */
	void saveWorld();

	/** 请求服务端停止（专用服务端流程使用）：主循环退出后由服务端自身完成收尾并退出进程。 */
	void haltServer();

	/** 暂停单人游戏（集成服务端流程使用，专用端为空操作）。 */
	void pauseGame();

	/** 恢复单人游戏（集成服务端流程使用，专用端为空操作）。 */
	void resumeGame();
}
