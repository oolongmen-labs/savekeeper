package labs.oolongmen.savekeeper;

import labs.oolongmen.savekeeper.common.SaveKeeperConstants;
import labs.oolongmen.savekeeper.common.backup.WorldBackupManager;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 双端通用入口（集成服务端与专用服务端均会加载）。
 */
public class SaveKeeperMod implements ModInitializer {

	public static final Logger LOGGER = LoggerFactory.getLogger(SaveKeeperConstants.MOD_ID);

	@Override
	public void onInitialize() {
		LOGGER.info("[{}] 双端通用入口初始化完成", SaveKeeperConstants.MOD_NAME);

		// 占位：存档备份管理器，具体备份逻辑待实现
		WorldBackupManager.getInstance();
	}
}
