package superhb.arcademod.forge;

import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.Channel;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.payload.PayloadFlow;
import superhb.arcademod.ArcadeMod;
import superhb.arcademod.network.ArcadeNetwork;
import superhb.arcademod.network.MachineInputPayload;
import superhb.arcademod.server.ArcadeServer;

/** Sends and receives the packets of the mod through a Forge channel. */
final class ForgeNetwork {
	private static final int NETWORK_VERSION = 1;

	static final Channel<CustomPacketPayload> CHANNEL = createChannel();
	// Keep the required 3.0.0 channel unchanged when either peer lacks input reporting.
	static final Channel<CustomPacketPayload> INPUT = ChannelBuilder.named(ArcadeMod.id("input"))
			.networkProtocolVersion(NETWORK_VERSION).optional().payloadChannel().play().serverbound()
			.addMain(MachineInputPayload.TYPE, MachineInputPayload.CODEC,
					(payload, context) -> ArcadeServer.handleMachineInput(payload, context.getSender()))
			.build();

	private ForgeNetwork () {}

	/** Creates the channel, which has to happen while mods are loading. */
	static void init () {}

	private static Channel<CustomPacketPayload> createChannel () {
		PayloadFlow<RegistryFriendlyByteBuf, CustomPacketPayload> serverbound = ChannelBuilder.named(ArcadeMod.id("main"))
				.networkProtocolVersion(NETWORK_VERSION)
				.payloadChannel()
				.play()
				.serverbound();
		addServerbound(serverbound);
		PayloadFlow<RegistryFriendlyByteBuf, CustomPacketPayload> clientbound = serverbound.clientbound();
		addClientbound(clientbound);
		return clientbound.build();
	}

	private static void addServerbound (PayloadFlow<RegistryFriendlyByteBuf, CustomPacketPayload> flow) {
		ArcadeNetwork.registerServerbound(new ArcadeNetwork.Serverbound() {
			@Override
			public <T extends CustomPacketPayload> void register (CustomPacketPayload.Type<T> type, StreamCodec<RegistryFriendlyByteBuf, T> codec, BiConsumer<T, ServerPlayer> handler) {
				flow.addMain(type, codec, (payload, context) -> handler.accept(payload, context.getSender()));
			}
		});
	}

	private static void addClientbound (PayloadFlow<RegistryFriendlyByteBuf, CustomPacketPayload> flow) {
		ArcadeNetwork.registerClientbound(new ArcadeNetwork.Clientbound() {
			@Override
			public <T extends CustomPacketPayload> void register (CustomPacketPayload.Type<T> type, StreamCodec<RegistryFriendlyByteBuf, T> codec, Consumer<T> handler) {
				flow.addMain(type, codec, (payload, context) -> handler.accept(payload));
			}
		});
	}
}
