package superhb.arcademod.server;

/**
 * Limits how many tickets a player can earn. The client keeps the score, so this stops a forged one from paying more than a
 * very good player could earn in the same time. It belongs to the player and not to a game, because a cheater could otherwise
 * collect the starting allowance again with every new game.
 */
final class TicketAllowance {
	private static final int TICKS_PER_MINUTE = 20 * 60;
	/** Covers rewards that are paid at once, such as winning Pong. It fills up again over time. */
	private static final long STARTING_TICKETS = 10;

	/** Tickets multiplied with {@link #TICKS_PER_MINUTE}, so that every tick counts. */
	private long available = STARTING_TICKETS * TICKS_PER_MINUTE;
	private long updatedAt;

	/** Only time spent playing can raise the allowance above its starting value. */
	void startGame (long time, int ticketsPerMinute) {
		update(time, ticketsPerMinute);
		available = Math.min(available, STARTING_TICKETS * TICKS_PER_MINUTE);
	}

	/** Uses up the allowance. Returns how many of the claimed tickets to pay out. */
	int claim (int tickets, long time, int ticketsPerMinute) {
		update(time, ticketsPerMinute);
		int granted = (int)Math.clamp(tickets, 0L, available / TICKS_PER_MINUTE);
		available -= (long)granted * TICKS_PER_MINUTE;
		return granted;
	}

	private void update (long time, int ticketsPerMinute) {
		available += Math.max(0, time - updatedAt) * ticketsPerMinute;
		updatedAt = time;
	}
}
