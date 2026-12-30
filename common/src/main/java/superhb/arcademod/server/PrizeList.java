package superhb.arcademod.server;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.RegistryOps;
import superhb.arcademod.ArcadeMod;
import superhb.arcademod.config.JsonFiles;

/** Loads {@code config/arcademod/prizelist.json}, the items sold by every prize counter on the server. */
final class PrizeList {
	private static final String FILE = "prizelist.json";

	private PrizeList () {}

	static List<Prize> load (HolderLookup.Provider registries) {
		Path path = JsonFiles.path(FILE);
		if (!Files.exists(path)) writeDefaults(path);

		JsonObject json = JsonFiles.read(path);
		if (json == null) return List.of();
		if (!(json.get("prizes") instanceof JsonArray entries)) {
			ArcadeMod.LOGGER.error("{} has no 'prizes' list, the prize counter will be empty", path);
			return List.of();
		}
		return parse(entries, registries);
	}

	/** Entries that cannot be read are skipped, for example because the mod that adds the item is missing. */
	static List<Prize> parse (JsonArray entries, HolderLookup.Provider registries) {
		RegistryOps<JsonElement> ops = registries.createSerializationContext(JsonOps.INSTANCE);
		List<Prize> prizes = new ArrayList<>();
		for (JsonElement entry : entries) {
			// No partial results: an entry with a wrong component would be sold without it for the full price.
			Prize.CODEC.parse(ops, entry)
					.ifSuccess(prizes::add)
					.ifError(error -> ArcadeMod.LOGGER.error("Skipping prize {}: {}", entry, error.message()));
		}
		return List.copyOf(prizes);
	}

	private static void writeDefaults (Path path) {
		try (InputStream defaults = PrizeList.class.getResourceAsStream("/" + FILE)) {
			if (defaults == null) throw new IOException(FILE + " is missing from the mod file");
			Files.createDirectories(path.getParent());
			Files.copy(defaults, path);
		} catch (IOException e) {
			ArcadeMod.LOGGER.error("Could not create {}", path, e);
		}
	}
}
