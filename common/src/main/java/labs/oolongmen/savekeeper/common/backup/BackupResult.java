package labs.oolongmen.savekeeper.common.backup;

/**
 * 备份命令执行结果。
 *
 * @param success 是否成功提交/完成
 * @param message 反馈给命令执行者的消息
 */
public record BackupResult(boolean success, String message) {}
