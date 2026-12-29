package superhb.arcademod.game.pacman;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Queue;
import java.util.Set;
import org.junit.jupiter.api.Test;
import superhb.arcademod.game.pacman.Maze.Food;

class MazeTest {
	private final Maze maze = new Maze();

	private int count (Food food) {
		int count = 0;
		for (int row = 0; row < Maze.ROWS; row++) {
			for (int column = 0; column < Maze.COLUMNS; column++) {
				if (maze.food(column, row) == food) count++;
			}
		}
		return count;
	}

	@Test
	void hasAsMuchFoodAsTheArcadeMachine () {
		assertEquals(240, count(Food.DOT));
		assertEquals(4, count(Food.ENERGIZER));
		assertEquals(244, maze.foodLeft());
	}

	@Test
	void pacManCanReachAllFood () {
		PacMan pacMan = new PacMan();
		Set<Tile> reached = new HashSet<>();
		Queue<Tile> queue = new ArrayDeque<>();
		queue.add(pacMan.tile());
		while (!queue.isEmpty()) {
			Tile tile = queue.remove();
			if (!reached.add(tile)) continue;
			maze.eat(tile);
			for (Direction direction : Direction.values()) {
				Tile next = tile.neighbor(direction);
				if (pacMan.canEnter(next, direction)) queue.add(new Tile(Math.floorMod(next.column(), Maze.COLUMNS), next.row()));
			}
		}
		assertEquals(0, maze.foodLeft());
		assertTrue(reached.contains(new Tile(0, 14)) && reached.contains(new Tile(27, 14)), "the tunnel is closed");
	}

	@Test
	void foodIsEatenOnce () {
		Tile energizer = new Tile(1, 3);
		assertEquals(Food.ENERGIZER, maze.eat(energizer));
		assertEquals(Food.NONE, maze.eat(energizer));
		assertEquals(1, maze.foodEaten());
		assertEquals(243, maze.foodLeft());
	}
}
