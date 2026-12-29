package superhb.arcademod.platform;

import java.nio.file.Path;
import java.util.ServiceLoader;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** The few things that differ between mod loaders. Implementations are found through {@link ServiceLoader}. */
public interface Platform {
	Platform INSTANCE = ServiceLoader.load(Platform.class, Platform.class.getClassLoader())
			.findFirst()
			.orElseThrow(() -> new IllegalStateException("No Arcade Mod platform implementation found"));

	/** Directory that holds the configuration files of all mods. */
	Path configDir ();

	/** Version of Arcade Mod that is currently running. */
	String modVersion ();

	void sendToPlayer (ServerPlayer player, CustomPacketPayload payload);

	<T extends BlockEntity> BlockEntityType<T> createBlockEntityType (BiFunction<BlockPos, BlockState, T> factory, Block... blocks);

	/** Client only. */
	void sendToServer (CustomPacketPayload payload);
}
