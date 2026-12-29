package superhb.arcademod.game.pacman;

public final class PacMan extends Walker {
	private static final int START_X = 108;
	private static final int START_Y = 184;

	/** The direction the player asked for. It stays until it is possible to turn. */
	private Direction desired = Direction.LEFT;
	private boolean moving = true;
	private boolean mouthOpen;

	PacMan () {
		super(START_X, START_Y, Direction.LEFT);
	}

	void turn (Direction desired) {
		this.desired = desired;
	}

	/** Returns whether Pac-Man arrived at another tile. */
	boolean step (double speed) {
		if (canGo(desired)) face(desired);
		moving = canGo(direction());
		if (!moving || !advance(speed)) return false;
		mouthOpen = !mouthOpen;
		return true;
	}

	@Override
	boolean canEnter (Tile tile, Direction direction) {
		return !Maze.isWall(tile) && !Maze.isGhostHouse(tile);
	}

	/** False while a wall blocks the way. */
	boolean isMoving () {
		return moving;
	}

	public boolean isMouthOpen () {
		return moving && mouthOpen;
	}
}
