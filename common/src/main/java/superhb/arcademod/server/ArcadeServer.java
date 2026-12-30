package superhb.arcademod.server;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.SharedConstants;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import superhb.arcademod.block.ArcadeMachineBlock;
import superhb.arcademod.block.PrizeCounterBlock;
import superhb.arcademod.config.ArcadeConfig;
import superhb.arcademod.game.ArcadeGame;
import superhb.arcademod.network.BuyPrizePayload;
import superhb.arcademod.network.CloseMachinePayload;
import superhb.arcademod.network.CoinResultPayload;
import superhb.arcademod.network.MachineActionPayload;
import superhb.arcademod.network.MachineInputPayload;
import superhb.arcademod.network.OpenMachinePayload;
import superhb.arcademod.network.OpenPrizeCounterPayload;
import superhb.arcademod.network.PurchaseResultPayload;
import superhb.arcademod.platform.Platform;
import superhb.arcademod.registry.ArcadeItems;

/** Server side of machines and prize counters. All methods run on the server thread. */
public final class ArcadeServer {
	public static final int MAX_PRIZE_AMOUNT = 64;
	/** How far a player may move away from a block they use, in addition to their reach. */
	private static final double EXTRA_REACH = 4;

	private static final Map<UUID, MachineSession> SESSIONS = new HashMap<>();
	/** Kept when players leave, so that joining again does not reset it. */
	private static final Map<UUID, TicketAllowance> ALLOWANCES = new HashMap<>();
	private static final Map<UUID, GlobalPos> OPEN_COUNTERS = new HashMap<>();
	private static int lastSessionId;
	private static List<Prize> prizes = List.of();

	private ArcadeServer () {}

	public static void onServerStarted (MinecraftServer server) {
		SESSIONS.clear();
		ALLOWANCES.clear();
		OPEN_COUNTERS.clear();
		prizes = PrizeList.load(server.registryAccess());
	}

	/** Called before the world is saved, so refunded coins are not lost. */
	public static void onServerStopping (MinecraftServer server) {
		server.getPlayerList().getPlayers().forEach(ArcadeServer::onPlayerLeave);
	}

	/** Called before the player is saved, so refunded coins are not lost. */
	public static void onPlayerLeave (ServerPlayer player) {
		closeMachine(player);
		OPEN_COUNTERS.remove(player.getUUID());
	}

	public static void openMachine (ServerPlayer player, BlockPos pos, ArcadeGame game) {
		closeMachine(player);
		UUID uuid = player.getUUID();
		OPEN_COUNTERS.remove(uuid);
		boolean coinsRequired = needsCoins(player);
		TicketAllowance allowance = ALLOWANCES.computeIfAbsent(uuid, key -> new TicketAllowance());
		if (++lastSessionId == CloseMachinePayload.PRIZE_COUNTER) lastSessionId++;
		SESSIONS.put(uuid, new MachineSession(lastSessionId, game, positionOf(player, pos), coinsRequired, allowance));
		Platform.INSTANCE.sendToPlayer(player, new OpenMachinePayload(lastSessionId, game, coinsRequired));
	}

	private static boolean needsCoins (ServerPlayer player) {
		return !ArcadeConfig.disableCoins() && !player.isCreative();
	}

	public static void handleMachineAction (MachineActionPayload payload, ServerPlayer player) {
		MachineSession session = SESSIONS.get(player.getUUID());
		// The packet can be late and belong to a machine that the player used before.
		if (session == null || session.id() != payload.session()) return;
		// Not the game time, because the client keeps playing at full speed while the server lags or is frozen.
		long time = Util.getMillis() / SharedConstants.MILLIS_PER_TICK;

		switch (payload.action()) {
			case INSERT_COINS -> {
				if (!session.acceptsCoins() || !checkMachine(player, session)) return;
				boolean accepted = insertCoins(player, session);
				Platform.INSTANCE.sendToPlayer(player, new CoinResultPayload(accepted));
			}
			case START -> {
				if (checkMachine(player, session) && session.start(time)) player.resetLastActionTime();
			}
			case FINISH -> giveTickets(player, session.finish(payload.tickets(), time));
			case CLOSE -> closeMachine(player);
		}
	}

	static boolean insertCoins (ServerPlayer player, MachineSession session) {
		if (!Inventories.take(player, ArcadeItems.COIN, session.game().cost())) return false;
		session.pay();
		player.resetLastActionTime();
		return true;
	}

	/** Games run locally. Only input at the current machine counts towards the server's idle timeout. */
	public static void handleMachineInput (MachineInputPayload input, ServerPlayer player) {
		MachineSession session = SESSIONS.get(player.getUUID());
		if (session == null || session.id() != input.session() || !session.isPlaying()) return;
		if (input.appliesTo(session.game()) && isAtMachine(player, session)) player.resetLastActionTime();
	}

	/** Sends the player away if the machine can't be used anymore. A game that already runs may be finished. */
	private static boolean checkMachine (ServerPlayer player, MachineSession session) {
		if (session.coinsRequired() == needsCoins(player) && isAtMachine(player, session)) return true;
		closeMachine(player);
		Platform.INSTANCE.sendToPlayer(player, new CloseMachinePayload(session.id()));
		return false;
	}

	private static boolean isAtMachine (ServerPlayer player, MachineSession session) {
		if (!canReach(player, session.pos())) return false;
		BlockState state = player.level().getBlockState(session.pos().pos());
		return state.getBlock() instanceof ArcadeMachineBlock block && block.game() == session.game() && ArcadeMachineBlock.isUsable(state);
	}

	private static void closeMachine (ServerPlayer player) {
		MachineSession session = SESSIONS.remove(player.getUUID());
		if (session == null) return;
		int refund = session.close();
		if (refund > 0) Inventories.give(player, new ItemStack(ArcadeItems.COIN), refund);
	}

	private static void giveTickets (ServerPlayer player, int tickets) {
		if (tickets > 0) Inventories.give(player, new ItemStack(ArcadeItems.TICKET), tickets);
	}

	public static void openPrizeCounter (ServerPlayer player, BlockPos pos, Component title) {
		if (prizes.isEmpty()) {
			player.displayClientMessage(Component.translatable("text.arcademod.no_prizes"), true);
			return;
		}
		OPEN_COUNTERS.put(player.getUUID(), positionOf(player, pos));
		Platform.INSTANCE.sendToPlayer(player, new OpenPrizeCounterPayload(title, prizes));
	}

	public static void handleBuyPrize (BuyPrizePayload payload, ServerPlayer player) {
		if (!checkPrizeCounter(player, reply -> Platform.INSTANCE.sendToPlayer(player, reply))) return;
		if (payload.index() < 0 || payload.index() >= prizes.size()) return;
		if (payload.amount() < 1 || payload.amount() > MAX_PRIZE_AMOUNT) return;

		boolean bought = buyPrize(player, prizes.get(payload.index()), payload.amount());
		Platform.INSTANCE.sendToPlayer(player, new PurchaseResultPayload(bought));
	}

	static boolean buyPrize (ServerPlayer player, Prize prize, int amount) {
		long cost = (long)prize.cost() * amount;
		if (cost > Integer.MAX_VALUE || !Inventories.take(player, ArcadeItems.TICKET, (int)cost)) return false;
		Inventories.give(player, prize.stack(), amount);
		player.resetLastActionTime();
		return true;
	}

	private static boolean isAtPrizeCounter (ServerPlayer player) {
		GlobalPos counter = OPEN_COUNTERS.get(player.getUUID());
		return counter != null
				&& canReach(player, counter)
				&& player.level().getBlockState(counter.pos()).getBlock() instanceof PrizeCounterBlock;
	}

	static boolean checkPrizeCounter (ServerPlayer player, java.util.function.Consumer<CloseMachinePayload> close) {
		if (player.containerMenu != player.inventoryMenu) {
			OPEN_COUNTERS.remove(player.getUUID());
			return false;
		}
		if (isAtPrizeCounter(player)) return true;
		// A vanilla close packet could dismiss an unrelated screen by the time it arrives.
		if (OPEN_COUNTERS.remove(player.getUUID()) != null) close.accept(new CloseMachinePayload(CloseMachinePayload.PRIZE_COUNTER));
		return false;
	}

	/** Where a block is that the player uses right now. */
	private static GlobalPos positionOf (ServerPlayer player, BlockPos pos) {
		return GlobalPos.of(player.level().dimension(), pos.immutable());
	}

	/** Spectators can look at the screens that they had open, but not use them. */
	private static boolean canReach (ServerPlayer player, GlobalPos block) {
		return !player.isSpectator() && block.dimension() == player.level().dimension() && player.canInteractWithBlock(block.pos(), EXTRA_REACH);
	}
}
