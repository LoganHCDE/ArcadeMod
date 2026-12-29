package superhb.arcademod.config;

import com.google.gson.JsonObject;
import java.nio.file.Files;
import java.nio.file.Path;

/** Gameplay options, stored in {@code config/arcademod/config.json}. The server's values apply to everyone on it. */
public final class ArcadeConfig {
	private static boolean disableCoins;
	private static boolean requireRedstone;

	private ArcadeConfig () {}

	public static void load () {
		Path path = JsonFiles.path("config.json");
		JsonObject json = JsonFiles.read(path);
		disableCoins = JsonFiles.getBoolean(json, "disableCoins", false);
		requireRedstone = JsonFiles.getBoolean(json, "requireRedstone", false);

		// Only create a missing file. A broken one is left alone so the owner can fix it.
		if (!Files.exists(path)) {
			JsonObject defaults = new JsonObject();
			defaults.addProperty("disableCoins", disableCoins);
			defaults.addProperty("requireRedstone", requireRedstone);
			JsonFiles.write(path, defaults);
		}
	}

	/** Play without paying coins. */
	public static boolean disableCoins () {
		return disableCoins;
	}

	/** Machines only work while they receive a redstone signal. */
	public static boolean requireRedstone () {
		return requireRedstone;
	}
}
