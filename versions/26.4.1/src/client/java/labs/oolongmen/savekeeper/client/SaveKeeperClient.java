package labs.oolongmen.savekeeper.client;

import labs.oolongmen.savekeeper.common.SaveKeeperConstants;
import labs.oolongmen.savekeeper.common.backup.ClientPauseHook;
import labs.oolongmen.savekeeper.common.backup.ClientPauseHolder;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 客户端入口，仅在物理客户端加载。
 */
public class SaveKeeperClient implements ClientModInitializer {

	private static final Logger LOGGER = LoggerFactory.getLogger(SaveKeeperConstants.MOD_ID + "-client");

	@Override
	public void onInitializeClient() {
		ClientPauseHolder.register(new ClientPauseHook() {
			@Override
			public void pause() {
				Minecraft mc = Minecraft.getInstance();
				if (mc != null) {
					// 模拟按下 Esc：打开暂停菜单，冻结集成服务端 tick。
					// 注意：PauseScreen 构造参数与 mc.screen 字段访问随版本可能不同，编译时按对应版本映射核对。
					mc.setScreenAndShow(new PauseScreen(true));
				}
			}

			@Override
			public void resume() {
				Minecraft mc = Minecraft.getInstance();
				if (mc != null) {
					mc.setScreenAndShow(null);
				}
			}
		});
		LOGGER.info("[{}] 客户端入口初始化完成", SaveKeeperConstants.MOD_NAME);
	}
}
