package labs.oolongmen.savekeeper.common.backup;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;

/**
 * 拉起脱离当前进程的外部备份脚本。
 *
 * <p>脚本必须在服务端进程退出后继续运行：Linux 下用 {@code setsid} 新建会话，
 * 并把标准输入重定向到 /dev/null、输出落到脚本目录日志，避免随父进程一同结束。</p>
 */
public class ScriptLauncher {

	/**
	 * @param shellTask shell 格式任务文件（backup.sh 使用）
	 * @param batchTask batch 格式任务文件（backup.bat 使用）
	 * @throws IOException 进程启动失败
	 */
	public void launch(Path shellTask, Path batchTask) throws IOException {
		Path scriptDir = Scripts.ensureExtracted();
		File workDir = new File(System.getProperty("user.dir"));
		ProcessBuilder pb;
		if (isWindows()) {
			Path bat = scriptDir.resolve("backup.bat");
			pb = new ProcessBuilder("cmd", "/c", "start", "\"\"", bat.toString(), batchTask.toString());
		} else {
			Path sh = scriptDir.resolve("backup.sh");
			pb = new ProcessBuilder("setsid", "sh", sh.toString(), shellTask.toString());
			pb.redirectInput(ProcessBuilder.Redirect.from(new File("/dev/null")));
			File log = new File(scriptDir.toFile(), "backup.log");
			pb.redirectErrorStream(true);
			pb.redirectOutput(ProcessBuilder.Redirect.appendTo(log));
		}
		pb.directory(workDir);
		pb.start();
	}

	private boolean isWindows() {
		return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
	}
}
