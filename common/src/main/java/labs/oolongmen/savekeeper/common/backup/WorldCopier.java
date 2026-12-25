package labs.oolongmen.savekeeper.common.backup;

import labs.oolongmen.savekeeper.common.SaveKeeperConstants;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;

/**
 * 存档文件夹整目录复制（不打 zip）。
 */
public final class WorldCopier {

	private WorldCopier() {}

	/**
	 * 递归复制源目录到目标目录。
	 *
	 * @param source 源存档文件夹
	 * @param target 目标备份文件夹（不存在时创建）
	 * @throws IOException 复制过程中出现 IO 错误
	 */
	public static void copyDirectory(Path source, Path target) throws IOException {
		Files.walkFileTree(source, new SimpleFileVisitor<>() {
			@Override
			public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
				Files.createDirectories(target.resolve(source.relativize(dir)));
				return FileVisitResult.CONTINUE;
			}

			@Override
			public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
				// 跳过存档锁文件，避免恢复备份时残留锁导致世界被判定为占用
				if (SaveKeeperConstants.SESSION_LOCK_FILE_NAME.equals(file.getFileName().toString())) {
					return FileVisitResult.CONTINUE;
				}
				Files.copy(file, target.resolve(source.relativize(file)),
						StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES);
				return FileVisitResult.CONTINUE;
			}
		});
	}
}
