package superhb.arcademod.game.tetris;

import java.util.Arrays;
import java.util.List;

/** The seven pieces and their four rotations. Cells are relative to the upper left corner of the piece. */
public enum Tetromino {
	I(
			new int[] { 0, 1, 1, 1, 2, 1, 3, 1 },
			new int[] { 1, 0, 1, 1, 1, 2, 1, 3 },
			new int[] { 0, 1, 1, 1, 2, 1, 3, 1 },
			new int[] { 1, 0, 1, 1, 1, 2, 1, 3 }),
	J(
			new int[] { 0, 1, 1, 1, 2, 1, 2, 2 },
			new int[] { 1, 0, 1, 1, 1, 2, 0, 2 },
			new int[] { 0, 1, 1, 1, 2, 1, 0, 0 },
			new int[] { 1, 0, 1, 1, 1, 2, 2, 0 }),
	L(
			new int[] { 0, 1, 1, 1, 2, 1, 0, 2 },
			new int[] { 1, 0, 1, 1, 1, 2, 0, 0 },
			new int[] { 0, 1, 1, 1, 2, 1, 2, 0 },
			new int[] { 1, 0, 1, 1, 1, 2, 2, 2 }),
	S(
			new int[] { 1, 1, 2, 1, 0, 2, 1, 2 },
			new int[] { 0, 1, 0, 2, 1, 2, 1, 3 },
			new int[] { 1, 1, 2, 1, 0, 2, 1, 2 },
			new int[] { 0, 1, 0, 2, 1, 2, 1, 3 }),
	Z(
			new int[] { 0, 1, 1, 1, 1, 2, 2, 2 },
			new int[] { 1, 1, 0, 2, 1, 2, 0, 3 },
			new int[] { 0, 1, 1, 1, 1, 2, 2, 2 },
			new int[] { 1, 1, 0, 2, 1, 2, 0, 3 }),
	O(
			new int[] { 0, 1, 0, 2, 1, 1, 1, 2 },
			new int[] { 0, 1, 0, 2, 1, 1, 1, 2 },
			new int[] { 0, 1, 0, 2, 1, 1, 1, 2 },
			new int[] { 0, 1, 0, 2, 1, 1, 1, 2 }),
	T(
			new int[] { 0, 1, 1, 1, 2, 1, 1, 2 },
			new int[] { 1, 0, 1, 1, 2, 1, 1, 2 },
			new int[] { 1, 0, 0, 1, 1, 1, 2, 1 },
			new int[] { 1, 0, 0, 1, 1, 1, 1, 2 });

	public static final int ROTATIONS = 4;

	private final List<List<Cell>> rotations;

	Tetromino (int[]... coordinates) {
		rotations = Arrays.stream(coordinates).map(Tetromino::toCells).toList();
	}

	private static List<Cell> toCells (int[] coordinates) {
		return List.of(
				new Cell(coordinates[0], coordinates[1]),
				new Cell(coordinates[2], coordinates[3]),
				new Cell(coordinates[4], coordinates[5]),
				new Cell(coordinates[6], coordinates[7]));
	}

	public List<Cell> cells (int rotation) {
		return rotations.get(rotation);
	}

	public record Cell(int x, int y) {}
}
