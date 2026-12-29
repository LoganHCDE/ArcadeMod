package superhb.arcademod.client.model;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class MeshTest {
	private static final Path ASSETS = Path.of("src/main/resources/assets/arcademod");

	private static JsonObject read (Path path) throws IOException {
		try (Reader reader = Files.newBufferedReader(path)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	private static List<Path> files (String directory) throws IOException {
		try (Stream<Path> files = Files.walk(ASSETS.resolve(directory))) {
			return files.filter(Files::isRegularFile).toList();
		}
	}

	@Test
	void everyMeshIsValidAndInsideTheTexture () throws IOException {
		for (Path path : files("meshes")) {
			JsonObject json = read(path);
			assertDoesNotThrow(() -> Mesh.parse(json), path.toString());
			for (JsonElement quad : json.getAsJsonArray("quads")) {
				JsonArray values = quad.getAsJsonArray();
				for (int vertex = 0; vertex < 4; vertex++) {
					assertInside(values.get(vertex * 5 + 3).getAsFloat(), path);
					assertInside(values.get(vertex * 5 + 4).getAsFloat(), path);
				}
			}
		}
	}

	private static void assertInside (float coordinate, Path path) {
		assertTrue(coordinate >= 0 && coordinate <= 1, () -> path + " leaves its texture at " + coordinate);
	}

	@Test
	void everyModelPointsToAnExistingMeshAndTexture () throws IOException {
		for (Path path : files("models")) {
			JsonObject json = read(path);
			if (json.has("mesh")) assertTrue(Files.exists(ASSETS.resolve("meshes/" + withoutNamespace(json.get("mesh")) + ".json")), path.toString());
			for (JsonElement texture : json.getAsJsonObject("textures").asMap().values()) {
				assertTrue(Files.exists(ASSETS.resolve("textures/" + withoutNamespace(texture) + ".png")), () -> path + " needs " + texture);
			}
		}
	}

	private static String withoutNamespace (JsonElement id) {
		return id.getAsString().substring("arcademod:".length());
	}

	@Test
	void rejectsQuadsOfTheWrongSize () {
		JsonObject json = JsonParser.parseString("{\"quads\": [[0, 0, 0]]}").getAsJsonObject();
		assertThrows(JsonParseException.class, () -> Mesh.parse(json));
	}
}
