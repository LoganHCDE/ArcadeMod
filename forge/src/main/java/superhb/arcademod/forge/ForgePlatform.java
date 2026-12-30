package superhb.arcademod.forge;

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
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.network.PacketDistributor;
import superhb.arcademod.ArcadeMod;
import superhb.arcademod.network.MachineInputPayload;
import superhb.arcademod.platform.Platform;

public final class ForgePlatform implements Platform {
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
		ForgeNetwork.CHANNEL.send(payload, PacketDistributor.PLAYER.with(player));
	}

	@Override
	public void sendToServer (CustomPacketPayload payload) {
		if (payload instanceof MachineInputPayload) {
			if (ForgeNetwork.INPUT.isRemotePresent(Minecraft.getInstance().getConnection().getConnection())) {
				ForgeNetwork.INPUT.send(payload, PacketDistributor.SERVER.noArg());
			}
			return;
		}
		ForgeNetwork.CHANNEL.send(payload, PacketDistributor.SERVER.noArg());
	}
}
