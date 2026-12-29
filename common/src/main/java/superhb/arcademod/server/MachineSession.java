package superhb.arcademod.server;

import superhb.arcademod.game.ArcadeGame;

/**
 * Tracks what one player paid and earned while using an arcade machine. The client only reports what it wants to do,
 * this class decides whether that is allowed.
 */
final class MachineSession {
	private static final int TICKS_PER_MINUTE = 20 * 60;
	/** Allowance on top of the time based limit, covers rewards that are paid at once such as winning Pong. */
	private static final int BASE_TICKETS = 10;

	private final ArcadeGame game;
	private final boolean coinsRequired;
	private boolean paid;
	private boolean playing;
	private long startedAt;

	MachineSession (ArcadeGame game, boolean coinsRequired) {
		this.game = game;
		this.coinsRequired = coinsRequired;
	}

	ArcadeGame game () {
		return game;
	}

	/** Whether the machine takes coins right now. False while a game runs or when it was already paid for. */
	boolean acceptsCoins () {
		return coinsRequired && !paid && !playing;
	}

	void pay () {
		paid = true;
	}

	/** Uses up the inserted coins and starts a game. Returns false if the player still has to pay. */
	boolean start (long gameTime) {
		if (playing || (coinsRequired && !paid)) return false;
		paid = false;
		playing = true;
		startedAt = gameTime;
		return true;
	}

	/** Ends the running game. Returns how many of the claimed tickets to pay out. */
	int finish (int claimedTickets, long gameTime) {
		if (!playing) return 0;
		playing = false;
		long elapsed = Math.max(0, gameTime - startedAt);
		long limit = BASE_TICKETS + elapsed * game.ticketsPerMinute() / TICKS_PER_MINUTE;
		return (int)Math.clamp(claimedTickets, 0L, limit);
	}

	/** Leaves the machine. Returns the number of coins to give back, which is zero once a game was started. */
	int close () {
		int refund = paid ? game.cost() : 0;
		paid = false;
		playing = false;
		return refund;
	}
}
