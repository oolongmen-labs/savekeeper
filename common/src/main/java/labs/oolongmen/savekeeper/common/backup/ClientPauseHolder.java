package labs.oolongmen.savekeeper.common.backup;

/**
 * 持有客户端暂停钩子的静态占位；未注册（专用服务端）时调用为空操作。
 */
public final class ClientPauseHolder {

	private static volatile ClientPauseHook hook;

	private ClientPauseHolder() {}

	public static void register(ClientPauseHook clientHook) {
		hook = clientHook;
	}

	public static void pause() {
		ClientPauseHook h = hook;
		if (h != null) {
			h.pause();
		}
	}

	public static void resume() {
		ClientPauseHook h = hook;
		if (h != null) {
			h.resume();
		}
	}
}
