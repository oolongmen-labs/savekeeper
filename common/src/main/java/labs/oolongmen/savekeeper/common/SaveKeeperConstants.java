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

	private SaveKeeperConstants() {}
}
