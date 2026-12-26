package labs.oolongmen.savekeeper;

import labs.oolongmen.savekeeper.common.SaveKeeperConstants;
import labs.oolongmen.savekeeper.common.backup.BackupOrchestrator;
import labs.oolongmen.savekeeper.common.backup.BackupResult;
import labs.oolongmen.savekeeper.common.backup.ScriptLauncher;
import labs.oolongmen.savekeeper.common.backup.WorldSettings;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.fabricmc.fabric.api.permission.v1.PermissionContext;
import net.fabricmc.fabric.api.permission.v1.PermissionPredicates;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.server.permissions.Permissions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Predicate;

/**
 * 双端通用入口（集成服务端与专用服务端均会加载）。
 *
 * <p>权限：集成服务端（单人）所有玩家可用（权限等级 0）；专用服务端需要 OP（等级 2）。</p>
 */
public class SaveKeeperMod implements ModInitializer {

	public static final Logger LOGGER = LoggerFactory.getLogger(SaveKeeperConstants.MOD_ID);

	@Override
	public void onInitialize() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
				registerCommands(dispatcher));

		// 专用端停机备份的复制发生在进程退出后，随后的自动重启按存档内配置清理旧备份
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			try {
				List<Path> removed = BackupOrchestrator.pruneExisting(new FabricPlatformServices(server));
				if (!removed.isEmpty()) {
					LOGGER.info("SaveKeeper: 已按存档内配置上限清理 {} 个最旧备份", removed.size());
				}
			} catch (RuntimeException e) {
				LOGGER.warn("SaveKeeper: 启动时清理旧备份失败", e);
			}
		});
	}

	private void registerCommands(com.mojang.brigadier.CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal(SaveKeeperConstants.MOD_ID)
				.requires(dynamicPermission())
				.then(Commands.literal("backup").executes(ctx -> {
					MinecraftServer server = ctx.getSource().getServer();
					FabricPlatformServices services = new FabricPlatformServices(server);
					BackupResult result = BackupOrchestrator.startBackup(services, new ScriptLauncher());
					ctx.getSource().sendSuccess(() -> Component.literal(result.message()), false);
					return result.success() ? 1 : 0;
				}))
				.then(Commands.literal("config")
						.executes(ctx -> {
							Path worldDir = new FabricPlatformServices(ctx.getSource().getServer()).getWorldSourceDir();
							int max = WorldSettings.load(worldDir).maxBackups();
							send(ctx.getSource(), "最多保留备份数：" + describe(max)
									+ "；配置文件：" + WorldSettings.configFile(worldDir));
							return 1;
						})
						.then(Commands.literal("max-backups")
								.executes(ctx -> {
									Path worldDir = new FabricPlatformServices(ctx.getSource().getServer()).getWorldSourceDir();
									int max = WorldSettings.load(worldDir).maxBackups();
									send(ctx.getSource(), "最多保留备份数：" + describe(max) + "（0 表示不限制）");
									return 1;
								})
								.then(Commands.argument("count", IntegerArgument.integer(0))
										.executes(ctx -> {
											int count = IntegerArgument.getInteger(ctx, "count");
											Path worldDir = new FabricPlatformServices(ctx.getSource().getServer())
													.getWorldSourceDir();
											try {
												WorldSettings.save(worldDir, count);
											} catch (IOException e) {
												send(ctx.getSource(), "保存配置失败: " + e.getMessage());
												return 0;
											}
											int now = WorldSettings.load(worldDir).maxBackups();
											send(ctx.getSource(), "已设置本世界最多保留备份数：" + describe(now)
													+ "（超出后备份完成时删除最旧的备份）");
											return 1;
										})))));
	}

	private static String describe(int max) {
		return max <= 0 ? "不限制" : Integer.toString(max);
	}

	private static void send(CommandSourceStack source, String message) {
		source.sendSuccess(() -> Component.literal(message), false);
	}

	/**
	 * 集成服务端权限等级 0（所有玩家可用）；专用服务端需要 OP（等级 2）。
	 */
	/**
	 * 26.x 起命令权限检查改为 PermissionSet / PermissionCheck：Brigadier 的 requires 谓词
	 * 必须是 vanilla 的 PermissionProviderCheck 或 Fabric 的 PermissionPredicates 包装，
	 * 直接传普通 lambda 会在注册时抛 UnsupportedOperationException，故在此包装动态判断。
	 */
	private static Predicate<CommandSourceStack> dynamicPermission() {
		return PermissionPredicates.custom(context -> {
			MinecraftServer server = context.get(PermissionContext.SERVER);
			if (server == null || !server.isDedicatedServer()) {
				return true;
			}
			return context.permissionLevel().isEqualOrHigherThan(PermissionLevel.GAMEMASTERS);
		}, true);
	}

	private static boolean canUse(CommandSourceStack source) {
		MinecraftServer server = source.getServer();
		if (server == null || !server.isDedicatedServer()) {
			return true;
		}
		// 26.x 权限改为 PermissionSet：等级 2 对应 COMMANDS_GAMEMASTER
		return source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
	}
}
