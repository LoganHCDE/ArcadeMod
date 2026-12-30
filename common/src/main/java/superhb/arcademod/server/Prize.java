package superhb.arcademod.server;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.math.BigDecimal;
import java.util.List;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** An item sold by the prize counter and its price in tickets. */
public record Prize(ItemStack stack, int cost) {
	// POSITIVE_INT checks the number after conversion, so 4294967297 would cost one ticket.
	private static final Codec<Integer> COST = Codec.of(ExtraCodecs.POSITIVE_INT, Codec.PASSTHROUGH.flatMap(value ->
			value.asNumber().flatMap(number -> {
				try {
					int cost = new BigDecimal(number.toString()).intValueExact();
					if (cost > 0) return DataResult.success(cost);
				} catch (ArithmeticException | NumberFormatException e) {
					// Outside the integer range or not a whole number.
				}
				return DataResult.error(() -> "Expected a positive whole number of tickets");
			})));

	/** Format of an entry in the prize list: {@code {"item": id, "components": {...}, "cost": tickets}}. */
	public static final Codec<Prize> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Item.CODEC.fieldOf("item").forGetter(prize -> prize.stack.getItemHolder()),
			DataComponentPatch.CODEC.optionalFieldOf("components", DataComponentPatch.EMPTY).forGetter(prize -> prize.stack.getComponentsPatch()),
			COST.fieldOf("cost").forGetter(Prize::cost)
	).apply(instance, (item, components, cost) -> new Prize(new ItemStack(item, 1, components), cost)));

	public static final StreamCodec<RegistryFriendlyByteBuf, Prize> STREAM_CODEC = StreamCodec.composite(
			ItemStack.STREAM_CODEC, Prize::stack,
			ByteBufCodecs.VAR_INT, Prize::cost,
			Prize::new);
	public static final StreamCodec<RegistryFriendlyByteBuf, List<Prize>> LIST_STREAM_CODEC = STREAM_CODEC.apply(ByteBufCodecs.list());
}
