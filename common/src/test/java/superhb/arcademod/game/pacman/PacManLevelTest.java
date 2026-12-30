package superhb.arcademod.game.pacman;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import superhb.arcademod.game.pacman.PacManGame.Phase;

class PacManLevelTest {
	/** The long corridor at the bottom. */
	private static final int ROW = 29;
	private static final int START = 26 * Maze.TILE;

	private static PacManGame playing (int level) {
		PacManGame game = new PacManGame(new Random(1), level);
		for (int i = 0; i < 200 && game.phase() != Phase.PLAYING; i++) game.tick();
		assertEquals(Phase.PLAYING, game.phase());
		return game;
	}

	/** Pixels Pac-Man walks to the left in a second, while the ghosts stay in front of their house. */
	private static int walk (PacManGame game) {
		game.pacMan().place(START, ROW * Maze.TILE, Direction.LEFT);
		for (int tick = 0; tick < 20; tick++) {
			for (Ghost ghost : game.ghosts()) {
				if (ghost.isTouchable()) ghost.place(108, 88, Direction.LEFT);
			}
			game.tick();
		}
		return START - game.pacMan().x();
	}

	private static void clearCorridor (PacManGame game) {
		for (int column = 1; column <= 26; column++) game.maze().eat(new Tile(column, ROW));
	}

	/** The speeds of the original in pixels per step, three steps in each of 20 ticks. */
	@ParameterizedTest
	@CsvSource({ "1, 48", "2, 54", "4, 54", "5, 60", "20, 60", "21, 54" })
	void pacManGetsFasterWithTheLevels (int level, int pixels) {
		PacManGame game = playing(level);
		clearCorridor(game);
		assertEquals(pixels, walk(game), 1);
	}

	@ParameterizedTest
	@ValueSource(ints = { 1, 2 })
	void eatingSlowsPacManDown (int level) {
		PacManGame empty = playing(level);
		clearCorridor(empty);
		PacManGame full = playing(level);
		int withoutFood = walk(empty);
		int eating = walk(full);
		assertTrue(eating < withoutFood, eating + " pixels while eating, " + withoutFood + " without food");
		assertTrue(full.score() > 0);
	}

	/** The fruit of each level and its points, as in the arcade game. */
	@ParameterizedTest
	@CsvSource({ "1, 100", "2, 300", "3, 500", "4, 500", "5, 700", "6, 700", "7, 1000", "9, 2000", "11, 3000", "13, 5000", "30, 5000" })
	void eatingTheFruitPaysForTheLevel (int level, int points) {
		PacManGame game = playing(level);
		int eaten = 0;
		// The fruit appears with the 70th piece of food.
		for (int row = 0; row < Maze.ROWS && eaten < 69; row++) {
			for (int column = 0; column < Maze.COLUMNS && eaten < 69; column++) {
				if (row != ROW && game.maze().eat(new Tile(column, row)) != Maze.Food.NONE) eaten++;
			}
		}
		game.pacMan().place(20 * Maze.TILE + 1, ROW * Maze.TILE, Direction.LEFT);
		game.tick();
		assertTrue(game.isFruitVisible());

		int score = game.score();
		game.pacMan().place(104, 136, Direction.LEFT);
		game.tick();
		assertEquals(score + points, game.score());
	}
}
