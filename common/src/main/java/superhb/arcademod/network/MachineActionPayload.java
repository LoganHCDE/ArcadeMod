package superhb.arcademod.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.util.ByIdMap;
import superhb.arcademod.ArcadeMod;

/** What the player does at the machine they opened. Tickets are only used by {@link Action#FINISH}. */
public record MachineActionPayload(Action action, int tickets) implements CustomPacketPayload {
	public static final Type<MachineActionPayload> TYPE = new Type<>(ArcadeMod.id("machine_action"));
	public static final StreamCodec<RegistryFriendlyByteBuf, MachineActionPayload> CODEC = StreamCodec.composite(
			Action.STREAM_CODEC, MachineActionPayload::action,
			ByteBufCodecs.VAR_INT, MachineActionPayload::tickets,
			MachineActionPayload::new);

	public MachineActionPayload (Action action) {
		this(action, 0);
	}

	@Override
	public Type<MachineActionPayload> type () {
		return TYPE;
	}

	public enum Action {
		INSERT_COINS, START, FINISH, CLOSE;

		static final StreamCodec<ByteBuf, Action> STREAM_CODEC = ByteBufCodecs.idMapper(
				ByIdMap.continuous(Action::ordinal, values(), ByIdMap.OutOfBoundsStrategy.CLAMP), Action::ordinal);
	}
}
