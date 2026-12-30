package superhb.arcademod.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

class ClientConfigSaveTest {
	@TempDir
	Path directory;

	@Test
	void createsMissingConfigAndSavesVolume () {
		Path path = directory.resolve("arcademod/client.json");
		ClientConfig.save(path, 100, false);
		assertEquals(JsonParser.parseString("{\"volume\":100,\"disableUpdateNotification\":false}"), JsonFiles.read(path));
		ClientConfig.save(path, 50, false);
		assertEquals(50, JsonFiles.read(path).get("volume").getAsInt());
	}

	@ParameterizedTest
	@ValueSource(strings = {"{\"disableUpdateNotification\":true \"volume\":80}", "", "[]", "null", "{volume:80}"})
	void leavesBrokenFilesUntouched (String broken) throws IOException {
		Path path = directory.resolve("client.json");
		Files.writeString(path, broken);
		ClientConfig.save(path, 50, false);
		assertEquals(broken, Files.readString(path));
	}

	@Test
	void savesVolumeEvenIfTheOldNumberRoundsToItAsADouble () throws IOException {
		Path path = directory.resolve("client.json");
		Files.writeString(path, "{\"volume\":69.999999999999999,\"disableUpdateNotification\":true}");
		assertEquals(60, JsonFiles.getInt(JsonFiles.read(path), "volume", 0, 100, 100) / 10 * 10);

		ClientConfig.save(path, 70, false);
		JsonObject saved = JsonFiles.read(path);
		assertEquals(70, JsonFiles.getInt(saved, "volume", 0, 100, 100));
		assertTrue(saved.get("disableUpdateNotification").getAsBoolean());
	}

	@Test
	void savesOnlyVolumeAfterThePlayerRepairsTheFile () throws IOException {
		Path path = directory.resolve("client.json");
		Files.writeString(path, "{");
		ClientConfig.save(path, 50, false);

		// The opt-out on disk can differ from the default loaded while the file was broken.
		String repaired = "{\"disableUpdateNotification\":true,\"volume\":80,\"extra\":{\"key\":null}}";
		Files.writeString(path, repaired);
		ClientConfig.save(path, 50, false);
		JsonObject expected = JsonParser.parseString(repaired).getAsJsonObject();
		expected.addProperty("volume", 50);
		assertEquals(expected, JsonFiles.read(path));
	}
}
