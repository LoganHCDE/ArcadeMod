package superhb.arcademod.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import superhb.arcademod.ArcadeMod;

/** Answers an attempt to insert coins. */
public record CoinResultPayload(boolean accepted) implements CustomPacketPayload {
	public static final Type<CoinResultPayload> TYPE = new Type<>(ArcadeMod.id("coin_result"));
	public static final StreamCodec<RegistryFriendlyByteBuf, CoinResultPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.BOOL, CoinResultPayload::accepted,
			CoinResultPayload::new);

	@Override
	public Type<CoinResultPayload> type () {
		return TYPE;
	}
}
