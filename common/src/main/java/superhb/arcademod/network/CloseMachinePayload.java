package superhb.arcademod.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import superhb.arcademod.ArcadeMod;

/** Tells the client to leave a machine that the player can no longer use, for example because it was broken. */
public record CloseMachinePayload(int session) implements CustomPacketPayload {
	/** Prize counters have no machine session. Reserve zero so a late reply cannot close a game. */
	public static final int PRIZE_COUNTER = 0;
	public static final Type<CloseMachinePayload> TYPE = new Type<>(ArcadeMod.id("close_machine"));
	public static final StreamCodec<RegistryFriendlyByteBuf, CloseMachinePayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, CloseMachinePayload::session,
			CloseMachinePayload::new);

	@Override
	public Type<CloseMachinePayload> type () {
		return TYPE;
	}
}
