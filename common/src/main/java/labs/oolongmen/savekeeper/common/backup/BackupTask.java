package labs.oolongmen.savekeeper.common.backup;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 停机备份任务描述，同时序列化为两种平台格式：
 * <ul>
 *   <li>shell 格式（{@code KEY='value'} 赋值行），由 {@code backup.sh} 直接 source；</li>
 *   <li>batch 格式（{@code set "KEY=value"} 行），由 {@code backup.bat} 直接 call。</li>
 * </ul>
 *
 * @param levelName     存档文件夹名
 * @param sourceDir     存档源目录
 * @param backupDir     目标备份目录
 * @param workingDir    服务端工作目录
 * @param launchCommand 停机后用于重启的命令
 * @param serverPid     当前服务端进程 PID，供脚本等待进程真正退出
 */
public record BackupTask(String levelName, String sourceDir, String backupDir,
                         String workingDir, String launchCommand, long serverPid) {

	/** 写出 shell 任务文件。 */
	public void writeShell(Path file) throws IOException {
		StringBuilder sb = new StringBuilder();
		sb.append("# SaveKeeper backup task (KEY='value', sourced by backup.sh)\n");
		for (Map.Entry<String, String> entry : entries().entrySet()) {
			sb.append(entry.getKey()).append('=').append(singleQuoted(entry.getValue())).append('\n');
		}
		Files.writeString(file, sb.toString(), StandardCharsets.UTF_8);
	}

	/** 写出 batch 任务文件（每行一条 {@code set "KEY=value"}，由 backup.bat 直接 call）。 */
	public void writeBatch(Path file) throws IOException {
		StringBuilder sb = new StringBuilder();
		sb.append("@echo off\n");
		sb.append("rem SaveKeeper backup task (called by backup.bat)\n");
		for (Map.Entry<String, String> entry : entries().entrySet()) {
			sb.append("set \"").append(entry.getKey()).append('=').append(entry.getValue()).append("\"\n");
		}
		Files.writeString(file, sb.toString(), StandardCharsets.UTF_8);
	}

	private Map<String, String> entries() {
		Map<String, String> map = new LinkedHashMap<>();
		map.put("LEVEL_NAME", levelName);
		map.put("SOURCE_DIR", sourceDir);
		map.put("BACKUP_DIR", backupDir);
		map.put("WORKING_DIR", workingDir);
		map.put("LAUNCH_COMMAND", launchCommand);
		map.put("SERVER_PID", Long.toString(serverPid));
		return map;
	}

	/** 用单引号包裹值，转义内部单引号，便于 shell 直接 source。 */
	private static String singleQuoted(String value) {
		return "'" + value.replace("'", "'\\''") + "'";
	}
}
