package superhb.arcademod.game.pacman;

/**
 * Everything that changes from level to level.
 *
 * @param number        starts at 1
 * @param frightSeconds how long ghosts are frightened, 0 if they only turn around
 * @param idleSeconds   time without eating after which the next ghost leaves the house
 */
record Level(int number, Fruit fruit, Speeds speeds, int frightSeconds, int idleSeconds) {
	private static final int TICKS_PER_SECOND = 20;
	private static final int[] FRIGHT_SECONDS = { 6, 5, 4, 3, 2, 5, 2, 2, 1, 5, 2, 1, 1, 3, 1, 1, 0, 1 };

	static Level of (int number) {
		int fruit = number < 3 ? number - 1 : Math.min((number + 1) / 2, Fruit.values().length - 1);
		int frightSeconds = number <= FRIGHT_SECONDS.length ? FRIGHT_SECONDS[number - 1] : 0;
		return new Level(number, Fruit.values()[fruit], Speeds.of(number), frightSeconds, number < 5 ? 4 : 3);
	}

	int idleTicks () {
		return idleSeconds * TICKS_PER_SECOND;
	}

	int frightTicks () {
		return frightSeconds == 0 ? 0 : (frightSeconds - 1) * TICKS_PER_SECOND + flashes() * flashTicks();
	}

	/** Whether frightened ghosts flash white to warn that they will be dangerous again soon. */
	boolean isFlashing (int frightTicksLeft) {
		if (frightTicksLeft == 0) return false;
		int flashing = flashes() * flashTicks() - frightTicksLeft;
		return flashing >= 0 && flashing / flashTicks() % 2 == 1;
	}

	/** Number of color changes in the last second. */
	private int flashes () {
		return frightSeconds > 1 ? 5 : 3;
	}

	private int flashTicks () {
		return TICKS_PER_SECOND / flashes();
	}

	/**
	 * Speeds in pixels per step. They are at most one pixel, so nobody can skip a tile.
	 *
	 * @param pacManFright speed of Pac-Man while ghosts are frightened
	 */
	record Speeds(double pacMan, double pacManEating, double pacManFright, double pacManFrightEating, double ghost, double ghostTunnel, double ghostFright) {
		private static final Speeds FIRST = new Speeds(0.8, 0.71, 0.9, 0.79, 0.75, 0.4, 0.5);
		private static final Speeds EARLY = new Speeds(0.9, 0.79, 0.95, 0.83, 0.85, 0.45, 0.55);
		private static final Speeds FAST = new Speeds(1, 0.87, 1, 0.87, 0.95, 0.5, 0.6);
		/** Pac-Man gets slower again, the ghosts do not. */
		private static final Speeds LATE = new Speeds(0.9, 0.79, 0.9, 0.79, 0.95, 0.5, 0.6);

		private static Speeds of (int level) {
			if (level == 1) return FIRST;
			if (level <= 4) return EARLY;
			return level <= 20 ? FAST : LATE;
		}

		double pacMan (boolean fright, boolean eating) {
			if (fright) return eating ? pacManFrightEating : pacManFright;
			return eating ? pacManEating : pacMan;
		}
	}
}
