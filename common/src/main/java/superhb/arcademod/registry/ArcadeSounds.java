package superhb.arcademod.registry;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import superhb.arcademod.ArcadeMod;

public final class ArcadeSounds {
	private static final List<SoundEvent> SOUNDS = new ArrayList<>();

	public static final SoundEvent INSERT_COIN = create("effect.insert");

	public static final SoundEvent TETRIS_THEME = create("theme.tetris");

	public static final SoundEvent PACMAN_INTRO = create("theme.pacman");
	public static final SoundEvent PACMAN_SIREN = create("theme.pacman_siren");
	public static final SoundEvent PACMAN_FRIGHT = create("theme.pacman_fright");
	public static final SoundEvent PACMAN_EAT = create("theme.pacman_eat");
	/** The six parts of the "waka waka" sound, played in order while Pac-Man eats. */
	public static final List<SoundEvent> PACMAN_WAKA = List.of(
			create("effect.pacman_waka_1"),
			create("effect.pacman_waka_2"),
			create("effect.pacman_waka_3"),
			create("effect.pacman_waka_4"),
			create("effect.pacman_waka_5"),
			create("effect.pacman_waka_6"));
	public static final SoundEvent PACMAN_DEATH = create("effect.pacman_death");
	public static final SoundEvent PACMAN_FRUIT = create("effect.pacman_fruit");
	public static final SoundEvent PACMAN_GHOST = create("effect.pacman_ghost");
	public static final SoundEvent PACMAN_LIFE = create("effect.pacman_life");

	public static final SoundEvent SPACE_INVADERS_THEME = create("theme.spaceinvaders");
	public static final SoundEvent SPACE_INVADERS_SHOOT = create("effect.spaceinvaders_shoot");
	public static final SoundEvent SPACE_INVADERS_EXPLODE = create("effect.spaceinvaders_explode");
	public static final SoundEvent SPACE_INVADERS_DESTROYED = create("effect.spaceinvaders_destroyed");

	public static final SoundEvent PONG_HIT = create("effect.pong_hit");
	public static final SoundEvent PONG_MISS = create("effect.pong_miss");
	public static final SoundEvent PONG_WALL = create("effect.pong_wall");

	private ArcadeSounds () {}

	public static void register (BiConsumer<ResourceLocation, SoundEvent> registry) {
		SOUNDS.forEach(sound -> registry.accept(sound.location(), sound));
	}

	private static SoundEvent create (String name) {
		SoundEvent sound = SoundEvent.createVariableRangeEvent(ArcadeMod.id(name));
		SOUNDS.add(sound);
		return sound;
	}
}
