package superhb.arcademod.game.spaceinvaders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.function.BooleanSupplier;
import java.util.random.RandomGenerator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import superhb.arcademod.game.spaceinvaders.Formation.Invader;
import superhb.arcademod.game.spaceinvaders.SpaceInvadersGame.Bomb;
import superhb.arcademod.game.spaceinvaders.SpaceInvadersGame.Event;
import superhb.arcademod.game.spaceinvaders.SpaceInvadersGame.Phase;
import superhb.arcademod.game.spaceinvaders.SpaceInvadersGame.Shot;
import superhb.arcademod.game.spaceinvaders.SpaceInvadersGame.Steering;

class SpaceInvadersGameTest {
	/** Every bomb comes from the upper left invader. */
	private static final RandomGenerator FIRST_INVADER = () -> 0;
	/** Long enough for everything that is supposed to happen by itself. */
	private static final int TIMEOUT = 20_000;

	private final List<Event> events = new ArrayList<>();
	private SpaceInvadersGame game = new SpaceInvadersGame(FIRST_INVADER, events::add);

	@Test
	void nothingMovesBeforeTheWaveStarts () {
		Invader invader = new Invader(0, 0);
		int x = game.formation().x(invader);
		tick(SpaceInvadersGame.READY_TICKS, Steering.RIGHT);
		assertEquals(Phase.PLAYING, game.phase());
		assertEquals(SpaceInvadersGame.TANK_START_X, game.tankX());
		assertEquals(x, game.formation().x(invader));
		assertTrue(game.bombs().isEmpty());
	}

	@Test
	void tankStopsAtBothWalls () {
		start();
		tick(60, Steering.LEFT);
		assertEquals(SpaceInvadersGame.TANK_MIN_X, game.tankX());
		tick(80, Steering.RIGHT);
		assertEquals(SpaceInvadersGame.TANK_MAX_X, game.tankX());
	}

	@Test
	void tankReturnsToTheWallAfterASmallStep () {
		start();
		tick(60, Steering.LEFT);
		tick(1, Steering.RIGHT);
		assertTrue(game.tankX() > SpaceInvadersGame.TANK_MIN_X);
		tick(1, Steering.LEFT);
		assertEquals(SpaceInvadersGame.TANK_MIN_X, game.tankX());
	}

	@Test
	void shotStartsAtTheTank () {
		start();
		// Nobody drops bombs without the upper left invader.
		destroy(new Invader(0, 0));
		for (int i = 0; i < 10; i++) {
			tick(1, Steering.RIGHT);
			game.fire();
			assertEquals(new Shot(game.tankX(), SpaceInvadersGame.TANK_Y), game.shot());
			until(() -> game.shot() == null);
		}
	}

	@Test
	void onlyOneShotIsInTheAir () {
		start();
		game.fire();
		tick(3, Steering.LEFT);
		Shot shot = game.shot();
		game.fire();
		assertEquals(shot, game.shot());
		assertEquals(List.of(Event.SHOT_FIRED), events);
	}

	@Test
	void missedShotDisappearsAndTheNextOneCanBeFired () {
		start();
		tick(60, Steering.LEFT);
		leaveOnly(new Invader(0, 7));
		game.fire();
		until(() -> game.shot() == null);
		assertEquals(0, game.score());
		game.fire();
		assertNotNull(game.shot());
	}

	@Test
	void shotDestroysTheLowestInvaderOfAColumn () {
		start();
		hitSomething();
		assertEquals(SpaceInvadersGame.INVADER_SCORE, game.score());
		assertEquals(Formation.ROWS * Formation.COLUMNS - 1, game.formation().invaders().size());
		assertEquals(Formation.COLUMNS - 1, game.formation().invaders().stream().filter(invader -> invader.row() == Formation.ROWS - 1).count());
	}

	@Test
	void bombStartsAtItsInvader () {
		start();
		Invader invader = new Invader(0, 0);
		until(() -> game.formation().y(invader) > Formation.START_Y + 2 * Formation.DESCENT);
		until(() -> game.bombs().isEmpty());
		tick(1, Steering.NONE);
		Bomb bomb = game.bombs().getFirst();
		assertEquals(game.formation().x(invader), bomb.x());
		// It already fell for one tick.
		assertEquals(game.formation().y(invader) + 4, bomb.y());
	}

	@ParameterizedTest
	@ValueSource(ints = { 1, 3, 8, 30, 200 })
	void levelLimitsTheNumberOfBombs (int level) {
		game = new SpaceInvadersGame(new Random(1), events::add, level);
		start();
		int most = 0;
		for (int i = 0; i < 100; i++) {
			tick(1, Steering.NONE);
			most = Math.max(most, game.bombs().size());
		}
		assertEquals(Math.min(level, 8), most);
	}

	@Test
	void losesFourTanksBeforeTheGameIsOver () {
		start();
		for (int spare = SpaceInvadersGame.START_LIVES; spare > 0; spare--) {
			waitForHit();
			assertEquals(spare, game.lives());
			until(() -> game.phase() == Phase.READY);
			assertEquals(spare - 1, game.lives());
			assertEquals(SpaceInvadersGame.TANK_START_X, game.tankX());
		}
		waitForHit();
		tick(SpaceInvadersGame.EXPLOSION_TICKS, Steering.NONE);
		assertEquals(Phase.GAME_OVER, game.phase());
		assertEquals(4, Collections.frequency(events, Event.TANK_DESTROYED));
	}

	@Test
	void newTankDoesNotStartBelowABomb () {
		game = new SpaceInvadersGame(new Random(1), events::add, 8);
		start();
		waitForHit();
		until(() -> game.phase() == Phase.READY);
		assertTrue(game.bombs().isEmpty());
	}

	@ParameterizedTest
	@EnumSource(Steering.class)
	void onlyTheFirstTickProtectsTheReplacementTank (Steering steering) {
		class Drops extends Random {
			int last;
			boolean repeat;

			@Override
			public int nextInt (int bound) {
				if (!repeat) last = super.nextInt(bound);
				return last;
			}
		}
		Drops drops = new Drops();
		drops.setSeed(61);
		game = new SpaceInvadersGame(drops, events::add);
		start();
		// Wait at the wall until the invaders are low, then drive back to the middle.
		tick(3871, Steering.LEFT);
		tick(37, Steering.RIGHT);
		until(() -> game.phase() == Phase.EXPLODING);
		until(() -> game.phase() == Phase.READY);
		start();
		assertTrue(game.bombs().isEmpty());
		game.tick(steering);
		assertEquals(Phase.PLAYING, game.phase());
		assertTrue(game.bombs().isEmpty());

		// The same invader can hit the tank on the next tick.
		drops.repeat = true;
		game.tick(Steering.NONE);
		assertEquals(Phase.EXPLODING, game.phase());
		assertTrue(game.lives() > 0);
	}

	@Test
	void destroyedTankNeitherMovesNorShoots () {
		start();
		waitForHit();
		until(() -> game.shot() == null);
		events.clear();
		int x = game.tankX();
		Invader invader = game.formation().invaders().iterator().next();
		int invaderX = game.formation().x(invader);
		game.fire();
		tick(5, Steering.RIGHT);
		assertNull(game.shot());
		assertEquals(x, game.tankX());
		assertEquals(invaderX, game.formation().x(invader));
		assertTrue(events.isEmpty());
	}

	@Test
	void landedInvadersEndTheGameWithSpareTanksLeft () {
		game = new SpaceInvadersGame(FIRST_INVADER, events::add, 5);
		start();
		// Without the upper left invader nobody drops bombs.
		destroy(new Invader(0, 0));
		until(() -> game.phase() != Phase.PLAYING);
		assertEquals(Phase.EXPLODING, game.phase());
		assertEquals(0, game.lives());
		tick(SpaceInvadersGame.EXPLOSION_TICKS, Steering.NONE);
		assertEquals(Phase.GAME_OVER, game.phase());
		assertEquals(1, Collections.frequency(events, Event.TANK_DESTROYED));
	}

	@Test
	void nextWaveStartsFromTheBeginningAndKeepsTheTank () {
		start();
		tick(5, Steering.RIGHT);
		int tankX = game.tankX();
		clearWave();
		assertEquals(Phase.CLEARED, game.phase());
		assertTrue(game.bombs().isEmpty());
		tick(SpaceInvadersGame.CLEARED_TICKS, Steering.LEFT);

		assertEquals(Phase.READY, game.phase());
		assertEquals(2, game.level());
		assertEquals(tankX, game.tankX());
		assertEquals(Formation.ROWS * Formation.COLUMNS, game.formation().invaders().size());
		tick(SpaceInvadersGame.READY_TICKS + 2, Steering.NONE);
		assertTrue(game.formation().x(new Invader(0, 0)) < Formation.START_X);
		assertEquals(Formation.START_Y, game.formation().y(new Invader(0, 0)));
	}

	@Test
	void waveClearedWhileTheTankExplodesLeadsToTheNextWave () {
		start();
		waitForHit();
		clearFormation();
		tick(SpaceInvadersGame.EXPLOSION_TICKS, Steering.NONE);
		assertEquals(Phase.CLEARED, game.phase());
		assertEquals(SpaceInvadersGame.START_LIVES - 1, game.lives());
		tick(SpaceInvadersGame.CLEARED_TICKS + SpaceInvadersGame.READY_TICKS, Steering.NONE);
		assertEquals(Phase.PLAYING, game.phase());
		assertEquals(2, game.level());
	}

	@Test
	void mysteryShipCrossesTheBoardAfterEveryHundredPoints () {
		start();
		destroy(new Invader(0, 0));
		score(SpaceInvadersGame.SHIP_INTERVAL - SpaceInvadersGame.INVADER_SCORE);
		assertNull(game.ship());
		score(SpaceInvadersGame.SHIP_INTERVAL);
		tick(1, Steering.NONE);
		assertNotNull(game.ship());
		until(() -> game.ship() == null);
		assertEquals(SpaceInvadersGame.SHIP_INTERVAL, game.score());
	}

	@Test
	void mysteryShipIsWorthFiftyPoints () {
		start();
		destroy(new Invader(0, 0));
		score(SpaceInvadersGame.SHIP_INTERVAL);
		until(() -> game.ship() != null);
		leaveOnly(new Invader(0, 7));
		until(() -> game.shot() == null);
		int before = game.score();
		// The shot needs 40 ticks to the top, the ship covers 80 pixels in that time.
		until(() -> game.ship() == null || game.ship().x() <= game.tankX() + 80);
		assertNotNull(game.ship(), "ship was already too far to the left");
		game.fire();
		until(() -> game.shot() == null);
		assertEquals(before + SpaceInvadersGame.SHIP_SCORE, game.score());
		assertNull(game.ship());
	}

	@Test
	void ticketsAreOneForTwoHundredPoints () {
		start();
		destroy(new Invader(0, 0));
		score(190);
		assertEquals(0, game.tickets());
		score(200);
		assertEquals(1, game.tickets());
	}

	/** A bot that dodges and aims plays many games. Whatever happens, the rules hold and every game ends or goes on. */
	@ParameterizedTest
	@ValueSource(ints = { 1, 4, 8, 20 })
	void botPlaysManyGames (int startLevel) {
		int bestLevel = 0;
		for (int seed = 0; seed < 40; seed++) {
			SpaceInvadersGame bot = new SpaceInvadersGame(new Random(seed), event -> {}, startLevel);
			Random moves = new Random(seed);
			int score = 0;
			int waiting = 0;
			for (int i = 0; i < TIMEOUT && bot.phase() != Phase.GAME_OVER; i++) {
				if (moves.nextInt(4) == 0) bot.fire();
				bot.tick(steer(bot));

				waiting = bot.phase() == Phase.PLAYING ? 0 : waiting + 1;
				assertTrue(waiting <= SpaceInvadersGame.EXPLOSION_TICKS + SpaceInvadersGame.CLEARED_TICKS + SpaceInvadersGame.READY_TICKS, "game is stuck");
				assertTrue(bot.score() >= score && bot.score() - score <= SpaceInvadersGame.SHIP_SCORE);
				score = bot.score();
				assertTrue(bot.lives() >= 0 && bot.lives() <= SpaceInvadersGame.START_LIVES);
				assertTrue(bot.tankX() >= SpaceInvadersGame.TANK_MIN_X && bot.tankX() <= SpaceInvadersGame.TANK_MAX_X);
				assertTrue(bot.bombs().size() <= Math.min(bot.level(), 8));
				for (Invader invader : bot.formation().invaders()) {
					int x = bot.formation().x(invader);
					assertTrue(x > SpaceInvadersGame.TANK_MIN_X && x < SpaceInvadersGame.TANK_MAX_X);
					assertTrue(bot.formation().y(invader) < Formation.LANDING_Y + Formation.DESCENT);
				}
				// The server pays at most one ticket per second for this game.
				assertTrue(bot.tickets() <= 10 + i / 20);
			}
			bestLevel = Math.max(bestLevel, bot.level());
		}
		// The bot is too simple for the higher levels.
		assertTrue(startLevel > 4 || bestLevel > startLevel, "no game got past the first wave");
	}

	private static Steering steer (SpaceInvadersGame game) {
		int tank = game.tankX();
		for (Bomb bomb : game.bombs()) {
			if (bomb.y() > 170 && Math.abs(bomb.x() - tank) <= 10) {
				if (tank < 30) return Steering.RIGHT;
				if (tank > 190) return Steering.LEFT;
				return bomb.x() > tank ? Steering.LEFT : Steering.RIGHT;
			}
		}
		return game.formation().invaders().stream()
				.map(invader -> game.formation().x(invader) - tank)
				.min(Comparator.comparingInt(Math::abs))
				.filter(distance -> Math.abs(distance) > 3)
				.map(distance -> distance < 0 ? Steering.LEFT : Steering.RIGHT)
				.orElse(Steering.NONE);
	}

	private void start () {
		until(() -> game.phase() == Phase.PLAYING);
	}

	private void tick (int ticks, Steering steering) {
		for (int i = 0; i < ticks; i++) game.tick(steering);
	}

	private void until (BooleanSupplier condition) {
		until(game, condition);
	}

	private static void until (SpaceInvadersGame game, BooleanSupplier condition) {
		for (int i = 0; i < TIMEOUT; i++) {
			if (condition.getAsBoolean()) return;
			game.tick(Steering.NONE);
		}
		throw new AssertionError("did not happen");
	}

	/** Stands below the upper left invader until its bomb hits. */
	private void waitForHit () {
		for (int i = 0; i < TIMEOUT && game.phase() != Phase.EXPLODING; i++) {
			int target = game.bombs().isEmpty() ? game.tankX() : game.bombs().getFirst().x();
			int distance = target - game.tankX();
			game.tick(Math.abs(distance) < 3 ? Steering.NONE : distance < 0 ? Steering.LEFT : Steering.RIGHT);
		}
		assertEquals(Phase.EXPLODING, game.phase());
	}

	/** Shoots until the score went up. */
	private void hitSomething () {
		int score = game.score();
		until(() -> {
			if (game.score() == score) game.fire();
			return game.score() > score;
		});
	}

	private void score (int target) {
		while (game.score() < target) hitSomething();
	}

	private void clearWave () {
		clearFormation();
		tick(1, Steering.NONE);
	}

	private void clearFormation () {
		for (Invader invader : List.copyOf(game.formation().invaders())) destroy(invader);
	}

	private void leaveOnly (Invader survivor) {
		for (Invader invader : List.copyOf(game.formation().invaders())) {
			if (!invader.equals(survivor)) destroy(invader);
		}
	}

	private void destroy (Invader invader) {
		assertTrue(game.formation().destroyAt(game.formation().x(invader), game.formation().y(invader)));
	}
}
