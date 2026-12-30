package superhb.arcademod.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Server owners edit these files by hand, so mistakes must not stop the game. */
class JsonFilesTest {
	@TempDir
	Path directory;

	@ParameterizedTest
	@ValueSource(strings = { "", "{\"disableCoins\": tru", "[true]", "true" })
	void brokenFilesAreNotRead (String content) throws IOException {
		Path file = Files.writeString(directory.resolve("config.json"), content);
		assertNull(JsonFiles.read(file));
		assertEquals(content, Files.readString(file));
	}

	@Test
	void writtenFilesCanBeReadAgain () {
		Path file = directory.resolve("new").resolve("config.json");
		JsonObject json = new JsonObject();
		json.addProperty("requireRedstone", true);
		JsonFiles.write(file, json);
		assertEquals(json, JsonFiles.read(file));
	}

	@Test
	void wrongValuesFallBackToTheDefaults () {
		JsonObject json = JsonParser.parseString("{\"yes\": \"true\", \"on\": true, \"loud\": 500, \"quiet\": -3, \"half\": 50, \"word\": \"50\"}").getAsJsonObject();
		assertFalse(JsonFiles.getBoolean(json, "yes", false));
		assertTrue(JsonFiles.getBoolean(json, "on", false));
		assertTrue(JsonFiles.getBoolean(json, "missing", true));
		assertTrue(JsonFiles.getBoolean(null, "on", true));
		assertEquals(100, JsonFiles.getInt(json, "loud", 0, 100, 70));
		assertEquals(0, JsonFiles.getInt(json, "quiet", 0, 100, 70));
		assertEquals(50, JsonFiles.getInt(json, "half", 0, 100, 70));
		assertEquals(70, JsonFiles.getInt(json, "word", 0, 100, 70));
		assertEquals(70, JsonFiles.getInt(null, "half", 0, 100, 70));
	}
}
