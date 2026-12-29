package superhb.arcademod;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import superhb.arcademod.game.ArcadeGame;

class LanguageTest {
	private static final Path LANGUAGES = Path.of("src/main/resources/assets/arcademod/lang");
	private static final Pattern KEY = Pattern.compile("\"((?:button|control|option|text|itemGroup|key)\\.[a-z_.]*arcademod[a-z_.]*)\"");

	private static JsonObject read (String language) throws IOException {
		try (Reader reader = Files.newBufferedReader(LANGUAGES.resolve(language + ".json"))) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	@Test
	void everyLanguageHasTheSameKeys () throws IOException {
		JsonObject english = read("en_us");
		for (String language : List.of("zh_cn", "zh_tw")) assertEquals(english.keySet(), read(language).keySet(), language);
	}

	@Test
	void everyKeyInTheCodeHasAText () throws IOException {
		JsonObject english = read("en_us");
		try (Stream<Path> sources = Files.walk(Path.of("src/main/java"))) {
			for (Path source : sources.filter(path -> path.toString().endsWith(".java")).toList()) {
				Matcher matcher = KEY.matcher(Files.readString(source));
				while (matcher.find()) {
					String key = matcher.group(1);
					// Keys that end with a dot are completed at runtime.
					boolean found = key.endsWith(".") ? english.keySet().stream().anyMatch(other -> other.startsWith(key)) : english.has(key);
					assertTrue(found, () -> key + " in " + source);
				}
			}
		}
		for (ArcadeGame game : ArcadeGame.values()) {
			assertFalse(english.get(game.translationKey()).getAsString().isEmpty());
			assertTrue(english.has("block.arcademod." + game.machineId()));
		}
	}
}
