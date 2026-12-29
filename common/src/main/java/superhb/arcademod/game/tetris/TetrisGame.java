package superhb.arcademod.game.tetris;

import java.util.List;
import java.util.random.RandomGenerator;
import superhb.arcademod.game.tetris.Tetromino.Cell;

/** Rules of Tetris. Pieces fall into the board, full rows disappear, and the stack must not reach the top row. */
public final class TetrisGame {
	public static final int WIDTH = 10;
	public static final int HEIGHT = 18;
	public static final int MIN_LEVEL = 1;
	public static final int MAX_LEVEL = 10;

	public static final int LEFT = -1;
	public static final int RIGHT = 1;

	private static final int ROWS_PER_LEVEL = 10;
	private static final int PIECE_POINTS = 17;
	private static final int ROW_POINTS = 41;
	/** Ticks a piece needs to fall one row, starting with level 1. */
	private static final int[] FALL_TICKS = { 10, 10, 9, 8, 7, 6, 5, 4, 3, 2 };
	private static final int SOFT_DROP_TICKS = 1;
	/** A held key starts repeating after this long, so a short tap moves exactly one column. */
	private static final int REPEAT_DELAY = 4;
	private static final int REPEAT_TICKS = 2;
	private static final int SPAWN_X = 3;
	/** The upper line of a spawning piece is empty, so it starts above the board to appear in the top row. */
	private static final int SPAWN_Y = -1;

	private final RandomGenerator random;
	private final int startLevel;
	/** Indexed by row, then column. Empty cells are null. */
	private final Tetromino[][] board = new Tetromino[HEIGHT][WIDTH];
	private Piece piece;
	private Tetromino next;
	private int rows;
	private int score;
	private int fallTimer;
	private int repeatTimer;
	/** Remembers a tap of the soft drop key that is shorter than a tick. */
	private boolean softDropTapped;
	private boolean gameOver;

	public TetrisGame (RandomGenerator random, int startLevel) {
		this.random = random;
		this.startLevel = startLevel;
		next = randomShape();
		spawn();
	}

	/** Moves the piece one column when a key is pressed. Keeping the key held repeats this in {@link #tick}. */
	public void shift (int direction) {
		repeatTimer = REPEAT_DELAY;
		move(direction);
	}

	/** Turns the piece clockwise, if there is room for it. */
	public void rotate () {
		if (gameOver) return;
		int rotation = (piece.rotation + 1) % Tetromino.ROTATIONS;
		int highest = piece.shape.cells(rotation).stream().mapToInt(Cell::y).min().orElse(0);
		// A piece that just appeared has no room above it, so it is pushed down instead.
		Piece turned = new Piece(piece.shape, rotation, piece.x, Math.max(piece.y, -highest));
		if (fits(turned)) piece = turned;
	}

	/** Makes sure that the next tick drops the piece, even if the key is already released by then. */
	public void softDrop () {
		softDropTapped = true;
	}

	/**
	 * Advances the game by one tick.
	 *
	 * @param held     {@link #LEFT} or {@link #RIGHT} while that key is held, otherwise 0
	 * @param dropHeld whether the soft drop key is held
	 */
	public void tick (int held, boolean dropHeld) {
		if (gameOver) return;
		boolean softDrop = dropHeld || softDropTapped;
		softDropTapped = false;

		if (held != 0 && --repeatTimer <= 0) {
			repeatTimer = REPEAT_TICKS;
			move(held);
		}

		int interval = softDrop ? SOFT_DROP_TICKS : FALL_TICKS[level() - MIN_LEVEL];
		if (++fallTimer < interval) return;
		fallTimer = 0;
		Piece fallen = new Piece(piece.shape, piece.rotation, piece.x, piece.y + 1);
		if (fits(fallen)) piece = fallen;
		else place();
	}

	private void move (int direction) {
		if (gameOver) return;
		Piece moved = new Piece(piece.shape, piece.rotation, piece.x + direction, piece.y);
		if (fits(moved)) piece = moved;
	}

	private boolean fits (Piece candidate) {
		for (Cell cell : candidate.cells()) {
			if (cell.x() < 0 || cell.x() >= WIDTH || cell.y() < 0 || cell.y() >= HEIGHT) return false;
			if (board[cell.y()][cell.x()] != null) return false;
		}
		return true;
	}

	private void place () {
		for (Cell cell : piece.cells()) board[cell.y()][cell.x()] = piece.shape;
		clearFullRows();
		// Checked after clearing, so a piece that reaches the top can still save the game by completing rows.
		if (!isEmptyRow(0)) {
			gameOver = true;
			return;
		}
		score += PIECE_POINTS;
		spawn();
	}

	private void clearFullRows () {
		for (int y = 0; y < HEIGHT; y++) {
			if (!isFullRow(y)) continue;
			for (int above = y; above > 0; above--) board[above] = board[above - 1];
			board[0] = new Tetromino[WIDTH];
			rows++;
			score += ROW_POINTS;
		}
	}

	private boolean isFullRow (int y) {
		for (Tetromino cell : board[y]) {
			if (cell == null) return false;
		}
		return true;
	}

	private boolean isEmptyRow (int y) {
		for (Tetromino cell : board[y]) {
			if (cell != null) return false;
		}
		return true;
	}

	private void spawn () {
		piece = new Piece(next, 0, SPAWN_X, SPAWN_Y);
		next = randomShape();
		fallTimer = 0;
		if (!fits(piece)) gameOver = true;
	}

	private Tetromino randomShape () {
		return Tetromino.values()[random.nextInt(Tetromino.values().length)];
	}

	/** Puts a block on the board, to set up situations in tests. */
	void setBlock (int x, int y, Tetromino shape) {
		board[y][x] = shape;
	}

	/** The piece at this position of the board, or null if it is empty. The falling piece is not part of the board. */
	public Tetromino blockAt (int x, int y) {
		return board[y][x];
	}

	public Piece piece () {
		return piece;
	}

	public Tetromino next () {
		return next;
	}

	/** Goes up every ten rows once those reach the level the player started at. */
	public int level () {
		return Math.max(startLevel, Math.min(MAX_LEVEL, rows / ROWS_PER_LEVEL + MIN_LEVEL));
	}

	public int rows () {
		return rows;
	}

	public int score () {
		return score;
	}

	/** One ticket for every cleared row. */
	public int tickets () {
		return rows;
	}

	public boolean isGameOver () {
		return gameOver;
	}

	/** The falling piece. {@code x} and {@code y} are the upper left corner of its shape on the board. */
	public record Piece(Tetromino shape, int rotation, int x, int y) {
		/** Positions of its four blocks on the board. */
		public List<Cell> cells () {
			return shape.cells(rotation).stream().map(cell -> new Cell(x + cell.x(), y + cell.y())).toList();
		}
	}
}
