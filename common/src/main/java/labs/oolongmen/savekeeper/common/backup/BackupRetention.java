package labs.oolongmen.savekeeper.common.backup;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * 备份数量限制：超过阈值时删除最老的备份。
 *
 * <p>只处理形如 {@code <世界名>-<yyyy-MM-dd>[-序号]} 的目录，且只处理命名前缀与当前世界一致的备份，
 * 因此多世界共用 {@code backup/} 时各世界的阈值互不影响。0 表示不限制。</p>
 */
public final class BackupRetention {

	private BackupRetention() {}

	/**
	 * 按上限清理最老的备份。
	 *
	 * @param backupRoot 备份根目录
	 * @param levelName  存档文件夹名（用于匹配属于该世界的备份）
	 * @param maxBackups 最多保留个数，0 或负数表示不限制
	 * @return 被删除的备份目录
	 */
	public static List<Path> prune(Path backupRoot, String levelName, int maxBackups) {
		if (maxBackups <= 0 || levelName == null || levelName.isEmpty() || !Files.isDirectory(backupRoot)) {
			return List.of();
		}

		Pattern pattern = Pattern.compile(Pattern.quote(levelName) + "-(\\d{4}-\\d{2}-\\d{2})(?:-(\\d+))?");
		List<Entry> entries = new ArrayList<>();
		try (Stream<Path> stream = Files.list(backupRoot)) {
			stream.filter(Files::isDirectory).forEach(dir -> {
				Matcher matcher = pattern.matcher(dir.getFileName().toString());
				if (matcher.matches()) {
					int seq = matcher.group(2) == null ? 1 : Integer.parseInt(matcher.group(2));
					entries.add(new Entry(dir, matcher.group(1), seq));
				}
			});
		} catch (IOException e) {
			return List.of();
		}

		if (entries.size() <= maxBackups) {
			return List.of();
		}

		// 新的在前：日期降序，同日序号降序
		entries.sort(Comparator.comparing(Entry::date).thenComparingInt(Entry::seq).reversed());

		List<Path> removed = new ArrayList<>();
		for (int i = maxBackups; i < entries.size(); i++) {
			Path old = entries.get(i).path();
			try {
				deleteRecursively(old);
				removed.add(old);
			} catch (IOException ignored) {
				// 单个备份删除失败不影响其余备份
			}
		}
		return removed;
	}

	private record Entry(Path path, String date, int seq) {}

	private static void deleteRecursively(Path root) throws IOException {
		Files.walkFileTree(root, new SimpleFileVisitor<>() {
			@Override
			public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
				Files.deleteIfExists(file);
				return FileVisitResult.CONTINUE;
			}

			@Override
			public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
				Files.deleteIfExists(dir);
				return FileVisitResult.CONTINUE;
			}
		});
	}
}
