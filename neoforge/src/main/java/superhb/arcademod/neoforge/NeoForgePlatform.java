package superhb.arcademod.neoforge;

import java.nio.file.Path;
import java.util.Set;
import java.util.function.BiFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.NetworkRegistry;
import superhb.arcademod.ArcadeMod;
import superhb.arcademod.network.MachineInputPayload;
import superhb.arcademod.platform.Platform;

public final class NeoForgePlatform implements Platform {
	@Override
	public Path configDir () {
		return FMLPaths.CONFIGDIR.get();
	}

	@Override
	public String modVersion () {
		return ModList.get().getModContainerById(ArcadeMod.MOD_ID).orElseThrow().getModInfo().getVersion().toString();
	}

	@Override
	public <T extends BlockEntity> BlockEntityType<T> createBlockEntityType (BiFunction<BlockPos, BlockState, T> factory, Block... blocks) {
		return new BlockEntityType<>(factory::apply, Set.of(blocks));
	}

	@Override
	public void sendToPlayer (ServerPlayer player, CustomPacketPayload payload) {
		PacketDistributor.sendToPlayer(player, payload);
	}

	@Override
	public void sendToServer (CustomPacketPayload payload) {
		if (payload instanceof MachineInputPayload && !NetworkRegistry.hasChannel(Minecraft.getInstance().getConnection(), MachineInputPayload.TYPE.id())) return;
		PacketDistributor.sendToServer(payload);
	}
}
