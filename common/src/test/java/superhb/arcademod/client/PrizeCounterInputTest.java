package superhb.arcademod.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.navigation.CommonInputs;
import net.minecraft.network.chat.Component;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;
import superhb.arcademod.client.gui.PrizeCounterScreen;

class PrizeCounterInputTest {
	/** Count activations without a sound manager or a server connection. */
	private static class BuyButton extends Button {
		private int presses;

		BuyButton () {
			super(0, 0, 30, 20, Component.empty(), button -> {}, DEFAULT_NARRATION);
		}

		@Override
		public boolean keyPressed (int keyCode, int scanCode, int modifiers) {
			if (!CommonInputs.selected(keyCode)) return false;
			presses++;
			return true;
		}
	}

	@Test
	void holdingSelectDoesNotRepeatAPurchase () {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		for (int key : new int[] {GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER, GLFW.GLFW_KEY_SPACE}) {
			PrizeCounterScreen screen = new PrizeCounterScreen(Component.empty(), List.of());
			BuyButton buy = new BuyButton();
			screen.setFocused(buy);
			screen.keyPressed(key, 0, 0);
			screen.keyPressed(key, 0, 0);
			assertEquals(1, buy.presses);
			screen.keyReleased(key, 0, 0);
			screen.keyPressed(key, 0, 0);
			assertEquals(2, buy.presses);
			screen.removed();
			screen.keyPressed(key, 0, 0);
			assertEquals(3, buy.presses);
		}
	}
}
