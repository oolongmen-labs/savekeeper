package labs.oolongmen.savekeeper.common.backup;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * 备份目录命名：&lt;level-name&gt;-&lt;yyyy-MM-dd&gt;，同日重名追加 -2、-3 …。
 */
public final class BackupNaming {

	private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");

	private BackupNaming() {}

	public static String baseName(String levelName, LocalDate date) {
		return levelName + "-" + date.format(DATE);
	}

	/**
	 * 在备份根目录下解析一个不冲突的备份目录。
	 *
	 * @param backupRoot 备份根目录
	 * @param levelName  存档文件夹名
	 * @param date        备份日期
	 * @return 不冲突的目标备份目录
	 */
	public static Path resolveBackupDir(Path backupRoot, String levelName, LocalDate date) {
		String base = baseName(levelName, date);
		Path candidate = backupRoot.resolve(base);
		if (!Files.exists(candidate)) {
			return candidate;
		}
		int seq = 2;
		while (true) {
			candidate = backupRoot.resolve(base + "-" + seq);
			if (!Files.exists(candidate)) {
				return candidate;
			}
			seq++;
		}
	}
}
