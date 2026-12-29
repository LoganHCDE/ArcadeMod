package superhb.arcademod.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import superhb.arcademod.game.ArcadeGame;

class MachineSessionTest {
	private static final ArcadeGame GAME = ArcadeGame.TETRIS;
	private static final long MINUTE = 20 * 60;

	private final MachineSession session = new MachineSession(GAME, true);

	private void payAndStart (long time) {
		session.pay();
		assertTrue(session.start(time));
	}

	@Test
	void takesCoinsOnlyOncePerGame () {
		assertTrue(session.acceptsCoins());
		session.pay();
		assertFalse(session.acceptsCoins());
		assertTrue(session.start(0));
		assertFalse(session.acceptsCoins());
		session.finish(0, 1);
		assertTrue(session.acceptsCoins());
	}

	@Test
	void everyGameHasToBePaid () {
		assertFalse(session.start(0));
		payAndStart(0);
		session.finish(0, 1);
		assertFalse(session.start(2));
	}

	@Test
	void freeMachinesStartWithoutCoins () {
		MachineSession free = new MachineSession(GAME, false);
		assertFalse(free.acceptsCoins());
		assertTrue(free.start(0));
		assertEquals(0, free.close());
	}

	@Test
	void runningGameCannotBeStartedAgain () {
		payAndStart(0);
		assertFalse(session.start(MINUTE));
		// The time still counts from the first start.
		assertEquals(10 + GAME.ticketsPerMinute(), session.finish(Integer.MAX_VALUE, MINUTE));
	}

	@Test
	void ticketsAreCappedByPlayTime () {
		payAndStart(100);
		assertEquals(10, session.finish(Integer.MAX_VALUE, 100));
		payAndStart(100);
		assertEquals(10 + GAME.ticketsPerMinute() / 2, session.finish(Integer.MAX_VALUE, 100 + MINUTE / 2));
		payAndStart(100);
		assertEquals(7, session.finish(7, 100 + MINUTE));
	}

	@Test
	void impossibleClaimsPayNothingExtra () {
		payAndStart(100);
		assertEquals(0, session.finish(-5, 200));
		payAndStart(100);
		assertEquals(10, session.finish(1000, 0));
	}

	@Test
	void finishWithoutStartPaysNothing () {
		assertEquals(0, session.finish(5, MINUTE));
		session.pay();
		assertEquals(0, session.finish(5, MINUTE));
		assertEquals(GAME.cost(), session.close());
	}

	@Test
	void finishCannotBeReplayed () {
		payAndStart(0);
		assertEquals(5, session.finish(5, MINUTE));
		assertEquals(0, session.finish(5, MINUTE));
	}

	@Test
	void unusedCoinsAreRefundedOnce () {
		session.pay();
		assertEquals(GAME.cost(), session.close());
		assertEquals(0, session.close());
	}

	@Test
	void startedGameIsNotRefundedOrPaidAfterClosing () {
		payAndStart(0);
		assertEquals(0, session.close());
		assertEquals(0, session.finish(5, MINUTE));
	}
}
