package superhb.arcademod.client;

import java.util.function.Consumer;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/** The controls of the arcade machines. Players can rebind them in the options menu. */
public enum ArcadeKey {
	UP("up", GLFW.GLFW_KEY_UP),
	DOWN("down", GLFW.GLFW_KEY_DOWN),
	LEFT("left", GLFW.GLFW_KEY_LEFT),
	RIGHT("right", GLFW.GLFW_KEY_RIGHT),
	SELECT("select", GLFW.GLFW_KEY_ENTER);

	private final String id;
	private final KeyMapping mapping;

	ArcadeKey (String id, int defaultKey) {
		this.id = id;
		mapping = new KeyMapping("key.arcademod." + id, defaultKey, "key.categories.arcademod");
	}

	public static void register (Consumer<KeyMapping> registry) {
		for (ArcadeKey key : values()) registry.accept(key.mapping);
	}

	/** Whether a key mapping is one of the arcade controls. */
	public static boolean isControl (KeyMapping mapping) {
		for (ArcadeKey key : values()) {
			if (key.mapping == mapping) return true;
		}
		return false;
	}

	/** Returns the control that is bound to a pressed key, or null. */
	@Nullable
	public static ArcadeKey find (int keyCode, int scanCode) {
		for (ArcadeKey key : values()) {
			if (key.mapping.matches(keyCode, scanCode)) return key;
		}
		return null;
	}

	@Nullable
	public static ArcadeKey findMouse (int button) {
		for (ArcadeKey key : values()) {
			if (key.mapping.matchesMouse(button)) return key;
		}
		return null;
	}

	/** Name used in translation keys. */
	public String id () {
		return id;
	}

	/** Name of the key it is bound to, in brackets. */
	public Component label () {
		return Component.literal("[").append(mapping.getTranslatedKeyMessage()).append("]");
	}
}
