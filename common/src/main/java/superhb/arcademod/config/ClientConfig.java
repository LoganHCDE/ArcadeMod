package superhb.arcademod.config;

import com.google.gson.JsonObject;
import java.nio.file.Files;

/** Per-player options, stored in {@code config/arcademod/client.json}. */
public final class ClientConfig {
	private static final String FILE = "client.json";

	private static int volume = 100;
	private static boolean disableUpdateNotification;

	private ClientConfig () {}

	public static void load () {
		JsonObject json = JsonFiles.read(JsonFiles.path(FILE));
		volume = JsonFiles.getInt(json, "volume", 0, 100, 100) / 10 * 10;
		disableUpdateNotification = JsonFiles.getBoolean(json, "disableUpdateNotification", false);
		if (!Files.exists(JsonFiles.path(FILE))) save();
	}

	private static void save () {
		JsonObject json = new JsonObject();
		json.addProperty("volume", volume);
		json.addProperty("disableUpdateNotification", disableUpdateNotification);
		JsonFiles.write(JsonFiles.path(FILE), json);
	}

	/** Volume of all arcade machines in percent, a multiple of 10. */
	public static int volume () {
		return volume;
	}

	public static void setVolume (int percent) {
		int clamped = Math.clamp(percent, 0, 100);
		if (clamped == volume) return;
		volume = clamped;
		save();
	}

	public static boolean disableUpdateNotification () {
		return disableUpdateNotification;
	}
}
