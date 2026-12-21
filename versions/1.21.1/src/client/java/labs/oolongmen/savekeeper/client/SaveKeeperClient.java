package labs.oolongmen.savekeeper.client;

import labs.oolongmen.savekeeper.common.SaveKeeperConstants;
import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 客户端入口，仅在物理客户端加载。
 */
public class SaveKeeperClient implements ClientModInitializer {

	private static final Logger LOGGER = LoggerFactory.getLogger(SaveKeeperConstants.MOD_ID + "-client");

	@Override
	public void onInitializeClient() {
		LOGGER.info("[{}] 客户端入口初始化完成", SaveKeeperConstants.MOD_NAME);
	}
}
