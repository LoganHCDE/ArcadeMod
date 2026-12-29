package superhb.arcademod.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import superhb.arcademod.ArcadeMod;

/** Asks the server to sell a prize. The index refers to the list in {@link OpenPrizeCounterPayload}. */
public record BuyPrizePayload(int index, int amount) implements CustomPacketPayload {
	public static final Type<BuyPrizePayload> TYPE = new Type<>(ArcadeMod.id("buy_prize"));
	public static final StreamCodec<RegistryFriendlyByteBuf, BuyPrizePayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, BuyPrizePayload::index,
			ByteBufCodecs.VAR_INT, BuyPrizePayload::amount,
			BuyPrizePayload::new);

	@Override
	public Type<BuyPrizePayload> type () {
		return TYPE;
	}
}
