package superhb.arcademod.fabric.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import superhb.arcademod.client.ArcadeKey;

/**
 * The game gives every key to a single action. The machines look up their controls themselves, so they stay out of it. Otherwise
 * a player who binds them to WASD can't walk anymore. Forge and NeoForge let actions share a key.
 */
@Mixin(KeyMapping.class)
abstract class KeyMappingMixin {
	@WrapWithCondition(method = "resetMapping", at = @At(value = "INVOKE", target = "Ljava/util/Map;put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"))
	private static boolean arcademod$leaveKeyToOthers (Map<Object, Object> actions, Object key, Object action) {
		return !ArcadeKey.isControl((KeyMapping)action);
	}
}
