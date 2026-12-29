package superhb.arcademod.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import superhb.arcademod.ArcadeMod;

/** What the player does at the machine they opened. Tickets are only used by {@link Action#FINISH}. */
public record MachineActionPayload(int session, Action action, int tickets) implements CustomPacketPayload {
	public static final Type<MachineActionPayload> TYPE = new Type<>(ArcadeMod.id("machine_action"));
	public static final StreamCodec<RegistryFriendlyByteBuf, MachineActionPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, MachineActionPayload::session,
			Action.STREAM_CODEC, MachineActionPayload::action,
			ByteBufCodecs.VAR_INT, MachineActionPayload::tickets,
			MachineActionPayload::new);

	@Override
	public Type<MachineActionPayload> type () {
		return TYPE;
	}

	public enum Action {
		INSERT_COINS, START, FINISH, CLOSE;

		/** An unknown action is an error, which disconnects the player. */
		static final StreamCodec<ByteBuf, Action> STREAM_CODEC = ByteBufCodecs.idMapper(id -> values()[id], Action::ordinal);
	}
}
