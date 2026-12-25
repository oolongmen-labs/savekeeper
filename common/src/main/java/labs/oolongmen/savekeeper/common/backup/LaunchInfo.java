package labs.oolongmen.savekeeper.common.backup;

import java.lang.management.ManagementFactory;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 当前 Java 进程启动信息，供外部脚本在停机后重启服务端使用。
 *
 * <p>记录 java 可执行文件、JVM 启动参数（{@code -Xmx}、{@code -D} 等）、启动方式
 * （{@code -jar} / {@code -cp}）以及主类或 jar 名与程序参数。
 * 调试代理参数（{@code -agentlib:jdwp} 等）会被剔除，避免重启时调试端口冲突；
 * 若服务端由特定脚本或容器拉起，请改用外部脚本维护启动命令。</p>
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

		for (String arg : jvmArguments()) {
			cmd.append(' ').append(arg.contains(" ") ? doubleQuoted(arg) : arg);
		}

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

	/** 读取 JVM 启动参数，剔除调试代理，避免重启时调试端口冲突。 */
	private static List<String> jvmArguments() {
		List<String> result = new ArrayList<>();
		for (String arg : ManagementFactory.getRuntimeMXBean().getInputArguments()) {
			String lower = arg.toLowerCase(Locale.ROOT);
			if (lower.startsWith("-agentlib:jdwp") || (lower.startsWith("-javaagent:") && lower.contains("jdwp"))) {
				continue;
			}
			result.add(arg);
		}
		return result;
	}

	private static String doubleQuoted(String value) {
		return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
	}

	private static boolean isWindows() {
		return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
	}
}
