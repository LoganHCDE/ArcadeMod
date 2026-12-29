package superhb.arcademod.game.pacman;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

class GhostTest {
	private static final Level.Speeds SPEEDS = Level.of(1).speeds();

	private final PacMan pacMan = new PacMan();
	private final Random random = new Random(1);

	private static void place (Walker walker, int column, int row, Direction direction) {
		walker.place(column * Maze.TILE, row * Maze.TILE, direction);
	}

	private static Ghost ghost (Ghost.Name name, int column, int row, Direction direction) {
		Ghost ghost = new Ghost(name);
		place(ghost, column, row, direction);
		return ghost;
	}

	/** Lets a ghost chase Pac-Man until it is on another tile, then returns where it goes. */
	private Direction chaseToNextTile (Ghost ghost) {
		Tile start = ghost.tile();
		Tile next = start.neighbor(ghost.direction());
		for (int i = 0; i < 2 * Maze.TILE && !(ghost.x() == next.column() * Maze.TILE && ghost.y() == next.row() * Maze.TILE); i++) {
			ghost.step(SPEEDS, false, pacMan, random);
		}
		assertEquals(next, ghost.tile());
		return ghost.direction();
	}

	@Test
	void takesTheShortestWayAtACrossing () {
		// Both turns are better than going on, but only one of them is the best.
		place(pacMan, 26, 1, Direction.RIGHT);
		assertEquals(Direction.UP, chaseToNextTile(ghost(Ghost.Name.BLINKY, 7, 5, Direction.LEFT)));
		place(pacMan, 26, 29, Direction.RIGHT);
		assertEquals(Direction.DOWN, chaseToNextTile(ghost(Ghost.Name.BLINKY, 7, 5, Direction.LEFT)));
		place(pacMan, 1, 29, Direction.LEFT);
		assertEquals(Direction.LEFT, chaseToNextTile(ghost(Ghost.Name.BLINKY, 21, 6, Direction.UP)));
	}

	@Test
	void doesNotEnterTheStartCorridorFromBelow () {
		place(pacMan, 12, 23, Direction.LEFT);
		assertEquals(Direction.LEFT, chaseToNextTile(ghost(Ghost.Name.BLINKY, 9, 24, Direction.UP)));
		place(pacMan, 15, 23, Direction.LEFT);
		assertEquals(Direction.RIGHT, chaseToNextTile(ghost(Ghost.Name.BLINKY, 18, 24, Direction.UP)));
	}

	@Test
	void eyesComeHomeFromEverywhere () {
		for (int row = 0; row < Maze.ROWS; row++) {
			for (int column = 0; column < Maze.COLUMNS; column++) {
				Tile start = new Tile(column, row);
				if (Maze.isWall(start) || Maze.isGhostHouse(start)) continue;
				for (Direction direction : Direction.values()) {
					Ghost ghost = ghost(Ghost.Name.BLINKY, column, row, direction);
					if (!ghost.canGo(direction)) continue;
					ghost.die();
					for (int i = 0; i < 700 && ghost.isEyes(); i++) ghost.step(SPEEDS, false, pacMan, random);
					assertFalse(ghost.isEyes(), "not at home after starting at " + start + " " + direction);
				}
			}
		}
	}

	@Test
	void revivedGhostLeavesTheHouse () {
		Ghost ghost = ghost(Ghost.Name.BLINKY, 14, 11, Direction.LEFT);
		ghost.die();
		for (int i = 0; i < 200 && !ghost.isTouchable(); i++) ghost.step(SPEEDS, false, pacMan, random);
		assertTrue(ghost.isTouchable());
		assertEquals(88, ghost.y());
	}

	@Test
	void clydeKeepsHisDistanceButComesFromFarAbove () {
		Tile corner = new Tile(0, 30);
		place(pacMan, 6, 20, Direction.LEFT);
		assertEquals(corner, ghost(Ghost.Name.CLYDE, 6, 14, Direction.DOWN).target(false, pacMan));
		assertEquals(corner, ghost(Ghost.Name.CLYDE, 6, 26, Direction.UP).target(false, pacMan));
		assertEquals(pacMan.tile(), ghost(Ghost.Name.CLYDE, 6, 5, Direction.DOWN).target(false, pacMan));
		assertEquals(corner, ghost(Ghost.Name.CLYDE, 6, 5, Direction.DOWN).target(true, pacMan));
	}

	@Test
	void goesThroughTheTunnelInBothDirections () {
		Ghost ghost = ghost(Ghost.Name.BLINKY, 3, 14, Direction.LEFT);
		place(pacMan, 21, 14, Direction.LEFT);
		for (int i = 0; i < 100; i++) ghost.step(SPEEDS, false, pacMan, random);
		assertTrue(ghost.tile().column() > 21 && ghost.direction() == Direction.LEFT, "at " + ghost.tile());

		ghost = ghost(Ghost.Name.BLINKY, 24, 14, Direction.RIGHT);
		place(pacMan, 6, 14, Direction.LEFT);
		for (int i = 0; i < 100; i++) ghost.step(SPEEDS, false, pacMan, random);
		assertTrue(ghost.tile().column() < 6 && ghost.direction() == Direction.RIGHT, "at " + ghost.tile());
	}

	@Test
	void frightenedGhostsTurnAroundOnceAndStayInTheMaze () {
		Ghost ghost = ghost(Ghost.Name.BLINKY, 6, 5, Direction.LEFT);
		ghost.scare(true);
		assertEquals(Direction.RIGHT, ghost.direction());
		for (int i = 0; i < 10_000; i++) {
			ghost.step(SPEEDS, false, pacMan, random);
			assertFalse(Maze.isWall(ghost.tile()) || Maze.isGhostHouse(ghost.tile()), "at " + ghost.tile());
		}
	}
}
