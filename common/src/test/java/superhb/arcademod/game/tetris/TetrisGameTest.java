package superhb.arcademod.game.tetris;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Random;
import java.util.random.RandomGenerator;
import org.junit.jupiter.api.Test;
import superhb.arcademod.game.tetris.TetrisGame.Piece;
import superhb.arcademod.game.tetris.Tetromino.Cell;

class TetrisGameTest {
	@Test
	void newPieceAppearsInTheTopRows () {
		for (Tetromino shape : Tetromino.values()) {
			TetrisGame game = game(shape);
			assertEquals(0, game.piece().cells().stream().mapToInt(Cell::y).min().orElseThrow(), shape.name());
		}
	}

	@Test
	void rotatingANewPieceKeepsItInsideTheBoard () {
		for (Tetromino shape : Tetromino.values()) {
			TetrisGame game = game(shape);
			for (int i = 0; i < Tetromino.ROTATIONS * 2; i++) {
				int before = game.piece().rotation();
				game.rotate();
				assertNotEquals(before, game.piece().rotation(), shape.name());
				assertInside(game.piece());
			}
		}
	}

	@Test
	void asymmetricPiecesTurnClockwise () {
		for (Tetromino shape : List.of(Tetromino.J, Tetromino.L, Tetromino.T)) {
			TetrisGame game = game(shape);
			game.tick(0, true); // Leave room to turn around the center of the 3 by 3 square.
			for (int i = 0; i < Tetromino.ROTATIONS; i++) {
				Piece before = game.piece();
				game.rotate();
				for (Cell cell : before.cells()) {
					int x = cell.x() - before.x();
					int y = cell.y() - before.y();
					Cell expected = new Cell(before.x() + 2 - y, before.y() + x);
					assertTrue(game.piece().cells().contains(expected), shape + " should include " + expected);
				}
			}
		}
	}

	@Test
	void rotatingAtTheFloorIsRefusedInsteadOfCrashing () {
		TetrisGame game = game(Tetromino.I);
		for (int i = 0; i < 17; i++) game.tick(0, true);
		assertEquals(17, game.piece().cells().get(0).y());

		game.rotate();

		assertEquals(0, game.piece().rotation());
	}

	@Test
	void rotatingAgainstAWallIsRefused () {
		TetrisGame game = game(Tetromino.I);
		game.rotate();
		for (int i = 0; i < 10; i++) game.shift(TetrisGame.LEFT);
		assertEquals(0, game.piece().cells().get(0).x());

		game.rotate();

		assertEquals(1, game.piece().rotation());
	}

	@Test
	void piecesStopAtWallsAndAtTheStack () {
		TetrisGame game = game(Tetromino.O);
		game.setBlock(7, 0, Tetromino.T);
		for (int i = 0; i < 10; i++) game.shift(TetrisGame.RIGHT);
		assertEquals(5, game.piece().x());

		for (int i = 0; i < 10; i++) game.shift(TetrisGame.LEFT);
		assertEquals(0, game.piece().x());
	}

	@Test
	void rotatingIntoTheStackIsRefused () {
		TetrisGame game = game(Tetromino.I);
		game.setBlock(4, 2, Tetromino.T);

		game.rotate();

		assertEquals(0, game.piece().rotation());
	}

	@Test
	void shortTapMovesOneColumnAndAHeldKeyRepeats () {
		TetrisGame game = game(Tetromino.O);
		game.shift(TetrisGame.LEFT);
		for (int i = 0; i < 3; i++) game.tick(TetrisGame.LEFT, false);
		assertEquals(2, game.piece().x());

		game.tick(TetrisGame.LEFT, false);
		assertEquals(1, game.piece().x());
		game.tick(TetrisGame.LEFT, false);
		game.tick(TetrisGame.LEFT, false);
		assertEquals(0, game.piece().x());
	}

	@Test
	void tapOfTheDropKeyBetweenTwoTicksIsNotLost () {
		TetrisGame game = game(Tetromino.O);

		game.softDrop();
		game.tick(0, false);
		game.tick(0, false);

		assertEquals(0, game.piece().y());
	}

	@Test
	void heldDropKeyFallsOneRowPerTick () {
		TetrisGame game = game(Tetromino.O);

		for (int i = 0; i < 5; i++) game.tick(0, true);

		assertEquals(4, game.piece().y());
	}

	@Test
	void fallingSpeedDependsOnTheStartLevel () {
		int[] ticksPerRow = { 10, 10, 9, 8, 7, 6, 5, 4, 3, 2 };
		for (int level = TetrisGame.MIN_LEVEL; level <= TetrisGame.MAX_LEVEL; level++) {
			TetrisGame game = new TetrisGame(script(Tetromino.O), level);
			int y = game.piece().y();
			for (int i = 1; i < ticksPerRow[level - 1]; i++) game.tick(0, false);
			assertEquals(y, game.piece().y());
			game.tick(0, false);
			assertEquals(y + 1, game.piece().y());
		}
	}

	@Test
	void clearsSeveralRowsThatAreNotNextToEachOther () {
		TetrisGame game = game(Tetromino.I);
		game.rotate();
		// The upright I fills column 4 of rows 14 to 17. Rows 14 and 16 only miss that column.
		for (int x = 0; x < TetrisGame.WIDTH; x++) {
			if (x == 4) continue;
			game.setBlock(x, 14, Tetromino.J);
			game.setBlock(x, 16, Tetromino.L);
		}
		game.setBlock(0, 13, Tetromino.S);
		game.setBlock(1, 15, Tetromino.Z);
		game.setBlock(2, 17, Tetromino.T);

		drop(game);

		assertEquals(2, game.rows());
		assertEquals(2, game.tickets());
		assertEquals(2 * 41 + 17, game.score());
		assertEquals(Tetromino.S, game.blockAt(0, 15));
		assertEquals(Tetromino.Z, game.blockAt(1, 16));
		assertEquals(Tetromino.T, game.blockAt(2, 17));
		assertEquals(Tetromino.I, game.blockAt(4, 16));
		assertEquals(Tetromino.I, game.blockAt(4, 17));
		assertNull(game.blockAt(4, 15));
		assertNull(game.blockAt(0, 14));
	}

	@Test
	void clearsFourRowsAtOnce () {
		TetrisGame game = game(Tetromino.I);
		game.rotate();
		for (int y = 14; y < TetrisGame.HEIGHT; y++) fillRowExcept(game, y, 4);

		drop(game);

		assertEquals(4, game.rows());
		assertEquals(0, countBlocks(game));
	}

	@Test
	void levelGoesUpEveryTenRowsAfterTheStartLevel () {
		TetrisGame fromStart = new TetrisGame(script(Tetromino.I), 1);
		TetrisGame fromThree = new TetrisGame(script(Tetromino.I), 3);
		for (int cleared = 4; cleared <= 120; cleared += 4) {
			clearFourRows(fromStart);
			clearFourRows(fromThree);
			assertEquals(cleared, fromStart.rows());
			assertEquals(Math.min(10, cleared / 10 + 1), fromStart.level());
			assertEquals(Math.max(3, Math.min(10, cleared / 10 + 1)), fromThree.level());
		}
	}

	@Test
	void completingARowInTheTopRowSavesTheGame () {
		TetrisGame game = game(Tetromino.O, Tetromino.I);
		fillRowExcept(game, 0, 3, 4);
		for (int x = 3; x <= 4; x++) game.setBlock(x, 2, Tetromino.T);

		drop(game);

		assertFalse(game.isGameOver());
		assertEquals(1, game.rows());
	}

	@Test
	void stackInTheTopRowEndsTheGame () {
		TetrisGame game = game(Tetromino.O);
		game.setBlock(3, 2, Tetromino.T);

		drop(game);

		assertTrue(game.isGameOver());
		assertEquals(0, game.score());
	}

	@Test
	void pieceThatCannotAppearEndsTheGame () {
		TetrisGame game = game(Tetromino.I, Tetromino.T);
		// Under the spawn position of the T piece, but out of the way of the falling I piece.
		game.setBlock(4, 1, Tetromino.J);
		for (int i = 0; i < 10; i++) game.shift(TetrisGame.LEFT);

		drop(game);

		assertTrue(game.isGameOver());
	}

	@Test
	void nothingMovesAfterTheGameIsOver () {
		TetrisGame game = game(Tetromino.O);
		game.setBlock(3, 2, Tetromino.T);
		drop(game);
		Piece piece = game.piece();

		game.shift(TetrisGame.LEFT);
		game.rotate();
		game.tick(TetrisGame.LEFT, true);

		assertEquals(piece, game.piece());
	}

	@Test
	void showsTheNextPieceAndThenUsesIt () {
		TetrisGame game = game(Tetromino.O, Tetromino.T, Tetromino.S);
		assertEquals(Tetromino.T, game.next());

		drop(game);

		assertEquals(Tetromino.T, game.piece().shape());
		assertEquals(Tetromino.S, game.next());
	}

	@Test
	void randomPlayKeepsTheBoardConsistent () {
		for (int seed = 0; seed < 300; seed++) {
			Random random = new Random(seed);
			TetrisGame game = new TetrisGame(new Random(seed), 1 + seed % TetrisGame.MAX_LEVEL);
			while (!game.isGameOver()) {
				int rows = game.rows();
				int blocks = countBlocks(game);
				Piece piece = game.piece();
				int held = random.nextInt(3) - 1;
				switch (random.nextInt(8)) {
					case 0 -> game.rotate();
					case 1 -> game.shift(TetrisGame.LEFT);
					case 2 -> game.shift(TetrisGame.RIGHT);
					case 3 -> game.softDrop();
					default -> {}
				}
				game.tick(held, random.nextBoolean());

				int cleared = game.rows() - rows;
				assertTrue(cleared >= 0 && cleared <= 4);
				int added = countBlocks(game) - blocks + cleared * TetrisGame.WIDTH;
				assertTrue(added == 0 || added == 4, "seed " + seed + " added " + added + " after " + piece);
				if (!game.isGameOver()) {
					assertInside(game.piece());
					for (Cell cell : game.piece().cells()) assertNull(game.blockAt(cell.x(), cell.y()));
					for (int y = 0; y < TetrisGame.HEIGHT; y++) assertFalse(isFull(game, y));
					for (int x = 0; x < TetrisGame.WIDTH; x++) assertNull(game.blockAt(x, 0));
				}
			}
		}
	}

	/**
	 * Plays a bot that looks for good positions for a long time, so that many rows are cleared and the level reaches its
	 * maximum. The board has to stay consistent the whole time.
	 */
	@Test
	void longGameWithManyClearedRows () {
		TetrisGame game = new TetrisGame(new Random(7), 1);
		int placed = 0;
		while (!game.isGameOver() && placed < 3000) {
			int blocks = countBlocks(game);
			int rows = game.rows();
			playBestMove(game);
			placed++;
			assertEquals(blocks + 4 - (game.rows() - rows) * TetrisGame.WIDTH, countBlocks(game));
		}
		assertEquals(3000, placed);
		assertTrue(game.rows() > 1000);
		assertEquals(TetrisGame.MAX_LEVEL, game.level());
		assertEquals(3000 * 17 + game.rows() * 41, game.score());
	}

	/** Turns and moves the piece to the position that leaves the flattest stack with the fewest holes, then drops it. */
	private static void playBestMove (TetrisGame game) {
		Tetromino shape = game.piece().shape();
		int bestRotation = 0;
		int bestX = 0;
		double best = -Double.MAX_VALUE;
		for (int rotation = 0; rotation < Tetromino.ROTATIONS; rotation++) {
			for (int x = -2; x < TetrisGame.WIDTH; x++) {
				double value = rate(game, shape.cells(rotation), x);
				if (value > best) {
					best = value;
					bestRotation = rotation;
					bestX = x;
				}
			}
		}
		for (int i = 0; i < bestRotation; i++) game.rotate();
		while (game.piece().x() != bestX) {
			int before = game.piece().x();
			game.shift(before < bestX ? TetrisGame.RIGHT : TetrisGame.LEFT);
			if (game.piece().x() == before) break;
		}
		drop(game);
	}

	/** Higher is better. The weights are the ones of the well known El-Tetris player. */
	private static double rate (TetrisGame game, List<Cell> cells, int x) {
		boolean[][] filled = new boolean[TetrisGame.HEIGHT][TetrisGame.WIDTH];
		for (int row = 0; row < TetrisGame.HEIGHT; row++) {
			for (int column = 0; column < TetrisGame.WIDTH; column++) filled[row][column] = game.blockAt(column, row) != null;
		}
		// The same height as a new piece after it was turned.
		int y = Math.max(-1, -cells.stream().mapToInt(Cell::y).min().orElse(0));
		if (!isFree(filled, cells, x, y)) return -Double.MAX_VALUE;
		while (isFree(filled, cells, x, y + 1)) y++;
		double landingHeight = TetrisGame.HEIGHT - y - cells.stream().mapToInt(Cell::y).average().orElse(0);
		for (Cell cell : cells) filled[y + cell.y()][x + cell.x()] = true;

		int lines = 0;
		for (int row = 0; row < TetrisGame.HEIGHT; row++) {
			boolean full = true;
			for (boolean value : filled[row]) full &= value;
			if (!full) continue;
			lines++;
			for (int above = row; above > 0; above--) filled[above] = filled[above - 1];
			filled[0] = new boolean[TetrisGame.WIDTH];
		}

		int rowChanges = 0;
		for (boolean[] row : filled) {
			boolean previous = true;
			for (boolean value : row) {
				if (value != previous) rowChanges++;
				previous = value;
			}
			if (!previous) rowChanges++;
		}
		int columnChanges = 0;
		int holes = 0;
		int wells = 0;
		for (int column = 0; column < TetrisGame.WIDTH; column++) {
			boolean previous = false;
			boolean covered = false;
			int depth = 0;
			for (boolean[] row : filled) {
				boolean value = row[column];
				if (value != previous) columnChanges++;
				previous = value;
				covered |= value;
				if (!value && covered) holes++;
				boolean walled = (column == 0 || row[column - 1]) && (column == TetrisGame.WIDTH - 1 || row[column + 1]);
				depth = !value && walled ? depth + 1 : 0;
				wells += depth;
			}
			if (!previous) columnChanges++;
		}
		return -4.5 * landingHeight + 3.42 * lines - 3.22 * rowChanges - 9.35 * columnChanges - 7.9 * holes - 3.39 * wells;
	}

	private static boolean isFree (boolean[][] filled, List<Cell> cells, int x, int y) {
		for (Cell cell : cells) {
			int column = x + cell.x();
			int row = y + cell.y();
			if (column < 0 || column >= TetrisGame.WIDTH || row < 0 || row >= TetrisGame.HEIGHT || filled[row][column]) return false;
		}
		return true;
	}

	/** A game that hands out these pieces in order, repeating the last one. */
	private static TetrisGame game (Tetromino... shapes) {
		return new TetrisGame(script(shapes), 1);
	}

	private static RandomGenerator script (Tetromino... shapes) {
		Deque<Tetromino> queue = new ArrayDeque<>(List.of(shapes));
		return new RandomGenerator() {
			@Override
			public int nextInt (int bound) {
				return (queue.size() > 1 ? queue.poll() : queue.peek()).ordinal();
			}

			@Override
			public long nextLong () {
				throw new UnsupportedOperationException();
			}
		};
	}

	/** Holds the drop key until the current piece has landed. */
	private static void drop (TetrisGame game) {
		int blocks = countBlocks(game);
		int rows = game.rows();
		while (!game.isGameOver() && countBlocks(game) == blocks && game.rows() == rows) game.tick(0, true);
	}

	private static void clearFourRows (TetrisGame game) {
		game.rotate();
		for (int y = 14; y < TetrisGame.HEIGHT; y++) fillRowExcept(game, y, 4);
		drop(game);
	}

	private static void fillRowExcept (TetrisGame game, int y, int... gaps) {
		for (int x = 0; x < TetrisGame.WIDTH; x++) {
			boolean gap = false;
			for (int column : gaps) gap |= column == x;
			if (!gap) game.setBlock(x, y, Tetromino.J);
		}
	}

	private static int countBlocks (TetrisGame game) {
		int count = 0;
		for (int y = 0; y < TetrisGame.HEIGHT; y++) {
			for (int x = 0; x < TetrisGame.WIDTH; x++) {
				if (game.blockAt(x, y) != null) count++;
			}
		}
		return count;
	}

	private static boolean isFull (TetrisGame game, int y) {
		for (int x = 0; x < TetrisGame.WIDTH; x++) {
			if (game.blockAt(x, y) == null) return false;
		}
		return true;
	}

	private static void assertInside (Piece piece) {
		for (Cell cell : piece.cells()) {
			assertTrue(cell.x() >= 0 && cell.x() < TetrisGame.WIDTH && cell.y() >= 0 && cell.y() < TetrisGame.HEIGHT, piece.toString());
		}
	}
}
