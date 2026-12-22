package labs.oolongmen.savekeeper.common.backup;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 停机备份任务描述，序列化为可被备份脚本直接 source 的 shell 文本。
 *
 * @param levelName   存档文件夹名
 * @param sourceDir   存档源目录
 * @param backupDir   目标备份目录
 * @param workingDir 服务端工作目录
 * @param launchCommand 停机后用于重启的命令
 */
public record BackupTask(String levelName, String sourceDir, String backupDir,
                         String workingDir, String launchCommand) {

	public void write(Path file) throws IOException {
		StringBuilder sb = new StringBuilder();
		sb.append("# SaveKeeper backup task (KEY='value', sourced by backup.sh)\n");
		sb.append("LEVEL_NAME=").append(singleQuoted(levelName)).append('\n');
		sb.append("SOURCE_DIR=").append(singleQuoted(sourceDir)).append('\n');
		sb.append("BACKUP_DIR=").append(singleQuoted(backupDir)).append('\n');
		sb.append("WORKING_DIR=").append(singleQuoted(workingDir)).append('\n');
		sb.append("LAUNCH_COMMAND=").append(singleQuoted(launchCommand)).append('\n');
		Files.writeString(file, sb.toString(), StandardCharsets.UTF_8);
	}

	/** 用单引号包裹值，转义内部单引号，便于 shell 直接 source。 */
	private static String singleQuoted(String value) {
		return "'" + value.replace("'", "'\\''") + "'";
	}
}
