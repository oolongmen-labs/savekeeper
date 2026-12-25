package labs.oolongmen.savekeeper.common.backup;

import labs.oolongmen.savekeeper.common.SaveKeeperConstants;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * 每世界配置，存放在存档文件夹根目录的 {@code savekeeper.properties}。
 *
 * <p>该文件是 Minecraft 的未知文件，原版读取存档时会直接忽略，
 * 因此卸载模组后存档仍可正常加载（本类不会改动 {@code level.dat} 等原版文件）。</p>
 */
public final class WorldSettings {

	/** 0 表示不限制备份数量。 */
	private final int maxBackups;

	private WorldSettings(int maxBackups) {
		this.maxBackups = maxBackups;
	}

	public int maxBackups() {
		return maxBackups;
	}

	/** @param worldDir 存档文件夹（集成端为 {@code saves/<世界>}，专用端为 {@code <level-name>}）。 */
	public static Path configFile(Path worldDir) {
		return worldDir.resolve(SaveKeeperConstants.WORLD_CONFIG_FILE_NAME);
	}

	/**
	 * 读取存档内配置；文件不存在或读取失败时视为不限制。
	 *
	 * @param worldDir 存档文件夹
	 */
	public static WorldSettings load(Path worldDir) {
		Path file = configFile(worldDir);
		if (!Files.isRegularFile(file)) {
			return new WorldSettings(0);
		}
		Properties properties = new Properties();
		try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
			properties.load(reader);
		} catch (IOException e) {
			return new WorldSettings(0);
		}
		return new WorldSettings(parse(properties.getProperty(SaveKeeperConstants.KEY_MAX_BACKUPS)));
	}

	private static int parse(String raw) {
		if (raw == null) {
			return 0;
		}
		try {
			return Math.max(0, Integer.parseInt(raw.trim()));
		} catch (NumberFormatException e) {
			return 0;
		}
	}

	/**
	 * 写入存档内配置。
	 *
	 * @param worldDir   存档文件夹（不存在时会尝试创建）
	 * @param maxBackups 最多保留的备份个数，0 表示不限制
	 * @throws IOException 写入失败
	 */
	public static void save(Path worldDir, int maxBackups) throws IOException {
		Files.createDirectories(worldDir);
		StringBuilder sb = new StringBuilder();
		sb.append("# SaveKeeper 每世界配置。此文件是原版未知文件，卸载模组后会被忽略，不影响存档加载。\n");
		sb.append("# 最多保留的备份个数；0 表示不限制。也可以直接在游戏内用命令修改。\n");
		sb.append(SaveKeeperConstants.KEY_MAX_BACKUPS).append('=').append(Math.max(0, maxBackups)).append('\n');
		Files.writeString(configFile(worldDir), sb.toString(), StandardCharsets.UTF_8);
	}
}
