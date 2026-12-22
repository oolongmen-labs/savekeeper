package labs.oolongmen.savekeeper.common.backup;

import java.nio.file.Path;
import java.util.Locale;

/**
 * 当前 Java 进程启动信息，供外部脚本在停机后重启服务端使用。
 *
 * <p>注意：这里只能尽量还原 java 可执行文件、启动方式（-jar / -cp）、主类/jar 与参数；
 * JVM 启动参数（如 -Xmx、-D 系统属性）不会被记录。若服务端由特定脚本/容器拉起，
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
		String sunCommand = System.getProperty("sun.java.command", "").trim();

		StringBuilder cmd = new StringBuilder(javaBin);

		String[] parts = sunCommand.split("\\s+", 2);
		String first = parts[0];
		String rest = parts.length > 1 ? parts[1] : "";

		if (!first.isEmpty() && first.toLowerCase(Locale.ROOT).endsWith(".jar")) {
			// 原始为 -jar 启动：保持 -jar 方式，避免把 jar 名误当主类。
			cmd.append(" -jar ").append(doubleQuoted(first));
			if (!rest.isEmpty()) {
				cmd.append(" ").append(rest);
			}
		} else {
			if (!classpath.isEmpty()) {
				cmd.append(" -cp ").append(doubleQuoted(classpath));
			}
			if (!sunCommand.isEmpty()) {
				cmd.append(" ").append(sunCommand);
			}
		}

		return new LaunchInfo(System.getProperty("user.dir"), cmd.toString());
	}

	private static String doubleQuoted(String value) {
		return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
	}

	private static boolean isWindows() {
		return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
	}
}
