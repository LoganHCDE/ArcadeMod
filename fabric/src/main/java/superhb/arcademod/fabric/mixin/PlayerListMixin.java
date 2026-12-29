package superhb.arcademod.fabric.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import superhb.arcademod.server.ArcadeServer;

/** Fabric's own disconnect event comes from a network thread, so the player could already be saved without the refunded coins. */
@Mixin(PlayerList.class)
abstract class PlayerListMixin {
	@Inject(method = "remove", at = @At("HEAD"))
	private void arcademod$onPlayerLeave (ServerPlayer player, CallbackInfo info) {
		ArcadeServer.onPlayerLeave(player);
	}
}
