package superhb.arcademod.fabric;

import java.nio.file.Path;
import java.util.function.BiFunction;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import superhb.arcademod.ArcadeMod;
import superhb.arcademod.network.MachineInputPayload;
import superhb.arcademod.platform.Platform;

public final class FabricPlatform implements Platform {
	@Override
	public Path configDir () {
		return FabricLoader.getInstance().getConfigDir();
	}

	@Override
	public String modVersion () {
		return FabricLoader.getInstance().getModContainer(ArcadeMod.MOD_ID).orElseThrow().getMetadata().getVersion().getFriendlyString();
	}

	@Override
	public <T extends BlockEntity> BlockEntityType<T> createBlockEntityType (BiFunction<BlockPos, BlockState, T> factory, Block... blocks) {
		return FabricBlockEntityTypeBuilder.create(factory::apply, blocks).build();
	}

	@Override
	public void sendToPlayer (ServerPlayer player, CustomPacketPayload payload) {
		ServerPlayNetworking.send(player, payload);
	}

	@Override
	public void sendToServer (CustomPacketPayload payload) {
		if (payload instanceof MachineInputPayload && !ClientPlayNetworking.canSend(MachineInputPayload.TYPE)) return;
		ClientPlayNetworking.send(payload);
	}
}
