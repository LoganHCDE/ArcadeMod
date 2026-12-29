package superhb.arcademod.game;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;

/** Every game that has an arcade machine. */
public enum ArcadeGame implements StringRepresentable {
	SNAKE("snake", 1, 60),
	TETRIS("tetris", 2, 60),
	PACMAN("pacman", 4, 120),
	PONG("pong", 1, 60),
	SPACE_INVADERS("space_invaders", 4, 60);

	public static final Codec<ArcadeGame> CODEC = StringRepresentable.fromEnum(ArcadeGame::values);
	public static final StreamCodec<ByteBuf, ArcadeGame> STREAM_CODEC = ByteBufCodecs.idMapper(
			ByIdMap.continuous(ArcadeGame::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO), ArcadeGame::ordinal);

	private final String name;
	private final int cost;
	private final int ticketsPerMinute;

	ArcadeGame (String name, int cost, int ticketsPerMinute) {
		this.name = name;
		this.cost = cost;
		this.ticketsPerMinute = ticketsPerMinute;
	}

	@Override
	public String getSerializedName () {
		return name;
	}

	/** Coins needed for one game. */
	public int cost () {
		return cost;
	}

	/**
	 * Most tickets the server pays out per minute of play. Scores are kept by the client, so this is only a sanity
	 * limit against forged packets. It is well above what a very good player can earn.
	 */
	public int ticketsPerMinute () {
		return ticketsPerMinute;
	}

	/** Registry name of the machine block. */
	public String machineId () {
		return name + "_machine";
	}

	/** Translation key of the name of the game. */
	public String translationKey () {
		return "game.arcademod." + name;
	}
}
