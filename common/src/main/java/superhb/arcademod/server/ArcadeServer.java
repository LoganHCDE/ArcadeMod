package superhb.arcademod.server;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import superhb.arcademod.block.PrizeCounterBlock;
import superhb.arcademod.config.ArcadeConfig;
import superhb.arcademod.game.ArcadeGame;
import superhb.arcademod.network.BuyPrizePayload;
import superhb.arcademod.network.CoinResultPayload;
import superhb.arcademod.network.MachineActionPayload;
import superhb.arcademod.network.OpenMachinePayload;
import superhb.arcademod.network.OpenPrizeCounterPayload;
import superhb.arcademod.network.PurchaseResultPayload;
import superhb.arcademod.platform.Platform;
import superhb.arcademod.registry.ArcadeItems;

/** Server side of machines and prize counters. All methods run on the server thread. */
public final class ArcadeServer {
	public static final int MAX_PRIZE_AMOUNT = 64;

	private static final Map<UUID, MachineSession> SESSIONS = new HashMap<>();
	private static final Map<UUID, BlockPos> OPEN_COUNTERS = new HashMap<>();
	private static List<Prize> prizes = List.of();

	private ArcadeServer () {}

	public static void onServerStarted (MinecraftServer server) {
		SESSIONS.clear();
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

	public static void openMachine (ServerPlayer player, ArcadeGame game) {
		closeMachine(player);
		boolean coinsRequired = !ArcadeConfig.disableCoins() && !player.isCreative();
		SESSIONS.put(player.getUUID(), new MachineSession(game, coinsRequired));
		Platform.INSTANCE.sendToPlayer(player, new OpenMachinePayload(game, coinsRequired));
	}

	public static void handleMachineAction (MachineActionPayload payload, ServerPlayer player) {
		MachineSession session = SESSIONS.get(player.getUUID());
		if (session == null) return;
		long time = player.serverLevel().getGameTime();

		switch (payload.action()) {
			case INSERT_COINS -> {
				if (!session.acceptsCoins()) return;
				boolean accepted = Inventories.take(player, ArcadeItems.COIN, session.game().cost());
				if (accepted) session.pay();
				Platform.INSTANCE.sendToPlayer(player, new CoinResultPayload(accepted));
			}
			case START -> session.start(time);
			case FINISH -> giveTickets(player, session.finish(payload.tickets(), time));
			case CLOSE -> closeMachine(player);
		}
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
		OPEN_COUNTERS.put(player.getUUID(), pos.immutable());
		Platform.INSTANCE.sendToPlayer(player, new OpenPrizeCounterPayload(title, prizes));
	}

	public static void handleBuyPrize (BuyPrizePayload payload, ServerPlayer player) {
		if (!isAtPrizeCounter(player)) return;
		if (payload.index() < 0 || payload.index() >= prizes.size()) return;
		if (payload.amount() < 1 || payload.amount() > MAX_PRIZE_AMOUNT) return;

		Prize prize = prizes.get(payload.index());
		long cost = (long)prize.cost() * payload.amount();
		boolean bought = cost <= Integer.MAX_VALUE && Inventories.take(player, ArcadeItems.TICKET, (int)cost);
		if (bought) Inventories.give(player, prize.stack(), payload.amount());
		Platform.INSTANCE.sendToPlayer(player, new PurchaseResultPayload(bought));
	}

	private static boolean isAtPrizeCounter (ServerPlayer player) {
		BlockPos pos = OPEN_COUNTERS.get(player.getUUID());
		return pos != null
				&& player.canInteractWithBlock(pos, 4.0)
				&& player.level().getBlockState(pos).getBlock() instanceof PrizeCounterBlock;
	}
}
