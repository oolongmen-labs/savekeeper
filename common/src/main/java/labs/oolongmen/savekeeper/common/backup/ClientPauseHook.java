package labs.oolongmen.savekeeper.common.backup;

/**
 * 客户端暂停/恢复钩子，由客户端入口注册，主入口通过 Holder 间接调用，
 * 避免主源码集直接引用客户端专属类。
 */
public interface ClientPauseHook {

	/** 模拟按下 Esc 打开暂停菜单，冻结集成服务端 tick。 */
	void pause();

	/** 关闭暂停菜单，回到游戏。 */
	void resume();
}
