package superhb.arcademod.game.pacman;

/** Bonus fruits in the order of the levels they appear in. */
public enum Fruit {
	CHERRY(100), STRAWBERRY(300), PEACH(500), APPLE(700), GRAPES(1000), GALAXIAN(2000), BELL(3000), KEY(5000);

	private final int points;

	Fruit (int points) {
		this.points = points;
	}

	int points () {
		return points;
	}
}
