package superhb.arcademod.config;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import superhb.arcademod.ArcadeMod;

/** Per-player options, stored in {@code config/arcademod/client.json}. */
public final class ClientConfig {
	private static final String FILE = "client.json";

	private static int volume = 100;
	private static boolean disableUpdateNotification;

	private ClientConfig () {}

	public static void load () {
		Path path = JsonFiles.path(FILE);
		JsonObject json = JsonFiles.read(path);
		volume = JsonFiles.getInt(json, "volume", 0, 100, 100) / 10 * 10;
		disableUpdateNotification = JsonFiles.getBoolean(json, "disableUpdateNotification", false);
		if (Files.notExists(path)) save(path, volume, disableUpdateNotification);
	}

	static void save (Path path, int volume, boolean disableUpdateNotification) {
		JsonObject json;
		if (Files.notExists(path)) {
			json = new JsonObject();
			json.addProperty("disableUpdateNotification", disableUpdateNotification);
		} else {
			// Keep any edits the player made since the game started.
			try {
				json = JsonFiles.readForUpdate(path);
			} catch (IOException | JsonParseException e) {
				ArcadeMod.LOGGER.warn("Leaving {} unchanged. Volume changed only in memory. {}", path, e.getMessage());
				return;
			}
			// Gson can round a fractional value to the requested volume when comparing numbers.
			if (json.get("volume") instanceof JsonPrimitive saved && saved.isNumber()
					&& saved.getAsString().equals(Integer.toString(volume))) return;
		}
		json.addProperty("volume", volume);
		JsonFiles.write(path, json);
	}

	/** Volume of all arcade machines in percent, a multiple of 10. */
	public static int volume () {
		return volume;
	}

	public static void setVolume (int percent) {
		// Saving the same volume again can succeed after the player repairs the file.
		volume = Math.clamp(percent, 0, 100);
		save(JsonFiles.path(FILE), volume, disableUpdateNotification);
	}

	public static boolean disableUpdateNotification () {
		return disableUpdateNotification;
	}
}
