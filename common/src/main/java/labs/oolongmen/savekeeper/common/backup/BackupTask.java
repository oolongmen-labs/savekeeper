package labs.oolongmen.savekeeper.common.backup;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * 停机备份任务描述，序列化为 properties 文件交给外部脚本读取。
 *
 * @param levelName   存档文件夹名
 * @param sourceDir   存档源目录
 * @param backupDir   目标备份目录
 * @param workingDir  服务端工作目录
 * @param launchCommand 停机后用于重启的命令
 */
public record BackupTask(String levelName, String sourceDir, String backupDir,
                         String workingDir, String launchCommand) {

	private static final String KEY_LEVEL_NAME = "levelName";
	private static final String KEY_SOURCE_DIR = "sourceDir";
	private static final String KEY_BACKUP_DIR = "backupDir";
	private static final String KEY_WORKING_DIR = "workingDir";
	private static final String KEY_LAUNCH_COMMAND = "launchCommand";

	public void write(Path file) throws IOException {
		Properties props = new Properties();
		props.setProperty(KEY_LEVEL_NAME, levelName);
		props.setProperty(KEY_SOURCE_DIR, sourceDir);
		props.setProperty(KEY_BACKUP_DIR, backupDir);
		props.setProperty(KEY_WORKING_DIR, workingDir);
		props.setProperty(KEY_LAUNCH_COMMAND, launchCommand);
		try (OutputStream out = Files.newOutputStream(file)) {
			props.store(out, "SaveKeeper backup task");
		}
	}
}
