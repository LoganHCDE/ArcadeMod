package superhb.arcademod.network;

import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import superhb.arcademod.ArcadeMod;
import superhb.arcademod.server.Prize;

/** Tells the client to show the prize counter and what the server sells there. */
public record OpenPrizeCounterPayload(Component title, List<Prize> prizes) implements CustomPacketPayload {
	public static final Type<OpenPrizeCounterPayload> TYPE = new Type<>(ArcadeMod.id("open_prize_counter"));
	public static final StreamCodec<RegistryFriendlyByteBuf, OpenPrizeCounterPayload> CODEC = StreamCodec.composite(
			ComponentSerialization.STREAM_CODEC, OpenPrizeCounterPayload::title,
			Prize.LIST_STREAM_CODEC, OpenPrizeCounterPayload::prizes,
			OpenPrizeCounterPayload::new);

	@Override
	public Type<OpenPrizeCounterPayload> type () {
		return TYPE;
	}
}
