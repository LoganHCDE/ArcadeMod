package superhb.arcademod.client;

import net.minecraft.client.Minecraft;
import superhb.arcademod.client.game.PacManScreen;
import superhb.arcademod.client.game.PongScreen;
import superhb.arcademod.client.game.SnakeScreen;
import superhb.arcademod.client.game.SpaceInvadersScreen;
import superhb.arcademod.client.game.TetrisScreen;
import superhb.arcademod.client.gui.ArcadeScreen;
import superhb.arcademod.client.gui.PrizeCounterScreen;
import superhb.arcademod.network.CloseMachinePayload;
import superhb.arcademod.network.CoinResultPayload;
import superhb.arcademod.network.OpenMachinePayload;
import superhb.arcademod.network.OpenPrizeCounterPayload;
import superhb.arcademod.network.PurchaseResultPayload;

/** Handles packets from the server on the render thread. */
public final class ClientPayloadHandler {
	private ClientPayloadHandler () {}

	public static void openMachine (OpenMachinePayload payload) {
		Minecraft.getInstance().setScreen(switch (payload.game()) {
			case SNAKE -> new SnakeScreen(payload);
			case TETRIS -> new TetrisScreen(payload);
			case PACMAN -> new PacManScreen(payload);
			case PONG -> new PongScreen(payload);
			case SPACE_INVADERS -> new SpaceInvadersScreen(payload);
		});
	}

	public static void closeMachine (CloseMachinePayload payload) {
		var current = Minecraft.getInstance().screen;
		if (payload.session() == CloseMachinePayload.PRIZE_COUNTER) {
			if (current instanceof PrizeCounterScreen counter && counter.hasPendingPurchase()) counter.onClose();
		} else if (current instanceof ArcadeScreen screen && screen.session() == payload.session()) screen.onClose();
	}

	public static void coinResult (CoinResultPayload payload) {
		if (Minecraft.getInstance().screen instanceof ArcadeScreen screen) screen.onCoinResult(payload.accepted());
	}

	public static void openPrizeCounter (OpenPrizeCounterPayload payload) {
		Minecraft.getInstance().setScreen(new PrizeCounterScreen(payload.title(), payload.prizes()));
	}

	public static void purchaseResult (PurchaseResultPayload payload) {
		if (Minecraft.getInstance().screen instanceof PrizeCounterScreen screen) screen.onPurchaseResult(payload.bought());
	}
}
