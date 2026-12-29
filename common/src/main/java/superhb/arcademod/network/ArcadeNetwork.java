package superhb.arcademod.network;

import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import superhb.arcademod.client.ClientPayloadHandler;
import superhb.arcademod.server.ArcadeServer;

/** Lists all packets once. Every loader registers them through its own networking API and calls the handlers on the main thread. */
public final class ArcadeNetwork {
	private ArcadeNetwork () {}

	public static void registerServerbound (Serverbound registrar) {
		registrar.register(MachineActionPayload.TYPE, MachineActionPayload.CODEC, ArcadeServer::handleMachineAction);
		registrar.register(BuyPrizePayload.TYPE, BuyPrizePayload.CODEC, ArcadeServer::handleBuyPrize);
	}

	/** The handlers are lambdas on purpose: a dedicated server must never load {@link ClientPayloadHandler}. */
	public static void registerClientbound (Clientbound registrar) {
		registrar.register(OpenMachinePayload.TYPE, OpenMachinePayload.CODEC, payload -> ClientPayloadHandler.openMachine(payload));
		registrar.register(CloseMachinePayload.TYPE, CloseMachinePayload.CODEC, payload -> ClientPayloadHandler.closeMachine(payload));
		registrar.register(CoinResultPayload.TYPE, CoinResultPayload.CODEC, payload -> ClientPayloadHandler.coinResult(payload));
		registrar.register(OpenPrizeCounterPayload.TYPE, OpenPrizeCounterPayload.CODEC, payload -> ClientPayloadHandler.openPrizeCounter(payload));
		registrar.register(PurchaseResultPayload.TYPE, PurchaseResultPayload.CODEC, payload -> ClientPayloadHandler.purchaseResult(payload));
	}

	@FunctionalInterface
	public interface Serverbound {
		<T extends CustomPacketPayload> void register (CustomPacketPayload.Type<T> type, StreamCodec<RegistryFriendlyByteBuf, T> codec, BiConsumer<T, ServerPlayer> handler);
	}

	@FunctionalInterface
	public interface Clientbound {
		<T extends CustomPacketPayload> void register (CustomPacketPayload.Type<T> type, StreamCodec<RegistryFriendlyByteBuf, T> codec, Consumer<T> handler);
	}
}
