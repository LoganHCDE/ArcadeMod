package superhb.arcademod.game.pacman;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;
import superhb.arcademod.game.pacman.Maze.Food;
import superhb.arcademod.game.pacman.PacManGame.Background;
import superhb.arcademod.game.pacman.PacManGame.Event;
import superhb.arcademod.game.pacman.PacManGame.Phase;

class PacManGameTest {
	private static final Tile ENERGIZER = new Tile(1, 3);
	private static final Tile OTHER_ENERGIZER = new Tile(26, 3);

	private PacManGame game = playing(1);

	/** A game in which everyone starts to move with the next tick. */
	private static PacManGame playing (int level) {
		PacManGame game = new PacManGame(new Random(1), level);
		waitFor(game, Phase.PLAYING);
		return game;
	}

	private static void waitFor (PacManGame game, Phase phase) {
		for (int i = 0; i < 200 && game.phase() != phase; i++) game.tick();
		assertEquals(phase, game.phase());
	}

	private Ghost blinky () {
		return game.ghosts().getFirst();
	}

	private static void place (Walker walker, Tile tile, Direction direction) {
		walker.place(tile.column() * Maze.TILE, tile.row() * Maze.TILE, direction);
	}

	/** Runs the game while the ghosts outside of the house stay in front of its door. */
	private void tickWithoutGhosts (int ticks) {
		for (int i = 0; i < ticks; i++) {
			for (Ghost ghost : game.ghosts()) {
				if (ghost.isTouchable()) ghost.place(108, 88, Direction.LEFT);
			}
			game.tick();
		}
	}

	/** Lets Pac-Man arrive at a tile. */
	private Set<Event> walkOnto (Tile tile) {
		for (Ghost ghost : game.ghosts()) {
			if (ghost.isTouchable()) ghost.place(108, 88, Direction.LEFT);
		}
		game.pacMan().place(tile.column() * Maze.TILE + 1, tile.row() * Maze.TILE, Direction.LEFT);
		game.turn(Direction.LEFT);
		return game.tick();
	}

	/** Leads a ghost to Pac-Man in a corner of the maze. */
	private Set<Event> meet (Ghost ghost) {
		assertTrue(ghost.isTouchable());
		Tile corner = new Tile(1, 29);
		place(game.pacMan(), corner, Direction.LEFT);
		place(ghost, corner, Direction.LEFT);
		return game.tick();
	}

	private List<Tile> dots () {
		List<Tile> dots = new ArrayList<>();
		for (int row = 0; row < Maze.ROWS; row++) {
			for (int column = 0; column < Maze.COLUMNS; column++) {
				if (game.maze().food(column, row) == Food.DOT) dots.add(new Tile(column, row));
			}
		}
		return dots;
	}

	private void eatDots (int count) {
		dots().subList(0, count).forEach(this::walkOnto);
	}

	/** Takes food off the maze without anyone noticing. */
	private void removeDots (int count) {
		dots().subList(0, count).forEach(game.maze()::eat);
	}

	private void completeLevel () {
		removeDots(dots().size());
		for (Tile energizer : List.of(OTHER_ENERGIZER, new Tile(1, 23), new Tile(26, 23))) game.maze().eat(energizer);
		walkOnto(ENERGIZER);
		assertEquals(Phase.LEVEL_COMPLETE, game.phase());
	}

	private void die () {
		assertTrue(meet(blinky()).contains(Event.DIED));
	}

	// Pac-Man

	@Test
	void nobodyMovesBeforeTheStart () {
		game = new PacManGame(new Random(1));
		for (int i = 0; i < 79; i++) game.tick();
		assertEquals(Phase.READY, game.phase());
		assertEquals(108, game.pacMan().x());
		assertEquals(112, game.ghosts().get(1).y());
		game.tick();
		assertEquals(Phase.PLAYING, game.phase());
		game.tick();
		assertTrue(game.pacMan().x() < 108);
	}

	@Test
	void turnsAtTheNextOpening () {
		game.turn(Direction.UP);
		game.tick();
		assertEquals(Direction.LEFT, game.pacMan().direction());
		tickWithoutGhosts(8);
		assertEquals(Direction.UP, game.pacMan().direction());
		assertEquals(12, game.pacMan().tile().column());
	}

	@Test
	void turnsAroundBetweenTilesNextToAWall () {
		game.pacMan().place(Maze.TILE + 3, Maze.TILE, Direction.RIGHT);
		game.turn(Direction.LEFT);
		game.tick();
		assertEquals(Direction.LEFT, game.pacMan().direction());
		assertTrue(game.pacMan().x() < Maze.TILE + 3);
	}

	@Test
	void stopsAtAWall () {
		place(game.pacMan(), new Tile(2, 1), Direction.LEFT);
		game.turn(Direction.LEFT);
		tickWithoutGhosts(10);
		assertEquals(new Tile(1, 1), game.pacMan().tile());
		assertEquals(Maze.TILE, game.pacMan().x());
		assertFalse(game.pacMan().isMouthOpen());
		game.turn(Direction.DOWN);
		tickWithoutGhosts(2);
		assertTrue(game.pacMan().y() > Maze.TILE);
	}

	@Test
	void cannotEnterTheGhostHouse () {
		place(game.pacMan(), new Tile(13, 11), Direction.LEFT);
		assertFalse(game.pacMan().canGo(Direction.DOWN));
	}

	@Test
	void walksThroughTheTunnel () {
		place(game.pacMan(), new Tile(1, 14), Direction.LEFT);
		game.turn(Direction.LEFT);
		tickWithoutGhosts(8);
		assertTrue(game.pacMan().tile().column() > 22);
		game.turn(Direction.RIGHT);
		tickWithoutGhosts(8);
		assertTrue(game.pacMan().tile().column() < 5);
	}

	// Score

	@Test
	void eatsDotsAndEnergizers () {
		assertEquals(Set.of(Event.DOT_EATEN), walkOnto(new Tile(5, 1)));
		assertEquals(10, game.score());
		assertEquals(Set.of(), walkOnto(new Tile(5, 1)));
		walkOnto(ENERGIZER);
		assertEquals(60, game.score());
	}

	@Test
	void paysATicketForEvery200Points () {
		eatDots(19);
		assertEquals(0, game.tickets());
		walkOnto(ENERGIZER);
		assertEquals(240, game.score());
		assertEquals(1, game.tickets());
	}

	@Test
	void eachGhostIsWorthTwiceAsMuchAsTheOneBefore () {
		game = playing(3);
		tickWithoutGhosts(60);
		walkOnto(ENERGIZER);
		int score = game.score();
		for (int points : new int[] { 200, 400, 800 }) {
			Ghost ghost = game.ghosts().stream().filter(Ghost::isFrightened).filter(Ghost::isTouchable).findFirst().orElseThrow();
			assertEquals(Set.of(Event.GHOST_EATEN), meet(ghost));
			score += points;
			assertEquals(score, game.score());
			waitFor(game, Phase.PLAYING);
		}
		// The next energizer starts from the beginning, even if the last one still works.
		walkOnto(OTHER_ENERGIZER);
		score = game.score();
		meet(game.ghosts().stream().filter(Ghost::isFrightened).filter(Ghost::isTouchable).findFirst().orElseThrow());
		assertEquals(score + 200, game.score());
	}

	@Test
	void fruitAppearsTwiceInEveryLevel () {
		for (int level = 1; level <= 3; level++) {
			assertEquals(level, game.level());
			removeDots(69);
			assertFalse(game.isFruitVisible());
			eatDots(1);
			assertTrue(game.isFruitVisible());
			removeDots(99);
			eatDots(1);
			assertTrue(game.isFruitVisible());
			completeLevel();
			waitFor(game, Phase.PLAYING);
			assertFalse(game.isFruitVisible(), "the fruit is still there in the next level");
		}
	}

	@Test
	void fruitCanBeEatenOnce () {
		removeDots(69);
		eatDots(1);
		int score = game.score();
		for (int i = 0; i < 3; i++) {
			game.pacMan().place(104, 136, Direction.LEFT);
			assertEquals(i == 0, game.tick().contains(Event.FRUIT_EATEN));
		}
		assertEquals(score + Fruit.CHERRY.points(), game.score());
	}

	@Test
	void fruitDisappears () {
		removeDots(69);
		eatDots(1);
		place(game.pacMan(), new Tile(1, 1), Direction.LEFT);
		int ticks = 0;
		while (game.isFruitVisible()) {
			tickWithoutGhosts(1);
			ticks++;
		}
		assertTrue(ticks >= 180 && ticks < 200, ticks + " ticks");
	}

	// Frightened ghosts

	@Test
	void frightLastsSixSecondsAndFlashesAtTheEnd () {
		walkOnto(ENERGIZER);
		assertEquals(Background.FRIGHT, game.background());
		int flashes = 0;
		for (int i = 1; i < 120; i++) {
			tickWithoutGhosts(1);
			assertTrue(blinky().isFrightened(), "calm after " + i + " ticks");
			assertTrue(i >= 104 || !game.areGhostsFlashing());
			if (game.areGhostsFlashing()) flashes++;
		}
		assertEquals(8, flashes);
		tickWithoutGhosts(1);
		assertFalse(blinky().isFrightened());
		assertEquals(Background.SIREN, game.background());
	}

	@Test
	void eatingAGhostStopsTheGameForAMoment () {
		walkOnto(ENERGIZER);
		meet(blinky());
		assertEquals(Phase.GHOST_EATEN, game.phase());
		assertEquals(Background.EYES, game.background());
		int x = game.pacMan().x();
		for (int i = 0; i < 17; i++) game.tick();
		assertEquals(Phase.GHOST_EATEN, game.phase());
		assertEquals(x, game.pacMan().x());
		game.tick();
		assertEquals(Phase.PLAYING, game.phase());
		assertFalse(blinky().isFrightened());
	}

	@Test
	void eyesAreHarmlessAfterAnotherEnergizer () {
		walkOnto(ENERGIZER);
		meet(blinky());
		waitFor(game, Phase.PLAYING);
		walkOnto(OTHER_ENERGIZER);
		assertTrue(blinky().isEyes());
		assertFalse(blinky().isFrightened());
		place(blinky(), new Tile(1, 5), Direction.LEFT);
		place(game.pacMan(), new Tile(1, 5), Direction.LEFT);
		int score = game.score();
		game.tick();
		assertEquals(Phase.PLAYING, game.phase());
		assertEquals(score, game.score());
	}

	@Test
	void ghostThatWasFrightenedInTheHouseIsDangerousLater () {
		Ghost clyde = game.ghosts().getLast();
		walkOnto(ENERGIZER);
		assertTrue(clyde.isWaiting() && clyde.isFrightened());
		tickWithoutGhosts(400);
		assertFalse(clyde.isFrightened());
		assertTrue(meet(clyde).contains(Event.DIED));
	}

	@Test
	void ghostsOnlyTurnAroundInLevel17 () {
		game = playing(17);
		place(game.pacMan(), new Tile(1, 4), Direction.UP);
		game.turn(Direction.UP);
		blinky().place(124, 136, Direction.LEFT);
		while (game.maze().food(1, 3) == Food.ENERGIZER) game.tick();
		assertEquals(Direction.RIGHT, blinky().direction());
		assertFalse(blinky().isFrightened());
		assertEquals(Background.SIREN, game.background());
		tickWithoutGhosts(100);
		assertTrue(meet(blinky()).contains(Event.DIED));
	}

	@Test
	void frightEndsWithTheLevel () {
		completeLevel();
		waitFor(game, Phase.READY);
		assertEquals(2, game.level());
		assertFalse(blinky().isFrightened());
		waitFor(game, Phase.PLAYING);
		assertEquals(Background.SIREN, game.background());
	}

	// Ghosts

	@Test
	void meetingAtTunnelEndsCountsInBothDirections () {
		for (Direction direction : List.of(Direction.LEFT, Direction.RIGHT)) {
			for (boolean frightened : new boolean[] {false, true}) {
				game = playing(1);
				int exit = direction == Direction.LEFT ? 0 : Maze.COLUMNS - 1;
				place(game.pacMan(), new Tile(exit, 14), direction);
				game.turn(direction);
				if (frightened) blinky().scare(true);
				place(blinky(), new Tile(Maze.COLUMNS - 1 - exit, 14), direction.opposite());

				assertEquals(Set.of(frightened ? Event.GHOST_EATEN : Event.DIED), game.tick(), direction.name());
			}
		}
	}

	@Test
	void pacManAndGhostCannotWalkThroughEachOther () {
		// This corridor has no side ways that the ghost could take.
		for (int distance = 8; distance < 40; distance++) {
			for (int offset = 0; offset < Maze.TILE; offset++) {
				game = playing(1);
				game.pacMan().place(16 + offset, 232, Direction.RIGHT);
				game.turn(Direction.RIGHT);
				blinky().place(16 + offset + distance, 232, Direction.LEFT);
				boolean died = false;
				while (!died && game.pacMan().x() < blinky().x() + Maze.TILE) died = game.tick().contains(Event.DIED);
				assertTrue(died, "distance " + distance + ", offset " + offset);
			}
		}
	}

	@Test
	void ghostsGoToTheirCornersInTheFirstLevelOnly () {
		int[] ends = { 140, 540, 680, 1080, 1180, 1580, 1680 };
		boolean scatter = true;
		int ticks = 0;
		for (int end : ends) {
			while (ticks < end) {
				tickWithoutGhosts(1);
				ticks++;
				assertEquals(scatter, game.isScatter(), "tick " + ticks);
			}
			scatter = !scatter;
		}
		tickWithoutGhosts(1);
		assertFalse(game.isScatter());
		assertFalse(playing(2).isScatter());
	}

	private boolean isInHouse (Ghost.Name name) {
		return game.ghosts().get(name.ordinal()).isWaiting();
	}

	@Test
	void ghostsLeaveTheHouseWhenPacManEats () {
		game.tick();
		assertFalse(isInHouse(Ghost.Name.PINKY));
		eatDots(29);
		assertTrue(isInHouse(Ghost.Name.INKY));
		eatDots(1);
		assertFalse(isInHouse(Ghost.Name.INKY));
		eatDots(59);
		assertTrue(isInHouse(Ghost.Name.CLYDE));
		eatDots(1);
		assertFalse(isInHouse(Ghost.Name.CLYDE));
	}

	@Test
	void ghostsLeaveTheHouseWhenPacManDoesNotEat () {
		walkOnto(new Tile(1, 1));
		tickWithoutGhosts(79);
		assertTrue(isInHouse(Ghost.Name.INKY));
		tickWithoutGhosts(1);
		assertFalse(isInHouse(Ghost.Name.INKY));
		tickWithoutGhosts(79);
		assertTrue(isInHouse(Ghost.Name.CLYDE));
		tickWithoutGhosts(1);
		assertFalse(isInHouse(Ghost.Name.CLYDE));
	}

	@Test
	void ghostsLeaveTheHouseInOrderAfterADeath () {
		die();
		waitFor(game, Phase.READY);
		waitFor(game, Phase.PLAYING);
		eatDots(6);
		assertTrue(isInHouse(Ghost.Name.PINKY));
		eatDots(1);
		assertFalse(isInHouse(Ghost.Name.PINKY));
		eatDots(9);
		assertTrue(isInHouse(Ghost.Name.INKY));
		eatDots(1);
		assertFalse(isInHouse(Ghost.Name.INKY));
		eatDots(14);
		assertTrue(isInHouse(Ghost.Name.CLYDE));
		eatDots(1);
		assertFalse(isInHouse(Ghost.Name.CLYDE));
	}

	// Lives and levels

	@Test
	void gameIsOverAfterTheLastLife () {
		eatDots(20);
		for (int lives = 3; lives >= 0; lives--) {
			assertEquals(lives, game.lives());
			die();
			assertEquals(Background.SILENCE, game.background());
			for (int i = 0; i < 43; i++) game.tick();
			assertEquals(Phase.DYING, game.phase());
			game.tick();
			if (lives > 0) waitFor(game, Phase.PLAYING);
		}
		assertEquals(Phase.GAME_OVER, game.phase());
		assertEquals(200, game.score());
		assertEquals(1, game.tickets());
	}

	@Test
	void foodStaysEatenAfterADeath () {
		eatDots(20);
		die();
		waitFor(game, Phase.READY);
		assertEquals(20, game.maze().foodEaten());
		assertEquals(108, game.pacMan().x());
	}

	@Test
	void levelsFollowEachOther () {
		for (int level = 1; level <= 30; level++) {
			assertEquals(level, game.level());
			completeLevel();
			for (int i = 0; i < 59; i++) game.tick();
			assertEquals(Phase.LEVEL_COMPLETE, game.phase());
			game.tick();
			assertEquals(Phase.READY, game.phase());
			assertEquals(244, game.maze().foodLeft());
			waitFor(game, Phase.PLAYING);
		}
	}

	@Test
	void longGamesStayValid () {
		int highestLevel = 0;
		// The bot is good enough for level 4 in one of these games.
		for (int seed = 90; seed < 100; seed++) {
			game = new PacManGame(new Random(seed));
			PacManBot bot = new PacManBot(game);
			int score = 0;
			for (int tick = 0; game.phase() != Phase.GAME_OVER; tick++) {
				assertTrue(tick < 20_000, "seed " + seed + " does not end");
				bot.steer();
				game.tick();
				assertTrue(game.score() >= score);
				score = game.score();
				Tile tile = game.pacMan().tile();
				assertFalse(Maze.isWall(tile) || Maze.isGhostHouse(tile), "Pac-Man at " + tile);
				for (Ghost ghost : game.ghosts()) assertFalse(Maze.isWall(ghost.tile()), ghost.name() + " at " + ghost.tile());
			}
			highestLevel = Math.max(highestLevel, game.level());
		}
		assertTrue(highestLevel >= 3, "only reached level " + highestLevel);
	}
}
