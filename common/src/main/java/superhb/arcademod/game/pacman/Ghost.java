package superhb.arcademod.game.pacman;

import java.util.random.RandomGenerator;

public final class Ghost extends Walker {
	private static final int STEPS = 3;
	private static final int EYES_STEPS = 6;
	private static final double EYES_SPEED = 1;

	/** Ghosts move up and down in the house, then leave it through the door in the middle. */
	private static final double HOUSE_SPEED = 0.5;
	private static final int HOUSE_TOP = 108;
	private static final int HOUSE_BOTTOM = 116;
	private static final int DOOR_X = 108;
	private static final int OUTSIDE_Y = 88;
	/** Where eyes turn into a ghost again. */
	private static final Tile HOME = new Tile(13, 15);

	/** Clyde goes away when he is closer to Pac-Man than this many tiles. */
	private static final int CLYDE_DISTANCE = 8;

	private enum State { WAITING, LEAVING, ROAMING, EYES }

	private final Name name;
	private State state;
	private boolean frightened;
	/** Food eaten while this ghost was the next one to leave the house. */
	private int foodCount;

	Ghost (Name name) {
		super(name.startX, name.startY, name == Name.BLINKY ? Direction.LEFT : Direction.UP);
		this.name = name;
		state = name == Name.BLINKY ? State.ROAMING : State.WAITING;
	}

	/** Eyes are faster than ghosts. */
	int stepsPerTick () {
		return isEyes() ? EYES_STEPS : STEPS;
	}

	void step (Level.Speeds speeds, boolean scatter, PacMan pacMan, RandomGenerator random) {
		switch (state) {
			case WAITING -> {
				advance(HOUSE_SPEED);
				if (y() <= HOUSE_TOP) face(Direction.DOWN);
				if (y() >= HOUSE_BOTTOM) face(Direction.UP);
			}
			case LEAVING -> {
				if (x() == DOOR_X) face(Direction.UP);
				else face(x() < DOOR_X ? Direction.RIGHT : Direction.LEFT);
				advance(HOUSE_SPEED);
				if (y() == OUTSIDE_Y) {
					state = State.ROAMING;
					face(name.exit);
				}
			}
			case ROAMING -> {
				if (advance(speed(speeds))) face(chooseWay(frightened ? randomTile(random) : target(scatter, pacMan)));
			}
			case EYES -> {
				if (!advance(EYES_SPEED)) return;
				if (tile().equals(HOME)) state = State.LEAVING;
				else face(chooseWay(HOME));
			}
		}
	}

	private double speed (Level.Speeds speeds) {
		if (Maze.isTunnel(tile())) return speeds.ghostTunnel();
		return frightened ? speeds.ghostFright() : speeds.ghost();
	}

	/** Takes the way that is closest to the target. Ghosts never turn around on their own. */
	private Direction chooseWay (Tile target) {
		Direction best = direction();
		int shortest = canGo(best) ? tile().neighbor(best).distanceSquared(target) : Integer.MAX_VALUE;
		for (Direction way : Direction.values()) {
			if (way == direction().opposite() || !canGo(way)) continue;
			int distance = tile().neighbor(way).distanceSquared(target);
			if (distance < shortest) {
				shortest = distance;
				best = way;
			}
		}
		return best;
	}

	@Override
	boolean canEnter (Tile tile, Direction direction) {
		if (Maze.isWall(tile)) return false;
		if (Maze.isGhostHouse(tile)) return isEyes();
		return direction() != Direction.UP || direction == Direction.UP || !Maze.isQuiet(tile);
	}

	Tile target (boolean scatter, PacMan pacMan) {
		if (scatter) return name.corner;
		Tile tile = pacMan.tile();
		return switch (name) {
			case BLINKY -> tile;
			case PINKY -> {
				if (!pacMan.isMoving()) yield tile;
				yield switch (pacMan.direction()) {
					case LEFT -> tile.offset(-4, 0);
					case RIGHT -> tile.offset(4, 0);
					case UP -> tile.offset(-4, -4);
					case DOWN -> tile.offset(0, 4);
				};
			}
			case INKY -> {
				if (!pacMan.isMoving()) yield tile;
				yield switch (pacMan.direction()) {
					case LEFT -> tile.offset(-3, 1);
					case RIGHT -> tile.offset(3, -1);
					case UP -> tile.offset(-1, -7);
					case DOWN -> tile.offset(-4, 2);
				};
			}
			case CLYDE -> tile().distanceSquared(tile) <= CLYDE_DISTANCE * CLYDE_DISTANCE ? name.corner : tile;
		};
	}

	private static Tile randomTile (RandomGenerator random) {
		return new Tile(random.nextInt(Maze.COLUMNS), random.nextInt(Maze.ROWS));
	}

	/** Reacts to an energizer. In later levels ghosts only turn around. */
	void scare (boolean frightens) {
		if (isEyes()) return;
		frightened = frightens;
		if (state == State.ROAMING && canGo(direction().opposite())) face(direction().opposite());
	}

	void calmDown () {
		frightened = false;
	}

	/** Only the eyes are left. The face stays frightened until {@link #calmDown}. */
	void die () {
		state = State.EYES;
	}

	boolean isWaiting () {
		return state == State.WAITING;
	}

	void countFood () {
		foodCount++;
	}

	int foodCount () {
		return foodCount;
	}

	void leaveHouse () {
		state = State.LEAVING;
	}

	/** Whether Pac-Man and the ghost do something to each other when they meet. */
	boolean isTouchable () {
		return state == State.ROAMING;
	}

	public Name name () {
		return name;
	}

	public boolean isFrightened () {
		return frightened;
	}

	public boolean isEyes () {
		return state == State.EYES;
	}

	/** In the order in which they leave the house. */
	public enum Name {
		BLINKY(108, 88, Direction.RIGHT, new Tile(23, 0), 0),
		PINKY(108, 112, Direction.LEFT, new Tile(4, 0), 7),
		INKY(92, 112, Direction.RIGHT, new Tile(27, 30), 17, 30),
		CLYDE(124, 112, Direction.LEFT, new Tile(0, 30), 32, 60, 50);

		private final int startX;
		private final int startY;
		/** Direction after leaving the house. */
		private final Direction exit;
		/** Target while ghosts do not chase Pac-Man. */
		private final Tile corner;
		private final int foodLimitAfterDeath;
		/** For the first levels, 0 in all others. */
		private final int[] foodLimits;

		Name (int startX, int startY, Direction exit, Tile corner, int foodLimitAfterDeath, int... foodLimits) {
			this.startX = startX;
			this.startY = startY;
			this.exit = exit;
			this.corner = corner;
			this.foodLimitAfterDeath = foodLimitAfterDeath;
			this.foodLimits = foodLimits;
		}

		/** Food that Pac-Man eats in this level before the ghost leaves the house, counted from when it is the next one. */
		int foodLimit (int level) {
			return level <= foodLimits.length ? foodLimits[level - 1] : 0;
		}

		/** Food that Pac-Man eats after he lost a life before the ghost leaves the house. */
		int foodLimitAfterDeath () {
			return foodLimitAfterDeath;
		}
	}
}
