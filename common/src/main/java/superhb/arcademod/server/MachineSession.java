package superhb.arcademod.server;

import net.minecraft.core.GlobalPos;
import superhb.arcademod.game.ArcadeGame;

/**
 * Tracks what one player paid and earned while using an arcade machine. The client only reports what it wants to do,
 * this class decides whether that is allowed.
 */
final class MachineSession {
	private final int id;
	private final ArcadeGame game;
	private final GlobalPos pos;
	private final boolean coinsRequired;
	private final TicketAllowance allowance;
	private boolean paid;
	private boolean playing;

	/** @param id tells the packets for this session apart from late ones for an earlier session of the same player */
	MachineSession (int id, ArcadeGame game, GlobalPos pos, boolean coinsRequired, TicketAllowance allowance) {
		this.id = id;
		this.game = game;
		this.pos = pos;
		this.coinsRequired = coinsRequired;
		this.allowance = allowance;
	}

	int id () {
		return id;
	}

	ArcadeGame game () {
		return game;
	}

	/** Where the machine is. */
	GlobalPos pos () {
		return pos;
	}

	boolean coinsRequired () {
		return coinsRequired;
	}

	boolean isPlaying () {
		return playing;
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
		allowance.startGame(gameTime, game.ticketsPerMinute());
		return true;
	}

	/** Ends the running game. Returns how many of the claimed tickets to pay out. */
	int finish (int claimedTickets, long gameTime) {
		if (!playing) return 0;
		playing = false;
		return allowance.claim(claimedTickets, gameTime, game.ticketsPerMinute());
	}

	/** Leaves the machine. Returns the number of coins to give back, which is zero once a game was started. */
	int close () {
		int refund = paid ? game.cost() : 0;
		paid = false;
		playing = false;
		return refund;
	}
}
