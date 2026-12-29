package superhb.arcademod.game.pacman;

/** Walls and food of one level. */
public final class Maze {
	public static final int COLUMNS = 28;
	public static final int ROWS = 31;
	/** Width and height of a tile in pixels. */
	public static final int TILE = 8;

	/** # wall, - ghost house, . dot, o energizer */
	private static final String[] LAYOUT = {
			"############################",
			"#............##............#",
			"#.####.#####.##.#####.####.#",
			"#o####.#####.##.#####.####o#",
			"#.####.#####.##.#####.####.#",
			"#..........................#",
			"#.####.##.########.##.####.#",
			"#.####.##.########.##.####.#",
			"#......##....##....##......#",
			"######.##### ## #####.######",
			"######.##### ## #####.######",
			"######.##          ##.######",
			"######.## ###--### ##.######",
			"######.## #------# ##.######",
			"      .   #------#   .      ",
			"######.## #------# ##.######",
			"######.## ######## ##.######",
			"######.##          ##.######",
			"######.## ######## ##.######",
			"######.## ######## ##.######",
			"#............##............#",
			"#.####.#####.##.#####.####.#",
			"#.####.#####.##.#####.####.#",
			"#o..##.......  .......##..o#",
			"###.##.##.########.##.##.###",
			"###.##.##.########.##.##.###",
			"#......##....##....##......#",
			"#.##########.##.##########.#",
			"#.##########.##.##########.#",
			"#..........................#",
			"############################"
	};

	private static final int TUNNEL_ROW = 14;
	private static final int TUNNEL_LENGTH = 6;

	/** The corridor where Pac-Man starts. Ghosts that come from below do not turn into it. */
	private static final int QUIET_ROW = 23;
	private static final int QUIET_FIRST_COLUMN = 10;
	private static final int QUIET_LAST_COLUMN = 17;

	private final Food[][] food = new Food[ROWS][COLUMNS];
	private int foodLeft;
	private int foodEaten;

	Maze () {
		for (int row = 0; row < ROWS; row++) {
			for (int column = 0; column < COLUMNS; column++) {
				food[row][column] = switch (LAYOUT[row].charAt(column)) {
					case '.' -> Food.DOT;
					case 'o' -> Food.ENERGIZER;
					default -> Food.NONE;
				};
				if (food[row][column] != Food.NONE) foodLeft++;
			}
		}
	}

	static boolean isWall (Tile tile) {
		return symbol(tile) == '#';
	}

	static boolean isGhostHouse (Tile tile) {
		return symbol(tile) == '-';
	}

	static boolean isTunnel (Tile tile) {
		return tile.row() == TUNNEL_ROW && (tile.column() < TUNNEL_LENGTH || tile.column() >= COLUMNS - TUNNEL_LENGTH);
	}

	static boolean isQuiet (Tile tile) {
		return tile.row() == QUIET_ROW && tile.column() >= QUIET_FIRST_COLUMN && tile.column() <= QUIET_LAST_COLUMN;
	}

	/** The tunnel connects the left side of the maze with the right side. */
	private static char symbol (Tile tile) {
		return LAYOUT[tile.row()].charAt(Math.floorMod(tile.column(), COLUMNS));
	}

	public Food food (int column, int row) {
		return food[row][column];
	}

	/** Takes the food off a tile and returns what it was. */
	Food eat (Tile tile) {
		Food eaten = food[tile.row()][tile.column()];
		if (eaten != Food.NONE) {
			food[tile.row()][tile.column()] = Food.NONE;
			foodLeft--;
			foodEaten++;
		}
		return eaten;
	}

	int foodLeft () {
		return foodLeft;
	}

	int foodEaten () {
		return foodEaten;
	}

	public enum Food { NONE, DOT, ENERGIZER }
}
