package superhb.arcademod.client;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.server.Bootstrap;
import net.minecraft.sounds.SoundSource;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;
import superhb.arcademod.client.game.SnakeScreen;
import superhb.arcademod.config.ClientConfig;
import superhb.arcademod.game.ArcadeGame;
import superhb.arcademod.network.OpenMachinePayload;
import superhb.arcademod.registry.ArcadeSounds;

class InsertCoinSoundTest {
	@Test
	void mutingTheMachineAlsoMutesCoinInsertion () throws ReflectiveOperationException {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		Minecraft client = mock(Minecraft.class);
		SoundManager sounds = mock(SoundManager.class);
		when(client.getSoundManager()).thenReturn(sounds);
		SnakeScreen screen = new SnakeScreen(new OpenMachinePayload(1, ArcadeGame.SNAKE, true)) {
			{
				minecraft = client;
			}
		};

		// Change the in-memory volume without writing the player's configuration.
		Field volume = ClientConfig.class.getDeclaredField("volume");
		volume.setAccessible(true);
		int before = ClientConfig.volume();
		try {
			volume.setInt(null, 0);
			screen.keyPressed(GLFW.GLFW_KEY_ENTER, 0, 0);
			verifyNoInteractions(sounds);
			screen.keyReleased(GLFW.GLFW_KEY_ENTER, 0, 0);
			volume.setInt(null, 20);
			screen.keyPressed(GLFW.GLFW_KEY_ENTER, 0, 0);
			verify(sounds).play(argThat(sound -> sound.getLocation().equals(ArcadeSounds.INSERT_COIN.location())
					&& sound.getSource() == SoundSource.BLOCKS));
		} finally {
			volume.setInt(null, before);
		}
	}
}
