package superhb.arcademod.game.pong;

import java.util.EnumSet;
import java.util.Set;
import java.util.random.RandomGenerator;

/**
 * Rules of Pong. The player has the right paddle, the computer the left one, and the first to ten points wins.
 * Positions are pixels inside the field. Paddles and ball are given by their upper left corner.
 */
public final class PongGame {
	public static final int FIELD_WIDTH = 236;
	public static final int FIELD_HEIGHT = 150;
	public static final int WALL_HEIGHT = 5;
	public static final int PADDLE_WIDTH = 5;
	public static final int PADDLE_HEIGHT = 28;
	public static final int BALL_SIZE = 4;
	public static final int AI_X = 0;
	public static final int PLAYER_X = FIELD_WIDTH - PADDLE_WIDTH;
	public static final int MIN_PADDLE_Y = WALL_HEIGHT;
	public static final int MAX_PADDLE_Y = FIELD_HEIGHT - WALL_HEIGHT - PADDLE_HEIGHT;
	public static final int WINNING_SCORE = 10;
	private static final int WIN_TICKETS = 10;
	/** The ball and the computer move in small steps, so that the ball cannot jump into walls or paddles. */
	private static final int STEPS_PER_TICK = 3;
	private static final int SERVE_X = 116;
	private static final int SERVE_END_Y = 117;

	private final RandomGenerator random;
	private int ballX;
	private int ballY;
	private int directionX = 1;
	private int directionY = 1;
	private Angle angle;
	private int aiY = MIN_PADDLE_Y;
	private int playerY = (MIN_PADDLE_Y + MAX_PADDLE_Y) / 2;
	private int aiScore;
	private int playerScore;

	public PongGame (RandomGenerator random) {
		this.random = random;
		serve(directionX);
	}

	/** Moves the player's paddle as close to a height as the walls allow. */
	public void movePlayer (int y) {
		if (!isGameOver()) playerY = Math.clamp(y, MIN_PADDLE_Y, MAX_PADDLE_Y);
	}

	/** Advances the game by one tick and returns what happened in it. */
	public Set<Event> tick () {
		Set<Event> events = EnumSet.noneOf(Event.class);
		for (int i = 0; i < STEPS_PER_TICK && !isGameOver(); i++) step(events);
		return events;
	}

	private void step (Set<Event> events) {
		moveAi();
		ballX += directionX * angle.dx;
		ballY += directionY * angle.dy;

		if (ballX < 0) {
			playerScore++;
			events.add(Event.MISS);
			serve(1);
		} else if (ballX + BALL_SIZE > FIELD_WIDTH) {
			aiScore++;
			events.add(Event.MISS);
			serve(-1);
		} else {
			bounceOffWalls(events);
			bounceOffPaddle(AI_X, aiY, 1, events);
			bounceOffPaddle(PLAYER_X, playerY, -1, events);
		}
	}

	/** The computer tries to keep the top of its paddle level with the ball. */
	private void moveAi () {
		if (aiY > ballY && aiY > MIN_PADDLE_Y) aiY--;
		else if (aiY < ballY && aiY < MAX_PADDLE_Y) aiY++;
	}

	/** Puts the ball back in the middle, flying towards whoever won the last point. */
	private void serve (int towards) {
		ballX = SERVE_X;
		ballY = random.nextInt(WALL_HEIGHT, SERVE_END_Y);
		directionX = towards;
		angle = random.nextBoolean() ? Angle.DIAGONAL : Angle.FLAT;
	}

	// Only a ball that flies into something bounces, so it can never get stuck inside of it.

	private void bounceOffWalls (Set<Event> events) {
		boolean top = directionY < 0 && ballY < WALL_HEIGHT;
		boolean bottom = directionY > 0 && ballY + BALL_SIZE > FIELD_HEIGHT - WALL_HEIGHT;
		if (top || bottom) {
			// The part of the step past the wall takes the ball back into the field.
			int edge = top ? WALL_HEIGHT : FIELD_HEIGHT - WALL_HEIGHT - BALL_SIZE;
			ballY = 2 * edge - ballY;
			directionY = -directionY;
			events.add(Event.WALL);
		}
	}

	private void bounceOffPaddle (int paddleX, int paddleY, int away, Set<Event> events) {
		boolean touches = ballX < paddleX + PADDLE_WIDTH && ballX + BALL_SIZE > paddleX
				&& ballY < paddleY + PADDLE_HEIGHT && ballY + BALL_SIZE > paddleY;
		if (!touches || directionX == away) return;
		directionX = away;
		angle = angle.afterHit(paddleY + PADDLE_HEIGHT - ballY);
		events.add(Event.HIT);
	}

	/** Puts the ball somewhere, for tests. */
	void placeBall (int x, int y, int towardsX, int towardsY, Angle newAngle) {
		ballX = x;
		ballY = y;
		directionX = towardsX;
		directionY = towardsY;
		angle = newAngle;
	}

	public int ballX () {
		return ballX;
	}

	public int ballY () {
		return ballY;
	}

	public int aiY () {
		return aiY;
	}

	public int playerY () {
		return playerY;
	}

	public int aiScore () {
		return aiScore;
	}

	public int playerScore () {
		return playerScore;
	}

	public boolean isGameOver () {
		return aiScore >= WINNING_SCORE || playerScore >= WINNING_SCORE;
	}

	public boolean isWon () {
		return playerScore >= WINNING_SCORE;
	}

	/** Winning pays a fixed amount. Before that, a player who is ahead gets one ticket per point. */
	public int tickets () {
		if (isWon()) return WIN_TICKETS;
		return !isGameOver() && playerScore > aiScore ? playerScore : 0;
	}

	public enum Event { WALL, HIT, MISS }

	/** How steeply the ball flies, as the distance it covers in one step. */
	enum Angle {
		DIAGONAL(1, 1), FLAT(2, 1), STEEP(1, 2);

		private final int dx;
		private final int dy;

		Angle (int dx, int dy) {
			this.dx = dx;
			this.dy = dy;
		}

		/**
		 * Angle after hitting a paddle. The height is measured from the bottom of the paddle up to the top of the
		 * ball. The ends of the paddle send the ball off flat, the middle steeply, and in between diagonally.
		 */
		private Angle afterHit (int height) {
			int fromCenter = Math.abs(height - PADDLE_HEIGHT / 2);
			if (fromCenter == 0) return this;
			if (fromCenter > 9) return FLAT;
			return fromCenter > 4 ? DIAGONAL : STEEP;
		}
	}
}
