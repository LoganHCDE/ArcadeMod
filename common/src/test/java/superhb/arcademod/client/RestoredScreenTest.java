package superhb.arcademod.client;

import static org.junit.jupiter.api.Assertions.fail;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;
import superhb.arcademod.client.game.SnakeScreen;
import superhb.arcademod.game.ArcadeGame;
import superhb.arcademod.network.OpenMachinePayload;

class RestoredScreenTest {
	@Test
	void restoredMachineClosesBeforeAnotherTick () {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		Minecraft client = mock(Minecraft.class);
		SnakeScreen screen = new SnakeScreen(new OpenMachinePayload(1, ArcadeGame.SNAKE, false)) {
			{
				minecraft = client;
			}

			@Override
			protected void onKeyPressed (ArcadeKey key) {
				fail("A closed machine received " + key);
			}

			@Override
			protected void tickMachine () {
				fail("A closed machine advanced the game");
			}
		};

		// A resource pack prompt removes its parent and adds the same screen back afterwards.
		screen.removed();
		client.screen = screen;
		screen.added();
		screen.keyPressed(GLFW.GLFW_KEY_UP, 0, 0);
		List<KeyMapping> bindings = new ArrayList<>();
		ArcadeKey.register(bindings::add);
		KeyMapping select = bindings.get(ArcadeKey.SELECT.ordinal());
		InputConstants.Key previous = InputConstants.getKey(select.saveString());
		try {
			select.setKey(InputConstants.Type.MOUSE.getOrCreate(3));
			screen.mouseClicked(0, 0, 3);
		} finally {
			select.setKey(previous);
		}
		screen.tick();

		verify(client).setScreen(null);
	}
}
