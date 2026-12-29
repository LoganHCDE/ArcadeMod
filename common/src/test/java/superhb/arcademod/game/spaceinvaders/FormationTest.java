package superhb.arcademod.game.spaceinvaders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import superhb.arcademod.game.spaceinvaders.Formation.Invader;

class FormationTest {
	private static final Invader UPPER_LEFT = new Invader(0, 0);
	private static final Invader UPPER_RIGHT = new Invader(0, Formation.COLUMNS - 1);

	private final Formation formation = new Formation();

	@ParameterizedTest
	@ValueSource(doubles = { 0.75, 1, 2 })
	void descendsOnceAtEachEdgeAndTurnsAround (double speed) {
		advanceUntilDescent(speed);
		assertEquals(Formation.LEFT_EDGE, formation.x(UPPER_LEFT), speed);
		assertEquals(Formation.START_Y + Formation.DESCENT, formation.y(UPPER_LEFT));

		int x = formation.x(UPPER_LEFT);
		for (int i = 0; i < 10; i++) formation.advance(speed);
		assertTrue(formation.x(UPPER_LEFT) > x);
		assertEquals(Formation.START_Y + Formation.DESCENT, formation.y(UPPER_LEFT));

		advanceUntilDescent(speed);
		assertEquals(Formation.RIGHT_EDGE, formation.x(UPPER_RIGHT), speed);
		assertEquals(Formation.START_Y + 2 * Formation.DESCENT, formation.y(UPPER_LEFT));
	}

	@Test
	void doesNotMoveSidewaysWhileDescending () {
		int x = formation.x(UPPER_LEFT);
		do {
			x = formation.x(UPPER_LEFT);
			formation.advance(1);
		} while (formation.y(UPPER_LEFT) == Formation.START_Y);
		assertEquals(x, formation.x(UPPER_LEFT));
	}

	@Test
	void goesFurtherWhenOuterColumnsAreGone () {
		keepOnly(new Invader(2, 3));
		advanceUntilDescent(1);
		assertEquals(Formation.LEFT_EDGE, formation.x(new Invader(2, 3)), 1);
		advanceUntilDescent(1);
		assertEquals(Formation.RIGHT_EDGE, formation.x(new Invader(2, 3)), 1);
	}

	@ParameterizedTest
	@ValueSource(ints = { 0, 1, 2, 3 })
	void everyRowLandsRightAboveTheTank (int row) {
		Invader last = new Invader(row, 0);
		keepOnly(last);
		int ticks = 0;
		while (!formation.advance(2)) {
			assertTrue(formation.y(last) < Formation.LANDING_Y + Formation.DESCENT);
			assertTrue(++ticks < 20_000, "never lands");
		}
		assertTrue(formation.y(last) >= Formation.LANDING_Y);
	}

	@Test
	void deadInvadersDoNotLand () {
		for (int column = 0; column < Formation.COLUMNS; column++) destroy(new Invader(3, column));
		while (formation.y(new Invader(3, 0)) < Formation.LANDING_Y + Formation.DESCENT) assertFalse(formation.advance(2));
	}

	@Test
	void shotDestroysOneInvader () {
		Invader target = new Invader(1, 4);
		assertTrue(formation.destroyAt(formation.x(target) + 7, formation.y(target) - 7));
		assertFalse(formation.invaders().contains(target));
		assertNull(formation.find(Formation.COLUMNS + 4));
		assertEquals(Formation.ROWS * Formation.COLUMNS - 1, formation.invaders().size());
		assertFalse(formation.destroyAt(formation.x(target), formation.y(target)));
	}

	@Test
	void shotPassesBetweenColumns () {
		assertFalse(formation.destroyAt(formation.x(UPPER_LEFT) + Formation.SPACING / 2, formation.y(UPPER_LEFT)));
	}

	private void advanceUntilDescent (double speed) {
		int y = formation.y(UPPER_LEFT);
		for (int i = 0; i < 1000 && formation.y(UPPER_LEFT) == y; i++) formation.advance(speed);
	}

	private void keepOnly (Invader survivor) {
		for (Invader invader : List.copyOf(formation.invaders())) {
			if (!invader.equals(survivor)) destroy(invader);
		}
	}

	private void destroy (Invader invader) {
		assertTrue(formation.destroyAt(formation.x(invader), formation.y(invader)));
	}
}
