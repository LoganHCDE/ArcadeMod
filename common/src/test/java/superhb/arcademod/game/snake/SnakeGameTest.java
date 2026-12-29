package superhb.arcademod.game.snake;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.random.RandomGenerator;
import org.junit.jupiter.api.Test;
import superhb.arcademod.game.snake.SnakeGame.Cell;
import superhb.arcademod.game.snake.SnakeGame.Direction;

class SnakeGameTest {
	/** Where the snake starts. */
	private static final Cell START = new Cell(SnakeGame.WIDTH / 2, SnakeGame.HEIGHT / 2);
	private static final Cell CORNER = new Cell(0, 0);
	private static final int CELLS = SnakeGame.WIDTH * SnakeGame.HEIGHT;

	/** Puts each new point exactly where the test wants it. */
	private static final class Points implements RandomGenerator {
		private SnakeGame game;
		private Cell next = right(START, 1);

		@Override
		public long nextLong () {
			throw new UnsupportedOperationException();
		}

		@Override
		public int nextInt (int bound) {
			List<Cell> snake = game == null ? List.of(START) : body(game);
			assertEquals(CELLS - snake.size(), bound);
			assertFalse(snake.contains(next), "the test put the point on the snake");
			int index = next.y() * SnakeGame.WIDTH + next.x();
			for (Cell cell : snake) {
				if (cell.y() < next.y() || cell.y() == next.y() && cell.x() < next.x()) index--;
			}
			return index;
		}
	}

	private final Points points = new Points();
	private final SnakeGame game = newGame(points);

	private static SnakeGame newGame (Points points) {
		SnakeGame game = new SnakeGame(points);
		points.game = game;
		return game;
	}

	private static Cell right (Cell cell, int distance) {
		return new Cell(cell.x() + distance, cell.y());
	}

	private static List<Cell> body (SnakeGame game) {
		List<Cell> cells = new ArrayList<>();
		cells.add(game.head());
		game.tail().forEach(cells::add);
		return cells;
	}

	private void move (Direction direction) {
		game.turn(direction);
		game.step();
	}

	/** Eats points while moving right. Afterwards the next point is out of the way. */
	private void grow (int length) {
		for (int i = 1; i <= length; i++) {
			points.next = i == length ? CORNER : right(START, i + 1);
			move(Direction.RIGHT);
		}
	}

	@Test
	void waitsForADirection () {
		game.step();
		assertEquals(START, game.head());
	}

	@Test
	void growsOnlyWhenItEats () {
		grow(1);
		assertEquals(1, game.score());
		assertEquals(List.of(right(START, 1), START), body(game));

		move(Direction.RIGHT);
		assertEquals(1, game.score());
		assertEquals(List.of(right(START, 2), right(START, 1)), body(game));
	}

	@Test
	void twoQuickTurnsCannotReverseIt () {
		grow(2);
		game.turn(Direction.UP);
		game.turn(Direction.LEFT);
		game.step();

		assertFalse(game.isGameOver());
		assertEquals(new Cell(START.x() + 2, START.y() - 1), game.head());
	}

	@Test
	void everyWallEndsTheGame () {
		for (Direction direction : new Direction[] { Direction.UP, Direction.DOWN, Direction.LEFT, Direction.RIGHT }) {
			Points places = new Points();
			places.next = CORNER;
			SnakeGame walking = newGame(places);
			walking.turn(direction);
			int steps = 0;
			while (!walking.isGameOver()) {
				walking.step();
				assertTrue(++steps <= SnakeGame.HEIGHT);
			}
			Cell head = walking.head();
			assertTrue(head.x() == 0 || head.y() == 0 || head.x() == SnakeGame.WIDTH - 1 || head.y() == SnakeGame.HEIGHT - 1);
		}
	}

	@Test
	void runningIntoItselfEndsTheGame () {
		grow(4);
		move(Direction.DOWN);
		move(Direction.LEFT);
		assertFalse(game.isGameOver());
		move(Direction.UP);
		assertTrue(game.isGameOver());
	}

	@Test
	void mayMoveWhereTheEndOfTheTailJustWas () {
		grow(3);
		move(Direction.DOWN);
		move(Direction.LEFT);
		move(Direction.UP);

		assertFalse(game.isGameOver());
		assertEquals(right(START, 2), game.head());
	}

	/** Next cell on a round trip over the whole board: up and down the columns, then back along the top row. */
	private static Direction roundTrip (Cell cell) {
		if (cell.y() == 0) return cell.x() == 0 ? Direction.DOWN : Direction.LEFT;
		if (cell.x() % 2 == 0) return cell.y() == SnakeGame.HEIGHT - 1 ? Direction.RIGHT : Direction.DOWN;
		if (cell.y() > 1) return Direction.UP;
		return cell.x() == SnakeGame.WIDTH - 1 ? Direction.UP : Direction.RIGHT;
	}

	private static Cell ahead (Cell cell) {
		return switch (roundTrip(cell)) {
			case UP -> new Cell(cell.x(), cell.y() - 1);
			case DOWN -> new Cell(cell.x(), cell.y() + 1);
			case LEFT -> new Cell(cell.x() - 1, cell.y());
			case RIGHT -> right(cell, 1);
			case NONE -> cell;
		};
	}

	@Test
	void pointNeverAppearsOnTheSnake () {
		SnakeGame random = new SnakeGame(new Random(1));
		while (random.score() < 100) {
			assertFalse(body(random).contains(random.point()));
			random.turn(roundTrip(random.head()));
			random.step();
			assertFalse(random.isGameOver());
		}
	}

	@Test
	void fillingTheBoardEndsTheGame () {
		points.next = ahead(START);
		SnakeGame full = newGame(points);
		while (!full.isGameOver()) {
			Cell head = full.head();
			// The point is always one step further than the one being eaten.
			points.next = ahead(ahead(head));
			full.turn(roundTrip(head));
			full.step();
		}

		assertEquals(CELLS - 1, full.score());
		assertEquals((CELLS - 1) / 10, full.tickets());
		Cell head = full.head();
		full.step();
		assertEquals(head, full.head());
	}

	@Test
	void oneTicketForEveryTenPoints () {
		for (int eaten = 1; eaten <= 12; eaten++) {
			points.next = right(START, eaten + 1);
			if (eaten == 12) points.next = CORNER;
			move(Direction.RIGHT);
			assertEquals(eaten / 10, game.tickets(), "score " + eaten);
		}
	}
}
