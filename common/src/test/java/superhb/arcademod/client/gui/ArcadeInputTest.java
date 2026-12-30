package superhb.arcademod.client.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.Test;
import superhb.arcademod.client.ArcadeKey;
import superhb.arcademod.client.game.SnakeScreen;
import superhb.arcademod.game.ArcadeGame;
import superhb.arcademod.network.OpenMachinePayload;

class ArcadeInputTest {
	@Test
	void mouseBindingPressesAndReleasesControl () {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		List<KeyMapping> bindings = new ArrayList<>();
		ArcadeKey.register(bindings::add);
		KeyMapping up = bindings.get(ArcadeKey.UP.ordinal());
		InputConstants.Key previous = InputConstants.getKey(up.saveString());
		List<ArcadeKey> presses = new ArrayList<>();
		ArcadeScreen screen = new SnakeScreen(new OpenMachinePayload(1, ArcadeGame.SNAKE, false)) {
			@Override
			protected void onKeyPressed (ArcadeKey key) {
				presses.add(key);
			}
		};
		try {
			up.setKey(InputConstants.Type.MOUSE.getOrCreate(3));
			assertTrue(up.matchesMouse(3));
			screen.mouseClicked(0, 0, 3);
			assertEquals(List.of(ArcadeKey.UP), presses);
			assertTrue(screen.isHeld(ArcadeKey.UP));
			screen.mouseReleased(0, 0, 3);
			assertFalse(screen.isHeld(ArcadeKey.UP));
		} finally {
			up.setKey(previous);
		}
	}
}
