package superhb.arcademod.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import superhb.arcademod.ArcadeMod;
import superhb.arcademod.game.ArcadeGame;

/** An actual control press or paddle movement during a game. Optional so 3.0.0 peers can still connect. */
public record MachineInputPayload(int session, String control) implements CustomPacketPayload {
	public static final Type<MachineInputPayload> TYPE = new Type<>(ArcadeMod.id("machine_input"));
	public static final StreamCodec<RegistryFriendlyByteBuf, MachineInputPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, MachineInputPayload::session,
			ByteBufCodecs.stringUtf8(6), MachineInputPayload::control,
			MachineInputPayload::new);

	public boolean appliesTo (ArcadeGame game) {
		return switch (control) {
			case "paddle" -> game == ArcadeGame.PONG;
			case "up", "left", "right" -> game != ArcadeGame.PONG;
			case "down" -> game != ArcadeGame.PONG && game != ArcadeGame.SPACE_INVADERS;
			default -> false;
		};
	}

	@Override
	public Type<MachineInputPayload> type () {
		return TYPE;
	}
}
