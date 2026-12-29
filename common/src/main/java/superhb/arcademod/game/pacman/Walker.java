package superhb.arcademod.game.pacman;

/** Something that walks through the corridors of the maze. The position is the upper left corner of an 8x8 pixel square. */
abstract class Walker {
	/** Where a walker leaves the maze through the tunnel, and where it comes back on the other side. */
	private static final int LEFT_EXIT = 0;
	private static final int RIGHT_EXIT = (Maze.COLUMNS - 1) * Maze.TILE;
	private static final int LEFT_ENTRANCE = 5;
	private static final int RIGHT_ENTRANCE = RIGHT_EXIT - LEFT_ENTRANCE;

	private double x;
	private double y;
	private Direction direction;

	Walker (int x, int y, Direction direction) {
		place(x, y, direction);
	}

	final void place (int x, int y, Direction direction) {
		this.x = x;
		this.y = y;
		this.direction = direction;
	}

	/** Whether this walker may go to a neighbor of its tile. */
	abstract boolean canEnter (Tile tile, Direction direction);

	public final int x () {
		return (int)Math.floor(x);
	}

	public final int y () {
		return (int)Math.floor(y);
	}

	public final Direction direction () {
		return direction;
	}

	final void face (Direction direction) {
		this.direction = direction;
	}

	/** The tile that contains the center of the walker. */
	final Tile tile () {
		return new Tile((x() + Maze.TILE / 2) / Maze.TILE, (y() + Maze.TILE / 2) / Maze.TILE);
	}

	/** Between two tiles it is only possible to go on or to turn around. */
	final boolean canGo (Direction direction) {
		if (isOnTile()) return canEnter(tile().neighbor(direction), direction);
		return direction.isHorizontal() == (x() % Maze.TILE != 0);
	}

	private boolean isOnTile () {
		return x() % Maze.TILE == 0 && y() % Maze.TILE == 0;
	}

	/** Moves up to one pixel. Returns whether the walker arrived at the center of another tile. */
	final boolean advance (double distance) {
		if (direction == Direction.LEFT && x() <= LEFT_EXIT) x = RIGHT_ENTRANCE;
		if (direction == Direction.RIGHT && x() >= RIGHT_EXIT) x = LEFT_ENTRANCE;
		int oldX = x();
		int oldY = y();
		x += direction.dx * distance;
		y += direction.dy * distance;
		return (x() != oldX || y() != oldY) && isOnTile();
	}
}
