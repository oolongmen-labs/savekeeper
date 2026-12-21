package labs.oolongmen.savekeeper.common.backup;

import java.nio.file.Path;
import java.util.List;

/**
 * 存档备份管理器（占位实现）。
 *
 * <p>同时覆盖单人整合（集成服务端）与专用服务端两种场景；当前仅保留入口与
 * 接口形状，具体备份逻辑待实现。</p>
 *
 * <p>TODO: 枚举存档、创建备份快照、压缩归档、保留策略、从备份恢复。</p>
 */
public final class WorldBackupManager {

	private static WorldBackupManager instance;

	private WorldBackupManager() {}

	public static synchronized WorldBackupManager getInstance() {
		if (instance == null) {
			instance = new WorldBackupManager();
		}
		return instance;
	}

	/**
	 * 列出当前可备份的存档名称（占位）。
	 *
	 * @return 存档名称列表，当前返回空列表
	 */
	public List<String> listWorlds() {
		return List.of(); // TODO: 实现枚举存档逻辑
	}

	/**
	 * 对指定存档创建一次备份快照（占位）。
	 *
	 * @param worldName 存档名称
	 * @return 备份归档路径
	 */
	public Path backupWorld(String worldName) {
		throw new UnsupportedOperationException("存档备份功能尚未实现"); // TODO
	}
}
