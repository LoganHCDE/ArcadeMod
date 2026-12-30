package superhb.arcademod.game.pong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;
import superhb.arcademod.game.pong.PongGame.Angle;
import superhb.arcademod.game.pong.PongGame.Event;

class PongGameTest {
	private final PongGame game = new PongGame(new Random(1));

	@Test
	void missedBallCountsOnce () {
		game.movePlayer(PongGame.MIN_PADDLE_Y);
		game.placeBall(233, 100, 1, 1, Angle.DIAGONAL);

		assertEquals(EnumSet.of(Event.MISS), game.tick());
		assertEquals(1, game.aiScore());
		assertEquals(0, game.playerScore());
	}

	@Test
	void serveFliesTowardsWhoWonThePoint () {
		game.placeBall(1, 100, -1, 1, Angle.DIAGONAL);
		game.tick();
		int before = game.ballX();
		game.tick();

		assertEquals(1, game.playerScore());
		assertTrue(game.ballX() > before);
	}

	@Test
	void ballReflectsAtTheInsideEdgesOfBothWalls () {
		int top = PongGame.WALL_HEIGHT;
		int bottom = PongGame.FIELD_HEIGHT - PongGame.WALL_HEIGHT - PongGame.BALL_SIZE;
		// A steep shot travels six pixels per tick. Four to the wall leaves two on the way back.
		game.placeBall(100, top + 4, 1, -1, Angle.STEEP);
		assertEquals(Set.of(Event.WALL), game.tick());
		assertEquals(top + 2, game.ballY());

		game.placeBall(100, bottom - 4, 1, 1, Angle.STEEP);
		assertEquals(Set.of(Event.WALL), game.tick());
		assertEquals(bottom - 2, game.ballY());
	}

	@Test
	void ballDoesNotStickToTheWall () {
		game.placeBall(100, 5, 1, -1, Angle.STEEP);
		assertEquals(EnumSet.of(Event.WALL), game.tick());
		for (int i = 0; i < 5; i++) assertEquals(Set.of(), game.tick());
		assertTrue(game.ballY() > PongGame.WALL_HEIGHT);
	}

	@Test
	void ballDoesNotStickInsideAPaddle () {
		game.movePlayer(60);
		game.placeBall(PongGame.PLAYER_X - 1, 70, 1, 1, Angle.DIAGONAL);

		assertEquals(EnumSet.of(Event.HIT), game.tick());
		for (int i = 0; i < 5; i++) assertEquals(Set.of(), game.tick());
		assertTrue(game.ballX() < PongGame.PLAYER_X - PongGame.BALL_SIZE);
	}

	/** Returns how far the ball moves in a tick after it hit the paddle at a height above the paddle's bottom. */
	private int[] speedAfterHit (int height) {
		PongGame other = new PongGame(new Random(1));
		other.movePlayer(60);
		int y = 60 + PongGame.PADDLE_HEIGHT - height;
		other.placeBall(PongGame.PLAYER_X - 4, y - 1, 1, 1, Angle.DIAGONAL);
		other.tick();
		int x = other.ballX();
		int afterY = other.ballY();
		other.tick();
		return new int[] { x - other.ballX(), Math.abs(other.ballY() - afterY) };
	}

	private void assertSpeed (int x, int y, int height) {
		int[] speed = speedAfterHit(height);
		assertEquals(x, speed[0], "x at height " + height);
		assertEquals(y, speed[1], "y at height " + height);
	}

	@Test
	void whereTheBallHitsThePaddleSetsTheAngle () {
		assertSpeed(6, 3, 27);
		assertSpeed(3, 3, 21);
		assertSpeed(3, 6, 16);
		assertSpeed(3, 6, 12);
		assertSpeed(3, 3, 7);
		assertSpeed(6, 3, 2);
	}

	@Test
	void paddleStaysBetweenTheWalls () {
		game.movePlayer(-500);
		assertEquals(PongGame.MIN_PADDLE_Y, game.playerY());
		game.movePlayer(500);
		assertEquals(PongGame.MAX_PADDLE_Y, game.playerY());
	}

	@Test
	void tenPointsEndTheGame () {
		game.movePlayer(PongGame.MIN_PADDLE_Y);
		for (int i = 0; i < PongGame.WINNING_SCORE; i++) {
			assertFalse(game.isGameOver());
			game.placeBall(233, 100, 1, 1, Angle.DIAGONAL);
			game.tick();
		}

		assertTrue(game.isGameOver());
		assertFalse(game.isWon());
		assertEquals(0, game.tickets());
		int x = game.ballX();
		assertEquals(Set.of(), game.tick());
		assertEquals(x, game.ballX());
		assertEquals(10, game.aiScore());
	}

	private void scorePlayer (int points) {
		for (int i = 0; i < points; i++) {
			game.placeBall(1, 100, -1, 1, Angle.DIAGONAL);
			game.tick();
		}
	}

	private void scoreAi (int points) {
		game.movePlayer(PongGame.MIN_PADDLE_Y);
		for (int i = 0; i < points; i++) {
			game.placeBall(233, 100, 1, 1, Angle.DIAGONAL);
			game.tick();
		}
	}

	@Test
	void leadingPlayerGetsTheirScoreAsTickets () {
		scoreAi(2);
		scorePlayer(2);
		assertEquals(0, game.tickets());
		scorePlayer(1);
		assertEquals(3, game.tickets());
	}

	@Test
	void winningPaysTenTickets () {
		scoreAi(9);
		scorePlayer(10);
		assertTrue(game.isWon());
		assertEquals(10, game.tickets());
	}

	@Test
	void playerCanBeatTheComputerAndTheBallStaysInTheField () {
		for (int seed = 0; seed < 20; seed++) {
			PongGame match = new PongGame(new Random(seed));
			Random aim = new Random(seed);
			int height = 14;
			for (int tick = 0; tick < 20 * 60 * 20 && !match.isGameOver(); tick++) {
				if (match.tick().contains(Event.HIT)) height = 1 + aim.nextInt(27);
				match.movePlayer(match.ballY() + height - PongGame.PADDLE_HEIGHT);
				assertTrue(match.ballX() >= 0 && match.ballX() + PongGame.BALL_SIZE <= PongGame.FIELD_WIDTH);
				assertTrue(match.ballY() >= 0 && match.ballY() + PongGame.BALL_SIZE <= PongGame.FIELD_HEIGHT);
			}
			assertTrue(match.isWon(), "seed " + seed + " " + match.playerScore() + ":" + match.aiScore());
		}
	}
}
