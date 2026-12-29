package superhb.arcademod;

import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import superhb.arcademod.config.ArcadeConfig;

/** Shared entry point. Each loader calls {@link #init()} once during mod construction. */
public final class ArcadeMod {
	public static final String MOD_ID = "arcademod";
	public static final String NAME = "Arcade Mod";
	public static final Logger LOGGER = LoggerFactory.getLogger(NAME);

	private ArcadeMod () {}

	public static void init () {
		ArcadeConfig.load();
	}

	public static ResourceLocation id (String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}
}
