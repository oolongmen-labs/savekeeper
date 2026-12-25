package labs.oolongmen.savekeeper;

import labs.oolongmen.savekeeper.common.backup.ClientPauseHolder;
import labs.oolongmen.savekeeper.common.backup.PlatformServices;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Properties;
import java.util.stream.Stream;

/**
 * 基于 MinecraftServer 的平台能力实现。
 *
 * <p>注意：本类使用官方 Mojang 映射命名；跨版本编译时若方法签名有差异，
 * 以对应版本的映射为准（saveWorld / haltServer / getWorldPath 为主要核对点）。</p>
 */
public class FabricPlatformServices implements PlatformServices {

	private final MinecraftServer server;

	public FabricPlatformServices(MinecraftServer server) {
		this.server = server;
	}

	@Override
	public boolean isDedicated() {
		return server.isDedicatedServer();
	}

	@Override
	public Path getWorkingDir() {
		return Path.of(System.getProperty("user.dir"));
	}

	@Override
	public String getLevelName() {
		Path dir = getWorldSourceDir();
		Path name = dir == null ? null : dir.getFileName();
		return name == null ? "world" : name.toString();
	}

	@Override
	public Path getWorldSourceDir() {
		// 优先用服务端自己的世界路径，集成端多世界时也能准确定位当前世界
		try {
			Path path = server.getWorldPath(LevelResource.ROOT);
			if (path != null && Files.isDirectory(path)) {
				return path.toAbsolutePath().normalize();
			}
		} catch (RuntimeException ignored) {
			// 回退到按 level-name 推断
		}
		String name = fallbackLevelName();
		if (isDedicated()) {
			return getWorkingDir().resolve(name);
		}
		return getWorkingDir().resolve("saves").resolve(name);
	}

	private String fallbackLevelName() {
		if (isDedicated()) {
			Path props = getWorkingDir().resolve("server.properties");
			if (Files.exists(props)) {
				Properties properties = new Properties();
				try (InputStreamReader reader = new InputStreamReader(Files.newInputStream(props),
						StandardCharsets.UTF_8)) {
					properties.load(reader);
					return properties.getProperty("level-name", "world");
				} catch (IOException ignored) {
					// 回退到默认世界名
				}
			}
			return "world";
		}
		// 集成服务端：saves 目录下最近修改的存档文件夹（避免依赖各版本世界数据映射）。
		return newestSaveFolderName();
	}

	private String newestSaveFolderName() {
		Path saves = getWorkingDir().resolve("saves");
		if (!Files.isDirectory(saves)) {
			return "world";
		}
		try (Stream<Path> stream = Files.list(saves)) {
			return stream.filter(Files::isDirectory)
					.max(Comparator.comparingLong(FabricPlatformServices::safeLastModified))
					.map(p -> p.getFileName().toString())
					.orElse("world");
		} catch (IOException e) {
			return "world";
		}
	}

	private static long safeLastModified(Path p) {
		try {
			return Files.getLastModifiedTime(p).toMillis();
		} catch (IOException e) {
			return 0L;
		}
	}

	@Override
	public void saveWorld() {
		server.saveAllChunks(true, true, true);
	}

	@Override
	public void haltServer() {
		// 请求主循环退出；收尾保存与线程清理由服务端在停机流程中自行完成。
		server.halt(false);
	}

	@Override
	public void pauseGame() {
		ClientPauseHolder.pause();
	}

	@Override
	public void resumeGame() {
		ClientPauseHolder.resume();
	}
}
