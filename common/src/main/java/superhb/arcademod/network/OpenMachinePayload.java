package superhb.arcademod.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import superhb.arcademod.ArcadeMod;
import superhb.arcademod.game.ArcadeGame;

/** Tells the client to show the screen of an arcade machine. The client sends the session back with everything it does there. */
public record OpenMachinePayload(int session, ArcadeGame game, boolean coinsRequired) implements CustomPacketPayload {
	public static final Type<OpenMachinePayload> TYPE = new Type<>(ArcadeMod.id("open_machine"));
	public static final StreamCodec<RegistryFriendlyByteBuf, OpenMachinePayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, OpenMachinePayload::session,
			ArcadeGame.STREAM_CODEC, OpenMachinePayload::game,
			ByteBufCodecs.BOOL, OpenMachinePayload::coinsRequired,
			OpenMachinePayload::new);

	@Override
	public Type<OpenMachinePayload> type () {
		return TYPE;
	}
}
