package labs.oolongmen.savekeeper.common.backup;

import labs.oolongmen.savekeeper.common.SaveKeeperConstants;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

/**
 * 备份流程编排。
 *
 * <p>专用服务端：保存世界 → 写任务文件 → 拉起外部脚本 → 停机；
 * 脚本在服务端退出后复制存档并自动重启。</p>
 *
 * <p>集成服务端（单人）：暂停游戏 → 保存世界 → 模组内复制存档 → 恢复游戏。</p>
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

		Path backupRoot = services.getWorkingDir().resolve(SaveKeeperConstants.BACKUP_DIR_NAME);
		Files.createDirectories(backupRoot);
		Path backupDir = BackupNaming.resolveBackupDir(backupRoot, services.getLevelName(), LocalDate.now());

		LaunchInfo launch = LaunchInfo.capture();
		BackupTask task = new BackupTask(
				services.getLevelName(),
				services.getWorldSourceDir().toString(),
				backupDir.toString(),
				launch.workingDir,
				launch.command);
		Path taskFile = backupRoot.resolve(".backup-task.properties");
		task.write(taskFile);

		launcher.launch(taskFile);
		// 脚本已在后台等待；这里请求服务端停止，主循环退出后由服务端自身收尾并退出进程。
		services.haltServer();

		return new BackupResult(true, "备份已提交：服务端将停机备份到 " + backupDir + "，完成后自动重启。");
	}

	private static BackupResult runIntegrated(PlatformServices services) throws IOException {
		services.pauseGame();
		try {
			services.saveWorld();

			Path backupRoot = services.getWorkingDir().resolve(SaveKeeperConstants.BACKUP_DIR_NAME);
			Files.createDirectories(backupRoot);
			Path backupDir = BackupNaming.resolveBackupDir(backupRoot, services.getLevelName(), LocalDate.now());

			WorldCopier.copyDirectory(services.getWorldSourceDir(), backupDir);
			return new BackupResult(true, "备份完成: " + backupDir);
		} finally {
			services.resumeGame();
			busy = false;
		}
	}
}
