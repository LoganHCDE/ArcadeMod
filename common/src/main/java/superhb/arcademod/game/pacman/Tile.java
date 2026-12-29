package superhb.arcademod.game.pacman;

/** Coordinates of a tile. Targets of ghosts can be outside of the maze. */
record Tile(int column, int row) {
	Tile neighbor (Direction direction) {
		return offset(direction.dx, direction.dy);
	}

	Tile offset (int columns, int rows) {
		return new Tile(column + columns, row + rows);
	}

	int distanceSquared (Tile other) {
		int columns = column - other.column;
		int rows = row - other.row;
		return columns * columns + rows * rows;
	}
}
