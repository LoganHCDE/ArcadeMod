package superhb.arcademod.game.pacman;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.random.RandomGenerator;
import superhb.arcademod.game.pacman.Maze.Food;

/** Rules of Pac-Man. He eats all the dots of a maze while four ghosts chase him. */
public final class PacManGame {
	private static final int TICKS_PER_SECOND = 20;
	private static final int POINTS_PER_TICKET = 200;

	/** Pac-Man and the ghosts move in several small steps per tick. */
	private static final int STEPS = 3;

	private static final int READY_TICKS = 80;
	private static final int GHOST_EATEN_TICKS = 18;
	private static final int DEATH_TICKS = 44;
	private static final int DEATH_TICKS_PER_FRAME = 2;
	private static final int LEVEL_COMPLETE_TICKS = 60;
	private static final int MAZE_FLASH_START = 40;
	private static final int MAZE_FLASH_TICKS = 5;
	private static final int ENERGIZER_BLINK_TICKS = 10;
	private static final int GHOST_TICKS_PER_FRAME = 4;

	private static final int SPARE_LIVES = 3;
	private static final int DOT_POINTS = 10;
	private static final int ENERGIZER_POINTS = 50;
	/** Doubled for each further ghost that is eaten with the same energizer. */
	private static final int GHOST_POINTS = 200;

	private static final int FIRST_FRUIT = 70;
	private static final int SECOND_FRUIT = 170;
	private static final int FRUIT_TICKS = 180;
	private static final int FRUIT_EXTRA_TICKS = 20;
	/** Where Pac-Man has to be to eat the fruit. */
	private static final int FRUIT_X = 104;
	private static final int FRUIT_Y = 136;
	private static final int FRUIT_REACH = 2;

	/** In the first level ghosts go to their corners, then chase Pac-Man, and so on. After that they always chase him. */
	private static final int[] WAVE_SECONDS = { 7, 20, 7, 20, 5, 20, 5 };

	public enum Phase { READY, PLAYING, GHOST_EATEN, DYING, LEVEL_COMPLETE, GAME_OVER }

	/** Things that make a sound. */
	public enum Event { DOT_EATEN, FRUIT_EATEN, GHOST_EATEN, DIED }

	/** The sound that repeats in the background. */
	public enum Background { SILENCE, SIREN, FRIGHT, EYES }

	private final RandomGenerator random;
	private final Set<Event> events = EnumSet.noneOf(Event.class);
	private final List<Ghost> ghosts = new ArrayList<>();
	private PacMan pacMan;
	private Maze maze;
	private Level level;
	private Phase phase;
	private int phaseTicks;
	private int animationTicks;
	/** Decides whether ghosts go to their corners. Starts again with each life. */
	private int waveTicks;
	private int frightTicksLeft;
	private int fruitTicksLeft;
	private int idleTicks;
	private int ghostsEaten;
	/** After Pac-Man lost a life in a level, ghosts leave the house by a shared count of food instead of their own. */
	private boolean diedInLevel;
	private int foodSinceDeath;
	private int score;
	private int lives = SPARE_LIVES;

	public PacManGame (RandomGenerator random) {
		this(random, 1);
	}

	PacManGame (RandomGenerator random, int level) {
		this.random = random;
		startLevel(level);
	}

	private void startLevel (int number) {
		level = Level.of(number);
		maze = new Maze();
		diedInLevel = false;
		startRound();
	}

	/** Puts everyone back to the start. The food stays as it is. */
	private void startRound () {
		pacMan = new PacMan();
		ghosts.clear();
		for (Ghost.Name name : Ghost.Name.values()) ghosts.add(new Ghost(name));
		animationTicks = 0;
		waveTicks = 0;
		frightTicksLeft = 0;
		fruitTicksLeft = 0;
		idleTicks = 0;
		foodSinceDeath = 0;
		enter(Phase.READY);
	}

	private void enter (Phase next) {
		phase = next;
		phaseTicks = 0;
	}

	/** Turns Pac-Man as soon as there is a way in this direction. */
	public void turn (Direction direction) {
		pacMan.turn(direction);
	}

	/** Runs 20 times per second. Returns what happened. The set is only valid until the next call. */
	public Set<Event> tick () {
		events.clear();
		phaseTicks++;
		if (phase != Phase.READY) animationTicks++;
		switch (phase) {
			case READY -> {
				if (phaseTicks == READY_TICKS) enter(Phase.PLAYING);
			}
			case PLAYING -> play();
			case GHOST_EATEN -> {
				if (phaseTicks < GHOST_EATEN_TICKS) break;
				for (Ghost ghost : ghosts) {
					if (ghost.isEyes()) ghost.calmDown();
				}
				enter(Phase.PLAYING);
			}
			case DYING -> {
				if (phaseTicks == DEATH_TICKS) loseLife();
			}
			case LEVEL_COMPLETE -> {
				if (phaseTicks == LEVEL_COMPLETE_TICKS) startLevel(level.number() + 1);
			}
			case GAME_OVER -> {}
		}
		return events;
	}

	private void loseLife () {
		if (lives == 0) {
			enter(Phase.GAME_OVER);
			return;
		}
		lives--;
		diedInLevel = true;
		startRound();
	}

	private void play () {
		waveTicks++;
		idleTicks++;
		if (fruitTicksLeft > 0) fruitTicksLeft--;
		if (frightTicksLeft > 0 && --frightTicksLeft == 0) ghosts.forEach(Ghost::calmDown);
		movePacMan();
		releaseGhosts();
		moveGhosts();
	}

	private void movePacMan () {
		// Eating slows Pac-Man down until the end of the tick.
		boolean eating = false;
		for (int i = 0; i < STEPS && phase == Phase.PLAYING; i++) {
			double speed = level.speeds().pacMan(frightTicksLeft > 0, eating);
			if (pacMan.step(speed) && eat(maze.eat(pacMan.tile()))) eating = true;
			if (isFruitVisible() && pacMan.y() == FRUIT_Y && Math.abs(pacMan.x() - FRUIT_X) <= FRUIT_REACH) eatFruit();
			meetGhosts();
		}
	}

	private void moveGhosts () {
		for (Ghost ghost : ghosts) {
			for (int i = 0; i < ghost.stepsPerTick() && phase == Phase.PLAYING; i++) {
				ghost.step(level.speeds(), isScatter(), pacMan, random);
				meetGhosts();
			}
		}
	}

	boolean isScatter () {
		if (level.number() > 1) return false;
		int end = 0;
		for (int wave = 0; wave < WAVE_SECONDS.length; wave++) {
			end += WAVE_SECONDS[wave] * TICKS_PER_SECOND;
			if (waveTicks <= end) return wave % 2 == 0;
		}
		return false;
	}

	private boolean eat (Food food) {
		if (food == Food.NONE) return false;
		idleTicks = 0;
		countFoodForHouse();
		if (food == Food.DOT) {
			score += DOT_POINTS;
			events.add(Event.DOT_EATEN);
		} else {
			score += ENERGIZER_POINTS;
			frightTicksLeft = level.frightTicks();
			ghostsEaten = 0;
			for (Ghost ghost : ghosts) ghost.scare(frightTicksLeft > 0);
		}
		int eaten = maze.foodEaten();
		if (eaten == FIRST_FRUIT || eaten == SECOND_FRUIT) fruitTicksLeft = FRUIT_TICKS + random.nextInt(FRUIT_EXTRA_TICKS);
		if (maze.foodLeft() == 0) enter(Phase.LEVEL_COMPLETE);
		return true;
	}

	private void eatFruit () {
		fruitTicksLeft = 0;
		score += level.fruit().points();
		events.add(Event.FRUIT_EATEN);
	}

	/** Called after each single step, so Pac-Man and a ghost cannot walk through each other. */
	private void meetGhosts () {
		if (phase != Phase.PLAYING) return;
		for (Ghost ghost : ghosts) {
			if (!ghost.isTouchable() || !ghost.tile().equals(pacMan.tile())) continue;
			if (ghost.isFrightened()) {
				ghost.die();
				score += GHOST_POINTS << ghostsEaten++;
				events.add(Event.GHOST_EATEN);
				enter(Phase.GHOST_EATEN);
			} else {
				events.add(Event.DIED);
				enter(Phase.DYING);
			}
			return;
		}
	}

	private void countFoodForHouse () {
		if (diedInLevel) {
			foodSinceDeath++;
			return;
		}
		Ghost next = nextInHouse();
		if (next != null) next.countFood();
	}

	private void releaseGhosts () {
		Ghost next = nextInHouse();
		if (next != null && idleTicks >= level.idleTicks()) {
			idleTicks = 0;
			next.leaveHouse();
			next = nextInHouse();
		}
		while (next != null && isFoodLimitReached(next)) {
			next.leaveHouse();
			next = nextInHouse();
		}
	}

	private boolean isFoodLimitReached (Ghost ghost) {
		if (diedInLevel) return foodSinceDeath >= ghost.name().foodLimitAfterDeath();
		return ghost.foodCount() >= ghost.name().foodLimit(level.number());
	}

	private Ghost nextInHouse () {
		for (Ghost ghost : ghosts) {
			if (ghost.isWaiting()) return ghost;
		}
		return null;
	}

	public Phase phase () {
		return phase;
	}

	public Background background () {
		return switch (phase) {
			// The siren goes on from one level to the next, but not after Pac-Man died.
			case READY -> level.number() > 1 && !diedInLevel ? Background.SIREN : Background.SILENCE;
			case DYING, GAME_OVER -> Background.SILENCE;
			case LEVEL_COMPLETE -> Background.SIREN;
			case PLAYING, GHOST_EATEN -> {
				if (ghosts.stream().anyMatch(Ghost::isEyes)) yield Background.EYES;
				yield frightTicksLeft > 0 ? Background.FRIGHT : Background.SIREN;
			}
		};
	}

	public Maze maze () {
		return maze;
	}

	public PacMan pacMan () {
		return pacMan;
	}

	public List<Ghost> ghosts () {
		return ghosts;
	}

	public Fruit fruit () {
		return level.fruit();
	}

	public boolean isFruitVisible () {
		return fruitTicksLeft > 0;
	}

	/** Pac-Man falls apart in several frames. */
	public int deathFrame () {
		return phaseTicks / DEATH_TICKS_PER_FRAME;
	}

	/** The maze flashes at the end of a level. */
	public boolean isMazeWhite () {
		int ticks = phaseTicks - MAZE_FLASH_START;
		return phase == Phase.LEVEL_COMPLETE && ticks >= 0 && ticks / MAZE_FLASH_TICKS % 2 == 0;
	}

	public boolean areEnergizersVisible () {
		return animationTicks / ENERGIZER_BLINK_TICKS % 2 == 0;
	}

	/** Which of the two pictures of a walking ghost to show. */
	public int ghostFrame () {
		return animationTicks / GHOST_TICKS_PER_FRAME % 2;
	}

	public boolean areGhostsFlashing () {
		return level.isFlashing(frightTicksLeft);
	}

	int level () {
		return level.number();
	}

	/** Lives left after the current one. */
	public int lives () {
		return lives;
	}

	public int score () {
		return score;
	}

	public int tickets () {
		return score / POINTS_PER_TICKET;
	}
}
