package superhb.arcademod.neoforge;

import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.RegisterEvent;
import superhb.arcademod.ArcadeMod;
import superhb.arcademod.network.ArcadeNetwork;
import superhb.arcademod.network.MachineInputPayload;
import superhb.arcademod.registry.ArcadeBlocks;
import superhb.arcademod.registry.ArcadeItems;
import superhb.arcademod.registry.ArcadeSounds;
import superhb.arcademod.server.ArcadeServer;

/** Entry point on NeoForge. */
@Mod(ArcadeMod.MOD_ID)
public final class ArcadeModNeoForge {
	private static final String NETWORK_VERSION = "1";

	public ArcadeModNeoForge (IEventBus modBus) {
		ArcadeMod.init();
		modBus.addListener(ArcadeModNeoForge::register);
		modBus.addListener(ArcadeModNeoForge::registerPayloads);
		NeoForge.EVENT_BUS.addListener((ServerStartedEvent event) -> ArcadeServer.onServerStarted(event.getServer()));
		NeoForge.EVENT_BUS.addListener((ServerStoppingEvent event) -> ArcadeServer.onServerStopping(event.getServer()));
		NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
			if (event.getEntity() instanceof ServerPlayer player) ArcadeServer.onPlayerLeave(player);
		});
	}

	private static void register (RegisterEvent event) {
		event.register(Registries.SOUND_EVENT, helper -> ArcadeSounds.register(helper::register));
		event.register(Registries.BLOCK, helper -> ArcadeBlocks.register(helper::register));
		event.register(Registries.BLOCK_ENTITY_TYPE, helper -> ArcadeBlocks.registerEntities(helper::register));
		event.register(Registries.ITEM, helper -> ArcadeItems.register(helper::register));
		event.register(Registries.CREATIVE_MODE_TAB, helper -> ArcadeItems.registerTab(CreativeModeTab.builder(), helper::register));
	}

	private static void registerPayloads (RegisterPayloadHandlersEvent event) {
		PayloadRegistrar registrar = event.registrar(NETWORK_VERSION);
		registrar.optional().playToServer(MachineInputPayload.TYPE, MachineInputPayload.CODEC,
				(payload, context) -> ArcadeServer.handleMachineInput(payload, (ServerPlayer)context.player()));
		ArcadeNetwork.registerServerbound(new ArcadeNetwork.Serverbound() {
			@Override
			public <T extends CustomPacketPayload> void register (CustomPacketPayload.Type<T> type, StreamCodec<RegistryFriendlyByteBuf, T> codec, BiConsumer<T, ServerPlayer> handler) {
				registrar.playToServer(type, codec, (payload, context) -> handler.accept(payload, (ServerPlayer)context.player()));
			}
		});
		ArcadeNetwork.registerClientbound(new ArcadeNetwork.Clientbound() {
			@Override
			public <T extends CustomPacketPayload> void register (CustomPacketPayload.Type<T> type, StreamCodec<RegistryFriendlyByteBuf, T> codec, Consumer<T> handler) {
				registrar.playToClient(type, codec, (payload, context) -> handler.accept(payload));
			}
		});
	}
}
