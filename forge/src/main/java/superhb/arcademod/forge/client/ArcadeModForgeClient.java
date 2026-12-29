package superhb.arcademod.forge.client;

import java.util.Map;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import superhb.arcademod.client.ArcadeClient;
import superhb.arcademod.client.ArcadeKey;
import superhb.arcademod.client.model.Mesh;
import superhb.arcademod.registry.ArcadeBlocks;

/** Client side of the Forge entry point. A dedicated server never loads this class. */
public final class ArcadeModForgeClient {
	private ArcadeModForgeClient () {}

	public static void init (IEventBus modBus) {
		ArcadeClient.init();
		modBus.addListener((RegisterKeyMappingsEvent event) -> ArcadeKey.register(event::register));
		modBus.addListener((ModelEvent.RegisterGeometryLoaders event) -> event.register(Mesh.TYPE, new MeshGeometry.Loader()));
		modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(ArcadeModForgeClient::setRenderLayers));
		MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent.Post event) -> ArcadeClient.tick());
	}

	@SuppressWarnings("removal")
	private static void setRenderLayers () {
		// This only covers the placed block. Forge draws its item with the layer from the private vanilla map.
		ItemBlockRenderTypes.setRenderLayer(ArcadeBlocks.PRIZE_COUNTER, RenderType.translucent());
		Map<Block, RenderType> itemLayers = ObfuscationReflectionHelper.getPrivateValue(ItemBlockRenderTypes.class, null, "TYPE_BY_BLOCK");
		itemLayers.put(ArcadeBlocks.PRIZE_COUNTER, RenderType.translucent());
	}
}
