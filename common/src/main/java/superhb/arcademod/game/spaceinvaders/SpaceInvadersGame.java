package superhb.arcademod.game.spaceinvaders;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import java.util.random.RandomGenerator;
import org.jetbrains.annotations.Nullable;
import superhb.arcademod.game.spaceinvaders.Formation.Invader;

/**
 * Rules of Space Invaders. The player moves a tank at the bottom and shoots the invaders before one of their bombs hits
 * the tank or they land. Positions are pixels on a board that is 224 wide and 248 high.
 */
public final class SpaceInvadersGame {
	/** Ticks before the invaders attack at the start of a wave and after the tank was hit. */
	static final int READY_TICKS = 35;
	static final int EXPLOSION_TICKS = 44;
	static final int CLEARED_TICKS = 60;

	static final int START_LIVES = 3;
	static final int INVADER_SCORE = 10;
	static final int SHIP_SCORE = 50;
	/** Points between two mystery ships. */
	static final int SHIP_INTERVAL = 100;
	private static final int SCORE_PER_TICKET = 200;

	public static final int TANK_Y = 232;
	static final int TANK_START_X = 108;
	static final int TANK_MIN_X = 8;
	static final int TANK_MAX_X = 208;

	private static final int SHOT_SPEED = 5;
	private static final int BOMB_SPEED = 4;
	private static final int BOMB_GROUND_Y = 224;
	private static final int MAX_BOMBS = 8;

	public static final int SHIP_Y = 32;
	static final int SHIP_START_X = 204;
	private static final int SHIP_END_X = 8;
	private static final int SHIP_SPEED = 2;

	/** Two things touch if they are at most this far apart in both directions. */
	private static final int TOUCH_DISTANCE = 7;

	private final RandomGenerator random;
	private final Consumer<Event> listener;

	private Phase phase = Phase.READY;
	private int phaseTicks;
	private int level;
	private int score;
	private int lives = START_LIVES;
	private int lastShipScore;

	private Formation formation = new Formation();
	private double tankX = TANK_START_X;
	private boolean firstTickAfterReplacement;
	@Nullable
	private Shot shot;
	private final List<Bomb> bombs = new ArrayList<>();
	@Nullable
	private MysteryShip ship;

	/** @param listener is told about everything that makes a sound */
	public SpaceInvadersGame (RandomGenerator random, Consumer<Event> listener) {
		this(random, listener, 1);
	}

	SpaceInvadersGame (RandomGenerator random, Consumer<Event> listener, int level) {
		this.random = random;
		this.listener = listener;
		this.level = level;
	}

	/** Shoots, unless the last shot is still in the air or the tank is destroyed. */
	public void fire () {
		if (shot != null || phase == Phase.EXPLODING || phase == Phase.GAME_OVER) return;
		shot = new Shot(tankX(), TANK_Y);
		listener.accept(Event.SHOT_FIRED);
	}

	public void tick (Steering steering) {
		phaseTicks++;
		switch (phase) {
			case READY -> {
				if (phaseTicks >= READY_TICKS) enter(Phase.PLAYING);
			}
			case PLAYING -> play(steering);
			case EXPLODING -> {
				moveFlyingObjects();
				if (phaseTicks >= EXPLOSION_TICKS) replaceTank();
			}
			case CLEARED -> {
				moveFlyingObjects();
				if (phaseTicks >= CLEARED_TICKS) startNextWave();
			}
			case GAME_OVER -> {}
		}
	}

	private void enter (Phase next) {
		phase = next;
		phaseTicks = 0;
	}

	private void play (Steering steering) {
		tankX = Math.clamp(tankX + steering.direction * tankSpeed(), TANK_MIN_X, TANK_MAX_X);
		boolean landed = formation.advance(invaderSpeed());
		moveFlyingObjects();
		if (firstTickAfterReplacement) {
			// The countdown cleared old bombs, but a new one can hit before the tank can dodge.
			bombs.removeIf(this::hitsTank);
			firstTickAfterReplacement = false;
		}

		if (landed) {
			lives = 0;
			destroyTank();
		} else if (bombs.stream().anyMatch(this::hitsTank)) {
			destroyTank();
		} else if (formation.isEmpty()) {
			clearWave();
		}
	}

	private void moveFlyingObjects () {
		dropBombs();
		if (shot != null) shot = shot.y <= SHIP_Y ? null : new Shot(shot.x, shot.y - SHOT_SPEED);
		bombs.removeIf(bomb -> bomb.y >= BOMB_GROUND_Y);
		bombs.replaceAll(Bomb::fall);
		moveShip();
		checkShot();
	}

	/** Higher levels have more bombs in the air. The fewer invaders are left, the longer it takes until one drops a bomb. */
	private void dropBombs () {
		for (int attempt = 0; attempt < level && bombs.size() < Math.min(level, MAX_BOMBS); attempt++) {
			Invader invader = formation.find(random.nextInt(Formation.ROWS * Formation.COLUMNS));
			if (invader != null) bombs.add(new Bomb(formation.x(invader), formation.y(invader), invader.row(), false));
		}
	}

	private void moveShip () {
		if (score >= lastShipScore + SHIP_INTERVAL) {
			lastShipScore = score;
			if (ship == null) ship = new MysteryShip(SHIP_START_X, random.nextInt(256), random.nextInt(256), false);
		}
		if (ship != null) ship = ship.x <= SHIP_END_X ? null : ship.fly();
	}

	private void checkShot () {
		if (shot == null) return;
		if (formation.destroyAt(shot.x, shot.y)) {
			score += INVADER_SCORE;
		} else if (ship != null && touches(shot.x, shot.y, ship.x, SHIP_Y)) {
			score += SHIP_SCORE;
			ship = null;
		} else {
			return;
		}
		shot = null;
		listener.accept(Event.TARGET_DESTROYED);
	}

	/** A bomb reaches further down than its position, so it hits the tank a bit earlier. */
	private boolean hitsTank (Bomb bomb) {
		return Math.abs(bomb.x - tankX()) <= TOUCH_DISTANCE && bomb.y + TOUCH_DISTANCE >= TANK_Y - TOUCH_DISTANCE;
	}

	static boolean touches (int x1, int y1, int x2, int y2) {
		return Math.abs(x1 - x2) <= TOUCH_DISTANCE && Math.abs(y1 - y2) <= TOUCH_DISTANCE;
	}

	private void destroyTank () {
		enter(Phase.EXPLODING);
		listener.accept(Event.TANK_DESTROYED);
	}

	private void replaceTank () {
		if (lives == 0) {
			enter(Phase.GAME_OVER);
			return;
		}
		lives--;
		tankX = TANK_START_X;
		// The new tank cannot dodge during the countdown, so it must not start below a bomb.
		bombs.clear();
		// The last shot of the old tank may have hit the last invader.
		if (formation.isEmpty()) clearWave();
		else {
			firstTickAfterReplacement = true;
			enter(Phase.READY);
		}
	}

	private void clearWave () {
		// The tank stands still until the next wave and could not dodge.
		bombs.clear();
		enter(Phase.CLEARED);
	}

	private void startNextWave () {
		level++;
		formation = new Formation();
		enter(Phase.READY);
	}

	private double tankSpeed () {
		return level >= 4 && level < 20 ? 3 : 2.7;
	}

	private double invaderSpeed () {
		if (level <= 2) return 0.75;
		return level <= 4 ? 1 : 2;
	}

	public Phase phase () {
		return phase;
	}

	/** Ticks since the current phase started. */
	public int phaseTicks () {
		return phaseTicks;
	}

	public int level () {
		return level;
	}

	public int score () {
		return score;
	}

	/** One ticket for every 200 points. */
	public int tickets () {
		return score / SCORE_PER_TICKET;
	}

	/** Number of spare tanks. */
	public int lives () {
		return lives;
	}

	public Formation formation () {
		return formation;
	}

	public int tankX () {
		return (int)tankX;
	}

	@Nullable
	public Shot shot () {
		return shot;
	}

	public List<Bomb> bombs () {
		return Collections.unmodifiableList(bombs);
	}

	@Nullable
	public MysteryShip ship () {
		return ship;
	}

	public enum Phase {
		/** Short break before the invaders attack. */
		READY,
		PLAYING,
		/** The tank was hit. */
		EXPLODING,
		/** All invaders of the wave are dead. */
		CLEARED,
		GAME_OVER
	}

	public enum Event { SHOT_FIRED, TARGET_DESTROYED, TANK_DESTROYED }

	public enum Steering {
		LEFT(-1), NONE(0), RIGHT(1);

		private final int direction;

		Steering (int direction) {
			this.direction = direction;
		}
	}

	public record Shot(int x, int y) {}

	/**
	 * @param row       row of the invader that dropped it
	 * @param alternate which of its two pictures it shows, changes every tick
	 */
	public record Bomb(int x, int y, int row, boolean alternate) {
		private Bomb fall () {
			return new Bomb(x, y + BOMB_SPEED, row, !alternate);
		}
	}

	/**
	 * Flies across the top of the board from right to left. Every ship has a random color.
	 *
	 * @param green  green part of its color, from 0 to 255
	 * @param blue   blue part of its color, from 0 to 255
	 * @param bright whether it is lit up, changes every tick
	 */
	public record MysteryShip(int x, int green, int blue, boolean bright) {
		private MysteryShip fly () {
			return new MysteryShip(x - SHIP_SPEED, green, blue, !bright);
		}
	}
}
