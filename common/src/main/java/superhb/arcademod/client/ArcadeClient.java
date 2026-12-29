package superhb.arcademod.client;

import net.minecraft.client.Minecraft;
import superhb.arcademod.config.ClientConfig;

/** Shared client entry point. */
public final class ArcadeClient {
	private ArcadeClient () {}

	public static void init () {
		ClientConfig.load();
		if (!ClientConfig.disableUpdateNotification()) UpdateChecker.start();
	}

	/** Called by the loaders at the end of every client tick. */
	public static void tick () {
		UpdateChecker.announce(Minecraft.getInstance());
	}
}
