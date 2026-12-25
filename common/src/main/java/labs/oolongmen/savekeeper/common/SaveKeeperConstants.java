package labs.oolongmen.savekeeper.common;

/**
 * 模组公共常量。
 */
public final class SaveKeeperConstants {

	/** 模组 ID，需与 fabric.mod.json 中的 id 保持一致。 */
	public static final String MOD_ID = "savekeeper";

	/** 模组显示名。 */
	public static final String MOD_NAME = "SaveKeeper";

	/** 运行目录下备份文件夹名。 */
	public static final String BACKUP_DIR_NAME = "backup";

	/** 脚本解压目录名（隐藏目录）。 */
	public static final String SCRIPT_DIR_NAME = ".savekeeper-scripts";

	/**
	 * 存档内每世界配置文件（位于存档文件夹根目录）。
	 *
	 * <p>Minecraft 读取存档时只读取已知文件，会忽略此未知文件，
	 * 因此卸载模组后存档仍可正常加载。</p>
	 */
	public static final String WORLD_CONFIG_FILE_NAME = "savekeeper.properties";

	/** 存档内配置：最多保留的备份个数（0 表示不限制）。 */
	public static final String KEY_MAX_BACKUPS = "max-backups";

	/** 存档锁文件名，备份时跳过，避免恢复时残留锁。 */
	public static final String SESSION_LOCK_FILE_NAME = "session.lock";

	private SaveKeeperConstants() {}
}
