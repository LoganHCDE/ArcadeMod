package superhb.arcademod.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import superhb.arcademod.ArcadeMod;

/** Answers an attempt to buy a prize. */
public record PurchaseResultPayload(boolean bought) implements CustomPacketPayload {
	public static final Type<PurchaseResultPayload> TYPE = new Type<>(ArcadeMod.id("purchase_result"));
	public static final StreamCodec<RegistryFriendlyByteBuf, PurchaseResultPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.BOOL, PurchaseResultPayload::bought,
			PurchaseResultPayload::new);

	@Override
	public Type<PurchaseResultPayload> type () {
		return TYPE;
	}
}
