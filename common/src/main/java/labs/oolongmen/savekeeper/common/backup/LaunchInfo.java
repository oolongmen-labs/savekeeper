package labs.oolongmen.savekeeper.common.backup;

import java.nio.file.Path;
import java.util.Locale;

/**
 * 当前 Java 进程启动信息，供外部脚本在停机后重启服务端使用。
 *
 * <p>注意：这里只能还原 java 可执行文件、classpath 与主类/参数；
 * JVM 启动参数（如 -Xmx）不会被记录。若服务端由特定脚本/容器拉起，
 * 请改用外部脚本维护启动命令。</p>
 */
public final class LaunchInfo {

	public final String workingDir;
	public final String command;

	private LaunchInfo(String workingDir, String command) {
		this.workingDir = workingDir;
		this.command = command;
	}

	public static LaunchInfo capture() {
		String javaBin = Path.of(System.getProperty("java.home"), "bin",
				isWindows() ? "java.exe" : "java").toString();
		String classpath = System.getProperty("java.class.path", "");
		String sunCommand = System.getProperty("sun.java.command", "");
		StringBuilder cmd = new StringBuilder(javaBin);
		if (!classpath.isEmpty()) {
			cmd.append(" -cp "").append(classpath).append(""");
		}
		if (!sunCommand.isEmpty()) {
			cmd.append(" ").append(sunCommand);
		}
		return new LaunchInfo(System.getProperty("user.dir"), cmd.toString());
	}

	private static boolean isWindows() {
		return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
	}
}
