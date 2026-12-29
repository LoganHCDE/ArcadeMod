package superhb.arcademod.forge;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.RegisterEvent;
import superhb.arcademod.ArcadeMod;
import superhb.arcademod.forge.client.ArcadeModForgeClient;
import superhb.arcademod.registry.ArcadeBlocks;
import superhb.arcademod.registry.ArcadeItems;
import superhb.arcademod.registry.ArcadeSounds;
import superhb.arcademod.server.ArcadeServer;

/** Entry point on Forge. */
@Mod(ArcadeMod.MOD_ID)
public final class ArcadeModForge {
	public ArcadeModForge (FMLJavaModLoadingContext context) {
		ArcadeMod.init();
		ForgeNetwork.init();
		IEventBus modBus = context.getModEventBus();
		modBus.addListener(ArcadeModForge::register);
		MinecraftForge.EVENT_BUS.addListener((ServerStartedEvent event) -> ArcadeServer.onServerStarted(event.getServer()));
		MinecraftForge.EVENT_BUS.addListener((ServerStoppingEvent event) -> ArcadeServer.onServerStopping(event.getServer()));
		MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
			if (event.getEntity() instanceof ServerPlayer player) ArcadeServer.onPlayerLeave(player);
		});
		if (FMLEnvironment.dist.isClient()) ArcadeModForgeClient.init(modBus);
	}

	private static void register (RegisterEvent event) {
		event.register(Registries.SOUND_EVENT, helper -> ArcadeSounds.register(helper::register));
		event.register(Registries.BLOCK, helper -> ArcadeBlocks.register(helper::register));
		event.register(Registries.BLOCK_ENTITY_TYPE, helper -> ArcadeBlocks.registerEntities(helper::register));
		event.register(Registries.ITEM, helper -> ArcadeItems.register(helper::register));
		event.register(Registries.CREATIVE_MODE_TAB, helper -> ArcadeItems.registerTab(CreativeModeTab.builder(), helper::register));
	}
}
