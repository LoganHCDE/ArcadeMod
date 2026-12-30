package superhb.arcademod.game;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ArcadeGameTest {
	/** The table in README.md. */
	@ParameterizedTest
	@CsvSource({ "SNAKE, 1", "TETRIS, 2", "PACMAN, 4", "PONG, 1", "SPACE_INVADERS, 4" })
	void costsWhatTheReadmeSays (ArcadeGame game, int coins) {
		assertEquals(coins, game.cost());
	}
}
