package labs.oolongmen.savekeeper;

import labs.oolongmen.savekeeper.common.SaveKeeperConstants;
import labs.oolongmen.savekeeper.common.backup.BackupOrchestrator;
import labs.oolongmen.savekeeper.common.backup.BackupResult;
import labs.oolongmen.savekeeper.common.backup.ScriptLauncher;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandSourceStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 双端通用入口（集成服务端与专用服务端均会加载）。
 */
public class SaveKeeperMod implements ModInitializer {

	public static final Logger LOGGER = LoggerFactory.getLogger(SaveKeeperConstants.MOD_ID);

	@Override
	public void onInitialize() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
				registerCommands(dispatcher));
	}

	private void registerCommands(com.mojang.brigadier.CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("savekeeper")
				.requires(source -> source.hasPermission(2))
				.then(Commands.literal("backup").executes(ctx -> {
					MinecraftServer server = ctx.getSource().getServer();
					FabricPlatformServices services = new FabricPlatformServices(server);
					BackupResult result = BackupOrchestrator.startBackup(services, new ScriptLauncher());
					ctx.getSource().sendFeedback(() -> Component.literal(result.message()), false);
					return result.success() ? 1 : 0;
				})));
	}
}
