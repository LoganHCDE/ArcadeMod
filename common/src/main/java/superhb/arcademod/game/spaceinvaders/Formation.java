package superhb.arcademod.game.spaceinvaders;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import org.jetbrains.annotations.Nullable;

/**
 * The invaders of one wave. They move as one block: sideways until an invader reaches the edge of the board, then down
 * a little and back the other way. Only invaders that are still alive count, so a block that lost its outer columns
 * goes further to the side.
 */
public final class Formation {
	public static final int ROWS = 4;
	public static final int COLUMNS = 8;

	static final int START_X = 52;
	static final int START_Y = 40;
	/** Distance between two neighbors in both directions. */
	static final int SPACING = 16;
	static final int LEFT_EDGE = 16;
	static final int RIGHT_EDGE = 200;
	static final int DESCENT = 3;
	/** An invader that has to go down from here has landed. The next step down would touch the tank. */
	static final int LANDING_Y = 216;
	/** The invaders change their pose at every multiple of this position. */
	private static final int POSE_DISTANCE = 4;

	private final Set<Invader> invaders = new LinkedHashSet<>();
	/** Position of the upper left invader, whether it is alive or not. */
	private double x = START_X;
	private int y = START_Y;
	private int direction = -1;
	private boolean descending;
	private boolean alternatePose;

	Formation () {
		for (int i = 0; i < ROWS * COLUMNS; i++) invaders.add(invaderAt(i));
	}

	private static Invader invaderAt (int index) {
		return new Invader(index / COLUMNS, index % COLUMNS);
	}

	/** Moves all invaders for one tick. Returns true if they landed. */
	boolean advance (double speed) {
		if (descending) {
			if (hasLanded()) return true;
			y += DESCENT;
			direction = -direction;
			descending = false;
		} else {
			descending = isAtEdge();
			x += direction * speed;
		}
		if ((int)x % POSE_DISTANCE == 0) alternatePose = !alternatePose;
		return false;
	}

	private boolean isAtEdge () {
		return invaders.stream().anyMatch(invader -> direction < 0 ? x(invader) <= LEFT_EDGE : x(invader) >= RIGHT_EDGE);
	}

	private boolean hasLanded () {
		return invaders.stream().anyMatch(invader -> y(invader) >= LANDING_Y);
	}

	/** Removes the invader at a position. Returns false if there is none. The invaders are too far apart to hit two. */
	boolean destroyAt (int shotX, int shotY) {
		return invaders.removeIf(invader -> SpaceInvadersGame.touches(shotX, shotY, x(invader), y(invader)));
	}

	/** Returns the invader at an index between 0 and {@code ROWS * COLUMNS}, or null if it is dead. */
	@Nullable
	Invader find (int index) {
		Invader invader = invaderAt(index);
		return invaders.contains(invader) ? invader : null;
	}

	boolean isEmpty () {
		return invaders.isEmpty();
	}

	/** The invaders that are alive. */
	public Set<Invader> invaders () {
		return Collections.unmodifiableSet(invaders);
	}

	public int x (Invader invader) {
		return (int)x + invader.column * SPACING;
	}

	public int y (Invader invader) {
		return y + invader.row * SPACING;
	}

	/** Which of their two poses the invaders show. */
	public boolean isAlternatePose () {
		return alternatePose;
	}

	/** Place of an invader in the formation, counted from the upper left. */
	public record Invader(int row, int column) {}
}
