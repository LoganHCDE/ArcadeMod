package superhb.arcademod.fabric.client;

import java.util.function.Consumer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.model.loading.v1.UnbakedModelDeserializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import superhb.arcademod.ArcadeMod;
import superhb.arcademod.client.ArcadeClient;
import superhb.arcademod.client.ArcadeKey;
import superhb.arcademod.client.model.Mesh;
import superhb.arcademod.network.ArcadeNetwork;
import superhb.arcademod.registry.ArcadeBlocks;

/** Client entry point on Fabric and Quilt. */
public final class ArcadeModFabricClient implements ClientModInitializer {
	@Override
	public void onInitializeClient () {
		ArcadeClient.init();
		ArcadeKey.register(KeyBindingHelper::registerKeyBinding);
		// New mappings take their keys right away, and the first start has no options file that would set them again.
		KeyMapping.resetMapping();
		ArcadeNetwork.registerClientbound(ArcadeModFabricClient::registerHandler);
		UnbakedModelDeserializer.register(ArcadeMod.id(Mesh.TYPE), MeshModel::read);
		BlockRenderLayerMap.INSTANCE.putBlock(ArcadeBlocks.PRIZE_COUNTER, RenderType.translucent());
		ClientTickEvents.END_CLIENT_TICK.register(client -> ArcadeClient.tick());
	}

	private static <T extends CustomPacketPayload> void registerHandler (CustomPacketPayload.Type<T> type, StreamCodec<RegistryFriendlyByteBuf, T> codec, Consumer<T> handler) {
		ClientPlayNetworking.registerGlobalReceiver(type, (payload, context) -> handler.accept(payload));
	}
}
