package superhb.arcademod.game.pacman;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Queue;
import superhb.arcademod.game.pacman.Maze.Food;

/** Plays by going to the closest food, or frightened ghost, that it reaches before a dangerous ghost does. */
final class PacManBot {
	private static final int UNREACHABLE = 1000;
	/** Tiles between Pac-Man and a ghost that the bot wants to keep. */
	private static final int CAUTION = 1;

	private final PacManGame game;
	private final int[][] danger = new int[Maze.ROWS][Maze.COLUMNS];

	PacManBot (PacManGame game) {
		this.game = game;
	}

	void steer () {
		for (int[] row : danger) Arrays.fill(row, UNREACHABLE);
		for (Ghost ghost : game.ghosts()) {
			if (ghost.isTouchable() && !ghost.isFrightened()) spreadDanger(ghost.tile());
		}
		Direction way = findWay();
		if (way != null) game.turn(way);
	}

	private void spreadDanger (Tile start) {
		Queue<Tile> queue = new ArrayDeque<>();
		danger[start.row()][start.column()] = 0;
		queue.add(start);
		while (!queue.isEmpty()) {
			Tile tile = queue.remove();
			for (Direction direction : Direction.values()) {
				Tile next = neighbor(tile, direction);
				int distance = danger[tile.row()][tile.column()] + 1;
				if (!isOpen(next) || danger[next.row()][next.column()] <= distance) continue;
				danger[next.row()][next.column()] = distance;
				queue.add(next);
			}
		}
	}

	private Direction findWay () {
		record Step(Tile tile, Direction first, int distance) {}
		boolean[][] seen = new boolean[Maze.ROWS][Maze.COLUMNS];
		Queue<Step> queue = new ArrayDeque<>();
		Tile start = game.pacMan().tile();
		seen[start.row()][start.column()] = true;
		queue.add(new Step(start, null, 0));
		Step safest = null;
		while (!queue.isEmpty()) {
			Step step = queue.remove();
			if (step.first != null) {
				if (isWorthEating(step.tile)) return step.first;
				if (safest == null || danger(step.tile) > danger(safest.tile)) safest = step;
			}
			for (Direction direction : Direction.values()) {
				Tile next = neighbor(step.tile, direction);
				if (!isOpen(next) || seen[next.row()][next.column()] || danger(next) <= step.distance + CAUTION) continue;
				seen[next.row()][next.column()] = true;
				queue.add(new Step(next, step.first == null ? direction : step.first, step.distance + 1));
			}
		}
		return safest == null ? null : safest.first;
	}

	private boolean isWorthEating (Tile tile) {
		if (game.maze().food(tile.column(), tile.row()) != Food.NONE) return true;
		return game.ghosts().stream().anyMatch(ghost -> ghost.isTouchable() && ghost.isFrightened() && ghost.tile().equals(tile));
	}

	private int danger (Tile tile) {
		return danger[tile.row()][tile.column()];
	}

	private static boolean isOpen (Tile tile) {
		return !Maze.isWall(tile) && !Maze.isGhostHouse(tile);
	}

	private static Tile neighbor (Tile tile, Direction direction) {
		Tile next = tile.neighbor(direction);
		return new Tile(Math.floorMod(next.column(), Maze.COLUMNS), next.row());
	}
}
