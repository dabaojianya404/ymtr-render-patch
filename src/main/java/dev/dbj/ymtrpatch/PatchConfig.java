package dev.dbj.ymtrpatch;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;

import java.nio.file.Files;
import java.nio.file.Path;

/** 运行期配置。 */
public final class PatchConfig {

	/** 总开关。 */
	public static volatile boolean enabled = true;

	/** 每批四边形数。 */
	public static volatile int flushEveryQuads = 4096;

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final String FILE_NAME = "ymtrpatch.json";

	private PatchConfig() {
	}

	public static void load(Logger logger) {
		final Path path = FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
		try {
			if (Files.exists(path)) {
				final JsonObject json = GSON.fromJson(Files.readString(path), JsonObject.class);
				if (json != null) {
					if (json.has("enabled")) {
						enabled = json.get("enabled").getAsBoolean();
					}
					if (json.has("flushEveryQuads")) {
						flushEveryQuads = Math.max(256, json.get("flushEveryQuads").getAsInt());
					}
				}
			} else {
				final JsonObject json = new JsonObject();
				json.addProperty("enabled", enabled);
				json.addProperty("flushEveryQuads", flushEveryQuads);
				Files.createDirectories(path.getParent());
				Files.writeString(path, GSON.toJson(json));
			}
			logger.info("[YMTR Patch] enabled={}, flushEveryQuads={}", enabled, flushEveryQuads);
		} catch (Exception e) {
			logger.warn("[YMTR Patch] 配置读取失败，使用默认值", e);
		}
	}
}
