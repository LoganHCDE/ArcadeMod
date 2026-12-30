package superhb.arcademod.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.Strictness;
import java.io.IOException;
import java.io.Reader;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import org.jetbrains.annotations.Nullable;
import superhb.arcademod.ArcadeMod;
import superhb.arcademod.platform.Platform;

/** Reads and writes the JSON files in {@code config/arcademod}. */
public final class JsonFiles {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping()
			.serializeNulls().setStrictness(Strictness.STRICT).create();

	private JsonFiles () {}

	public static Path path (String name) {
		return Platform.INSTANCE.configDir().resolve(ArcadeMod.MOD_ID).resolve(name);
	}

	/** Returns the parsed file, or null if it does not exist or is not a valid JSON object. */
	@Nullable
	public static JsonObject read (Path path) {
		if (!Files.isRegularFile(path)) return null;
		try (Reader reader = Files.newBufferedReader(path)) {
			JsonElement element = JsonParser.parseReader(reader);
			if (element.isJsonObject()) return element.getAsJsonObject();
			ArcadeMod.LOGGER.error("{} must contain a JSON object, using the defaults", path);
		} catch (IOException | JsonParseException e) {
			ArcadeMod.LOGGER.error("Could not read {}, using the defaults", path, e);
		}
		return null;
	}

	/** Only rewrite valid JSON. The lenient parser used on load can discard comments and accept typos. */
	static JsonObject readForUpdate (Path path) throws IOException {
		try (Reader reader = Files.newBufferedReader(path)) {
			JsonElement value = GSON.fromJson(reader, JsonElement.class);
			if (value != null && value.isJsonObject()) return value.getAsJsonObject();
			throw new JsonParseException("Expected a JSON object.");
		}
	}

	public static void write (Path path, JsonObject json) {
		try {
			Files.createDirectories(path.getParent());
			Files.writeString(path, GSON.toJson(json) + System.lineSeparator());
		} catch (IOException e) {
			ArcadeMod.LOGGER.error("Could not write {}", path, e);
		}
	}

	static boolean getBoolean (@Nullable JsonObject json, String key, boolean fallback) {
		if (json == null || !json.has(key)) return fallback;
		JsonElement value = json.get(key);
		if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isBoolean()) return value.getAsBoolean();
		ArcadeMod.LOGGER.warn("Config option '{}' must be true or false, using {}", key, fallback);
		return fallback;
	}

	static int getInt (@Nullable JsonObject json, String key, int min, int max, int fallback) {
		if (json == null || !json.has(key)) return fallback;
		JsonElement value = json.get(key);
		if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()) {
			try {
				// Clamp before converting to int, which can wrap outside the range.
				return value.getAsBigDecimal().max(BigDecimal.valueOf(min)).min(BigDecimal.valueOf(max)).intValue();
			} catch (NumberFormatException e) {
				// Gson can read a number whose exponent is too large to convert.
			}
		}
		ArcadeMod.LOGGER.warn("Config option '{}' must be a number, using {}", key, fallback);
		return fallback;
	}
}
