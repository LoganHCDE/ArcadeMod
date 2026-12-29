package superhb.arcademod.registry;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import superhb.arcademod.ArcadeMod;
import superhb.arcademod.block.ArcadeMachineBlock;
import superhb.arcademod.block.PlushieBlock;
import superhb.arcademod.block.PrizeCounterBlock;
import superhb.arcademod.block.PrizeCounterBlockEntity;
import superhb.arcademod.game.ArcadeGame;
import superhb.arcademod.platform.Platform;

/** All blocks. The fields are set while the loader registers blocks. */
public final class ArcadeBlocks {
	private static final Map<ArcadeGame, ArcadeMachineBlock> MACHINES_BY_GAME = new EnumMap<>(ArcadeGame.class);

	public static final Map<ArcadeGame, ArcadeMachineBlock> MACHINES = Collections.unmodifiableMap(MACHINES_BY_GAME);
	public static PrizeCounterBlock PRIZE_COUNTER;
	public static PlushieBlock CREEPER_PLUSHIE;
	public static PlushieBlock PIG_PLUSHIE;

	public static BlockEntityType<PrizeCounterBlockEntity> PRIZE_COUNTER_ENTITY;

	private ArcadeBlocks () {}

	public static void register (BiConsumer<ResourceLocation, Block> registry) {
		for (ArcadeGame game : ArcadeGame.values()) {
			BlockBehaviour.Properties properties = BlockBehaviour.Properties.of()
					.mapColor(MapColor.COLOR_BLACK)
					.strength(1)
					.requiresCorrectToolForDrops()
					.lightLevel(ArcadeMachineBlock::lightLevel)
					.noOcclusion()
					.pushReaction(PushReaction.BLOCK);
			MACHINES_BY_GAME.put(game, register(registry, game.machineId(), p -> new ArcadeMachineBlock(game, p), properties));
		}
		PRIZE_COUNTER = register(registry, "prize_counter", PrizeCounterBlock::new, BlockBehaviour.Properties.of()
				.mapColor(MapColor.METAL)
				.strength(1)
				.requiresCorrectToolForDrops()
				.sound(SoundType.METAL)
				.noOcclusion());
		CREEPER_PLUSHIE = register(registry, "creeper_plushie", p -> new PlushieBlock(SoundEvents.CREEPER_HURT, 13, p), plushie(MapColor.PLANT));
		PIG_PLUSHIE = register(registry, "pig_plushie", p -> new PlushieBlock(SoundEvents.PIG_AMBIENT, 10, p), plushie(MapColor.COLOR_PINK));
	}

	public static void registerEntities (BiConsumer<ResourceLocation, BlockEntityType<?>> registry) {
		PRIZE_COUNTER_ENTITY = Platform.INSTANCE.createBlockEntityType(PrizeCounterBlockEntity::new, PRIZE_COUNTER);
		registry.accept(ArcadeMod.id("prize_counter"), PRIZE_COUNTER_ENTITY);
	}

	private static BlockBehaviour.Properties plushie (MapColor color) {
		return BlockBehaviour.Properties.of()
				.mapColor(color)
				.strength(0.8F)
				.sound(SoundType.WOOL)
				.ignitedByLava()
				.noOcclusion();
	}

	private static <T extends Block> T register (BiConsumer<ResourceLocation, Block> registry, String name, Function<BlockBehaviour.Properties, T> factory, BlockBehaviour.Properties properties) {
		ResourceLocation id = ArcadeMod.id(name);
		T block = factory.apply(properties.setId(ResourceKey.create(Registries.BLOCK, id)));
		registry.accept(id, block);
		return block;
	}
}
