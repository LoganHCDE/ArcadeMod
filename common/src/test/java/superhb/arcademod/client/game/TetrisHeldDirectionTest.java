package superhb.arcademod.client.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Random;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.lwjgl.glfw.GLFW;
import superhb.arcademod.client.gui.ArcadeScreen;
import superhb.arcademod.game.ArcadeGame;
import superhb.arcademod.game.spaceinvaders.SpaceInvadersGame;
import superhb.arcademod.game.tetris.TetrisGame;
import superhb.arcademod.network.OpenMachinePayload;

class TetrisHeldDirectionTest {
	@BeforeAll
	static void bootstrap () {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@ParameterizedTest
	@CsvSource({"true, true", "true, false", "false, true", "false, false"})
	void lastPressWinsUntilReleased (boolean leftFirst, boolean releaseFirst) throws ReflectiveOperationException {
		TetrisGame game = new TetrisGame(new Random(1), TetrisGame.MIN_LEVEL);
		TetrisScreen screen = playing(game);
		int first = leftFirst ? GLFW.GLFW_KEY_LEFT : GLFW.GLFW_KEY_RIGHT;
		int second = leftFirst ? GLFW.GLFW_KEY_RIGHT : GLFW.GLFW_KEY_LEFT;
		int direction = leftFirst ? TetrisGame.RIGHT : TetrisGame.LEFT;
		int start = game.piece().x();

		screen.keyPressed(first, 0, 0);
		assertEquals(start - direction, game.piece().x());
		screen.keyPressed(second, 0, 0);
		assertEquals(start, game.piece().x());
		// A repeated event for the older key must not change priority.
		screen.keyPressed(first, 0, 0);
		for (int i = 0; i < 4; i++) screen.tick();
		assertEquals(start + direction, game.piece().x());

		screen.keyReleased(releaseFirst ? first : second, 0, 0);
		screen.tick();
		screen.tick();
		int expected = releaseFirst ? start + 2 * direction : start;
		assertEquals(expected, game.piece().x());

		screen.keyReleased(releaseFirst ? second : first, 0, 0);
		screen.tick();
		screen.tick();
		assertEquals(expected, game.piece().x());
	}

	@ParameterizedTest
	@CsvSource({"TETRIS, false", "TETRIS, true", "SPACE_INVADERS, false", "SPACE_INVADERS, true"})
	void directionHeldAcrossStart (ArcadeGame game, boolean coins) throws ReflectiveOperationException {
		Minecraft client = mock(Minecraft.class);
		when(client.getSoundManager()).thenReturn(mock(SoundManager.class));
		OpenMachinePayload machine = new OpenMachinePayload(1, game, coins);
		ArcadeScreen screen = game == ArcadeGame.TETRIS ? new TetrisScreen(machine) {
			{ minecraft = client; }
		} : new SpaceInvadersScreen(machine) {
			{ minecraft = client; }
		};
		screen.keyPressed(GLFW.GLFW_KEY_LEFT, 0, 0);
		screen.keyPressed(GLFW.GLFW_KEY_RIGHT, 0, 0);
		screen.keyPressed(GLFW.GLFW_KEY_LEFT, 0, 0); // repeat
		if (coins) {
			select(screen);
			screen.onCoinResult(true);
		}
		select(screen);
		if (game == ArcadeGame.TETRIS) {
			select(screen);
			Field field = TetrisScreen.class.getDeclaredField("tetris");
			field.setAccessible(true);
			TetrisGame tetris = (TetrisGame)field.get(screen);
			int start = tetris.piece().x();
			screen.tick();
			assertEquals(start + 1, tetris.piece().x());
		} else {
			Field field = SpaceInvadersScreen.class.getDeclaredField("game");
			field.setAccessible(true);
			SpaceInvadersGame invaders = (SpaceInvadersGame)field.get(screen);
			int start = invaders.tankX();
			for (int i = 0; i < 40 && start == invaders.tankX(); i++) screen.tick();
			assertEquals(1, Integer.compare(invaders.tankX(), start));
		}
	}

	private void select (ArcadeScreen screen) {
		screen.keyPressed(GLFW.GLFW_KEY_ENTER, 0, 0);
		screen.keyReleased(GLFW.GLFW_KEY_ENTER, 0, 0);
	}

	private TetrisScreen playing (TetrisGame game) throws ReflectiveOperationException {
		TetrisScreen screen = new TetrisScreen(new OpenMachinePayload(1, ArcadeGame.TETRIS, false)) {
			{
				minecraft = mock(Minecraft.class);
				when(minecraft.getSoundManager()).thenReturn(mock(SoundManager.class));
			}
		};
		// Use a fixed piece sequence without starting a session on a server.
		Field tetris = TetrisScreen.class.getDeclaredField("tetris");
		tetris.setAccessible(true);
		tetris.set(screen, game);
		Field page = TetrisScreen.class.getDeclaredField("page");
		page.setAccessible(true);
		page.set(screen, Arrays.stream(page.getType().getEnumConstants()).filter(p -> p.toString().equals("GAME")).findFirst().orElseThrow());
		return screen;
	}
}
