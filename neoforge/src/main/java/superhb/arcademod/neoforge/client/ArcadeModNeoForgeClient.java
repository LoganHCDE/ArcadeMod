package superhb.arcademod.neoforge.client;

import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;
import superhb.arcademod.ArcadeMod;
import superhb.arcademod.client.ArcadeClient;
import superhb.arcademod.client.ArcadeKey;
import superhb.arcademod.client.model.Mesh;
import superhb.arcademod.registry.ArcadeBlocks;

/** Client entry point on NeoForge. */
@Mod(value = ArcadeMod.MOD_ID, dist = Dist.CLIENT)
public final class ArcadeModNeoForgeClient {
	public ArcadeModNeoForgeClient (IEventBus modBus) {
		ArcadeClient.init();
		modBus.addListener((RegisterKeyMappingsEvent event) -> ArcadeKey.register(event::register));
		modBus.addListener((ModelEvent.RegisterLoaders event) -> event.register(ArcadeMod.id(Mesh.TYPE), MeshModel::read));
		modBus.addListener((FMLClientSetupEvent event) -> setRenderLayer());
		NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> ArcadeClient.tick());
	}

	@SuppressWarnings("deprecation")
	private static void setRenderLayer () {
		ItemBlockRenderTypes.setRenderLayer(ArcadeBlocks.PRIZE_COUNTER, RenderType.translucent());
	}
}
