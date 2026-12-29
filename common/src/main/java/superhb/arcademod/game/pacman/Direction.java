package superhb.arcademod.game.pacman;

/** Ghosts that have two equally good ways to go take the one that comes first here. */
public enum Direction {
	DOWN(0, 1), UP(0, -1), RIGHT(1, 0), LEFT(-1, 0);

	final int dx;
	final int dy;

	Direction (int dx, int dy) {
		this.dx = dx;
		this.dy = dy;
	}

	boolean isHorizontal () {
		return dx != 0;
	}

	Direction opposite () {
		return switch (this) {
			case DOWN -> UP;
			case UP -> DOWN;
			case RIGHT -> LEFT;
			case LEFT -> RIGHT;
		};
	}
}
