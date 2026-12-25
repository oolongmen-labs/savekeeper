package labs.oolongmen.savekeeper.common.backup;

import labs.oolongmen.savekeeper.common.SaveKeeperConstants;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

/**
 * 备份流程编排。
 *
 * <p>专用服务端：保存世界 → 写任务文件 → 拉起外部脚本 → 请求停机；
 * 脚本在服务端退出后复制存档并自动重启。</p>
 *
 * <p>集成服务端（单人）：暂停游戏 → 保存世界 → 模组内复制存档 → 恢复游戏。</p>
 *
 * <p>备份数量上限按世界存放在存档内配置里（{@link WorldSettings}），
 * 超过上限时删除最老的备份。</p>
 */
public final class BackupOrchestrator {

	private static volatile boolean busy = false;

	private BackupOrchestrator() {}

	public static synchronized BackupResult startBackup(PlatformServices services, ScriptLauncher launcher) {
		if (busy) {
			return new BackupResult(false, "备份正在进行中，请稍后再试。");
		}
		busy = true;
		try {
			if (services.isDedicated()) {
				return runDedicated(services, launcher);
			}
			return runIntegrated(services);
		} catch (IOException e) {
			busy = false;
			return new BackupResult(false, "备份失败: " + e.getMessage());
		}
	}

	private static BackupResult runDedicated(PlatformServices services, ScriptLauncher launcher) throws IOException {
		services.saveWorld();

		Path backupRoot = backupRoot(services);
		Files.createDirectories(backupRoot);
		Path backupDir = BackupNaming.resolveBackupDir(backupRoot, services.getLevelName(), LocalDate.now());

		LaunchInfo launch = LaunchInfo.capture();
		BackupTask task = new BackupTask(
				services.getLevelName(),
				services.getWorldSourceDir().toString(),
				backupDir.toString(),
				launch.workingDir,
				launch.command,
				ProcessHandle.current().pid());
		Path taskFile = backupRoot.resolve(".backup-task.sh");
		Path batchFile = backupRoot.resolve(".backup-task.bat");
		task.writeShell(taskFile);
		task.writeBatch(batchFile);

		launcher.launch(taskFile, batchFile);
		// 脚本已在后台等待；这里请求服务端停止，主循环退出后由服务端自身收尾并退出进程。
		services.haltServer();

		return new BackupResult(true, "备份已提交：服务端将停机备份到 " + backupDir
				+ "，完成后自动重启（重启后按存档内配置上限清理旧备份）。");
	}

	private static BackupResult runIntegrated(PlatformServices services) throws IOException {
		services.pauseGame();
		try {
			services.saveWorld();

			Path backupRoot = backupRoot(services);
			Files.createDirectories(backupRoot);
			Path backupDir = BackupNaming.resolveBackupDir(backupRoot, services.getLevelName(), LocalDate.now());

			WorldCopier.copyDirectory(services.getWorldSourceDir(), backupDir);

			List<Path> removed = pruneExisting(services);
			String suffix = removed.isEmpty() ? "" : "；已按上限清理 " + removed.size() + " 个最旧备份";
			return new BackupResult(true, "备份完成: " + backupDir + suffix);
		} finally {
			services.resumeGame();
			busy = false;
		}
	}

	/**
	 * 按当前世界的配置上限清理旧备份（不产生新备份）。
	 *
	 * <p>专用服务端在服务端启动时调用：停机备份的复制发生在进程退出之后，
	 * 随后的自动重启正好是清理时机。</p>
	 *
	 * @param services 平台能力
	 * @return 被删除的备份目录
	 */
	public static List<Path> pruneExisting(PlatformServices services) {
		Path worldDir = services.getWorldSourceDir();
		if (worldDir == null || !Files.isDirectory(worldDir)) {
			return List.of();
		}
		WorldSettings settings = WorldSettings.load(worldDir);
		if (settings.maxBackups() <= 0) {
			return List.of();
		}
		return BackupRetention.prune(backupRoot(services), services.getLevelName(), settings.maxBackups());
	}

	public static Path backupRoot(PlatformServices services) {
		return services.getWorkingDir().resolve(SaveKeeperConstants.BACKUP_DIR_NAME);
	}
}
