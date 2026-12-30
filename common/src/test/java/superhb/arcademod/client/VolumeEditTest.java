package superhb.arcademod.client;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.withSettings;

import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;
import org.mockito.MockMakers;
import org.mockito.MockedStatic;
import superhb.arcademod.client.game.TetrisScreen;
import superhb.arcademod.config.ClientConfig;
import superhb.arcademod.game.ArcadeGame;
import superhb.arcademod.network.OpenMachinePayload;

class VolumeEditTest {
	@Test
	void volumeOnlyChangesWhenSaved () {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		try (MockedStatic<ClientConfig> config = mockStatic(ClientConfig.class, withSettings().mockMaker(MockMakers.INLINE))) {
			config.when(ClientConfig::volume).thenReturn(80);
			TetrisScreen interrupted = editVolume();
			press(interrupted, GLFW.GLFW_KEY_LEFT);
			interrupted.removed();
			config.verify(() -> ClientConfig.setVolume(anyInt()), never());

			TetrisScreen screen = editVolume();
			press(screen, GLFW.GLFW_KEY_LEFT);
			press(screen, GLFW.GLFW_KEY_ESCAPE);
			config.verify(() -> ClientConfig.setVolume(anyInt()), never());
			press(screen, GLFW.GLFW_KEY_ENTER);
			press(screen, GLFW.GLFW_KEY_RIGHT);
			config.verify(() -> ClientConfig.setVolume(anyInt()), never());
			press(screen, GLFW.GLFW_KEY_ENTER);
			config.verify(() -> ClientConfig.setVolume(90));
		}
	}

	private TetrisScreen editVolume () {
		TetrisScreen screen = new TetrisScreen(new OpenMachinePayload(1, ArcadeGame.TETRIS, false)) {
			{
				minecraft = mock(Minecraft.class);
			}
		};
		press(screen, GLFW.GLFW_KEY_UP);
		press(screen, GLFW.GLFW_KEY_ENTER);
		press(screen, GLFW.GLFW_KEY_ENTER);
		return screen;
	}

	private void press (TetrisScreen screen, int key) {
		screen.keyPressed(key, 0, 0);
		screen.keyReleased(key, 0, 0);
	}
}
