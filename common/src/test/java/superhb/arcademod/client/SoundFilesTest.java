package superhb.arcademod.client;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.stream.Stream;
import net.minecraft.client.sounds.JOrbisAudioStream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class SoundFilesTest {
	private static final String ASSETS = "/assets/arcademod/";

	static Stream<String> sounds () throws IOException {
		try (InputStream file = SoundFilesTest.class.getResourceAsStream(ASSETS + "sounds.json")) {
			JsonObject events = JsonParser.parseReader(new InputStreamReader(file, StandardCharsets.UTF_8)).getAsJsonObject();
			return events.asMap().values().stream()
					.flatMap(event -> event.getAsJsonObject().getAsJsonArray("sounds").asList().stream())
					.map(JsonElement::getAsJsonObject)
					.map(sound -> sound.get("name").getAsString().substring("arcademod:".length()))
					.toList().stream();
		}
	}

	/** Reads the whole file with the decoder of the game. A file that other players accept can still be silent there. */
	@ParameterizedTest
	@MethodSource("sounds")
	void theGameCanPlayTheSound (String name) throws IOException {
		InputStream file = SoundFilesTest.class.getResourceAsStream(ASSETS + "sounds/" + name + ".ogg");
		try (JOrbisAudioStream sound = new JOrbisAudioStream(file)) {
			assertTrue(sound.readAll().remaining() > 0);
		}
	}
}
