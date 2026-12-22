package labs.oolongmen.savekeeper.common.backup;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;

/**
 * 拉起脱离当前进程的外部备份脚本。
 */
public class ScriptLauncher {

	/**
	 * @param taskFile 备份任务文件路径
	 * @throws IOException 进程启动失败
	 */
	public void launch(Path taskFile) throws IOException {
		Path scriptDir = Scripts.ensureExtracted();
		ProcessBuilder pb;
		if (isWindows()) {
			Path bat = scriptDir.resolve("backup.bat");
			pb = new ProcessBuilder("cmd", "/c", bat.toString(), taskFile.toString());
		} else {
			Path sh = scriptDir.resolve("backup.sh");
			pb = new ProcessBuilder("sh", sh.toString(), taskFile.toString());
		}
		pb.directory(new File(System.getProperty("user.dir")));
		pb.redirectErrorStream(true);
		pb.start();
	}

	private boolean isWindows() {
		return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
	}
}
