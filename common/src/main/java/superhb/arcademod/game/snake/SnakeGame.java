package superhb.arcademod.game.snake;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.random.RandomGenerator;

/** Rules of Snake. The snake eats points, grows, and must not hit the walls or itself. */
public final class SnakeGame {
	public static final int WIDTH = 26;
	public static final int HEIGHT = 37;

	private final RandomGenerator random;
	/** The body without the head. The first element is right behind the head. */
	private final Deque<Cell> tail = new ArrayDeque<>();
	private Cell head = new Cell(WIDTH / 2, HEIGHT / 2);
	private Cell point;
	private Direction direction = Direction.NONE;
	/** Direction of the last step. Turning back into it is not possible, no matter how fast the player presses keys. */
	private Direction lastStep = Direction.NONE;
	private boolean gameOver;

	public SnakeGame (RandomGenerator random) {
		this.random = random;
		placePoint();
	}

	/** Changes the direction. Ignored if the snake would turn around into its own tail. */
	public void turn (Direction next) {
		if (!tail.isEmpty() && next == lastStep.opposite()) return;
		direction = next;
	}

	/** Moves the snake one cell. It does not move until the player picked a direction. */
	public void step () {
		if (gameOver || direction == Direction.NONE) return;

		Cell next = new Cell(head.x + direction.dx, head.y + direction.dy);
		lastStep = direction;
		tail.addFirst(head);
		boolean eats = next.equals(point);
		if (!eats) tail.removeLast();

		if (!isInside(next) || tail.contains(next)) {
			gameOver = true;
			return;
		}
		head = next;
		if (eats) placePoint();
	}

	private static boolean isInside (Cell cell) {
		return cell.x >= 0 && cell.x < WIDTH && cell.y >= 0 && cell.y < HEIGHT;
	}

	private void placePoint () {
		int free = WIDTH * HEIGHT - tail.size() - 1;
		if (free <= 0) {
			gameOver = true;
			return;
		}
		int index = random.nextInt(free);
		for (int y = 0; y < HEIGHT; y++) {
			for (int x = 0; x < WIDTH; x++) {
				Cell cell = new Cell(x, y);
				if (cell.equals(head) || tail.contains(cell)) continue;
				if (index-- == 0) {
					point = cell;
					return;
				}
			}
		}
	}

	public Cell head () {
		return head;
	}

	public Iterable<Cell> tail () {
		return tail;
	}

	public Cell point () {
		return point;
	}

	/** Number of points eaten. */
	public int score () {
		return tail.size();
	}

	/** One ticket for every ten points. */
	public int tickets () {
		return score() / 10;
	}

	public boolean isGameOver () {
		return gameOver;
	}

	public record Cell(int x, int y) {}

	public enum Direction {
		NONE(0, 0), UP(0, -1), DOWN(0, 1), LEFT(-1, 0), RIGHT(1, 0);

		private final int dx;
		private final int dy;

		Direction (int dx, int dy) {
			this.dx = dx;
			this.dy = dy;
		}

		Direction opposite () {
			return switch (this) {
				case NONE -> NONE;
				case UP -> DOWN;
				case DOWN -> UP;
				case LEFT -> RIGHT;
				case RIGHT -> LEFT;
			};
		}
	}
}
