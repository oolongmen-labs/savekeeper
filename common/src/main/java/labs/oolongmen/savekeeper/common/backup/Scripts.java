package labs.oolongmen.savekeeper.common.backup;

import labs.oolongmen.savekeeper.common.SaveKeeperConstants;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;

/**
 * 把打包在模组 jar 内的跨平台备份脚本解压到运行目录。
 */
public final class Scripts {

	private Scripts() {}

	/**
	 * 确保脚本已解压到运行目录下的隐藏脚本目录。
	 *
	 * @return 脚本所在目录
	 */
	public static Path ensureExtracted() throws IOException {
		Path dir = Path.of(System.getProperty("user.dir"), SaveKeeperConstants.SCRIPT_DIR_NAME);
		Files.createDirectories(dir);
		extract("/scripts/backup.sh", dir.resolve("backup.sh"));
		extract("/scripts/backup.bat", dir.resolve("backup.bat"));
		if (!isWindows()) {
			dir.resolve("backup.sh").toFile().setExecutable(true);
		}
		return dir;
	}

	private static void extract(String resource, Path target) throws IOException {
		try (InputStream in = Scripts.class.getResourceAsStream(resource)) {
			if (in == null) {
				throw new IOException("备份脚本资源缺失: " + resource);
			}
			Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
		}
	}

	private static boolean isWindows() {
		return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
	}
}
