package superhb.arcademod.game.pong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;
import superhb.arcademod.game.pong.PongGame.Angle;
import superhb.arcademod.game.pong.PongGame.Event;

class PongOpponentTest {
	private final PongGame game = new PongGame(new Random(1));

	@Test
	void computerFollowsTheBallAndStaysBetweenTheWalls () {
		for (int i = 0; i < 60; i++) {
			game.placeBall(116, 140, 1, 1, Angle.DIAGONAL);
			game.tick();
		}
		assertEquals(PongGame.MAX_PADDLE_Y, game.aiY());
		for (int i = 0; i < 60; i++) {
			game.placeBall(116, PongGame.WALL_HEIGHT, 1, 1, Angle.DIAGONAL);
			game.tick();
		}
		assertTrue(game.aiY() >= PongGame.MIN_PADDLE_Y && game.aiY() < 20, "computer paddle at " + game.aiY());
	}

	@Test
	void computerReturnsTheBall () {
		game.placeBall(PongGame.PADDLE_WIDTH + 1, 12, -1, 1, Angle.DIAGONAL);
		assertTrue(game.tick().contains(Event.HIT));
		assertEquals(0, game.playerScore());
	}

	@Test
	void theTenthPointOfThePlayerEndsTheGame () {
		for (int i = 0; i < 10; i++) {
			assertFalse(game.isGameOver());
			game.placeBall(1, 100, -1, 1, Angle.DIAGONAL);
			game.tick();
		}

		assertTrue(game.isGameOver());
		int x = game.ballX();
		assertEquals(Set.of(), game.tick());
		assertEquals(x, game.ballX());
		assertEquals(10, game.playerScore());
	}
}
