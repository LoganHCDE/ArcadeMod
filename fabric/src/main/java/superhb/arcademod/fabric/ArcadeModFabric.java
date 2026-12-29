package superhb.arcademod.fabric;

import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import superhb.arcademod.ArcadeMod;
import superhb.arcademod.network.ArcadeNetwork;
import superhb.arcademod.registry.ArcadeBlocks;
import superhb.arcademod.registry.ArcadeItems;
import superhb.arcademod.registry.ArcadeSounds;
import superhb.arcademod.server.ArcadeServer;

/** Entry point on Fabric and Quilt. */
public final class ArcadeModFabric implements ModInitializer {
	@Override
	public void onInitialize () {
		ArcadeMod.init();

		ArcadeSounds.register(to(BuiltInRegistries.SOUND_EVENT));
		ArcadeBlocks.register(to(BuiltInRegistries.BLOCK));
		ArcadeBlocks.registerEntities(to(BuiltInRegistries.BLOCK_ENTITY_TYPE));
		ArcadeItems.register(to(BuiltInRegistries.ITEM));
		ArcadeItems.registerTab(FabricItemGroup.builder(), to(BuiltInRegistries.CREATIVE_MODE_TAB));

		ArcadeNetwork.registerServerbound(ArcadeModFabric::registerServerbound);
		ArcadeNetwork.registerClientbound(ArcadeModFabric::registerClientbound);

		ServerLifecycleEvents.SERVER_STARTED.register(ArcadeServer::onServerStarted);
		ServerLifecycleEvents.SERVER_STOPPING.register(ArcadeServer::onServerStopping);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> ArcadeServer.onPlayerLeave(handler.player));
	}

	private static <T> BiConsumer<ResourceLocation, T> to (Registry<? super T> registry) {
		return (id, value) -> Registry.register(registry, id, value);
	}

	private static <T extends CustomPacketPayload> void registerServerbound (CustomPacketPayload.Type<T> type, StreamCodec<RegistryFriendlyByteBuf, T> codec, BiConsumer<T, ServerPlayer> handler) {
		PayloadTypeRegistry.playC2S().register(type, codec);
		ServerPlayNetworking.registerGlobalReceiver(type, (payload, context) -> handler.accept(payload, context.player()));
	}

	/** Only the type. The client entry point adds the handler. */
	private static <T extends CustomPacketPayload> void registerClientbound (CustomPacketPayload.Type<T> type, StreamCodec<RegistryFriendlyByteBuf, T> codec, Consumer<T> handler) {
		PayloadTypeRegistry.playS2C().register(type, codec);
	}
}
