package superhb.arcademod.block;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A stuffed mob that makes a sound when it is squeezed. */
public class PlushieBlock extends HorizontalDirectionalBlock {
	public static final MapCodec<PlushieBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			BuiltInRegistries.SOUND_EVENT.byNameCodec().fieldOf("sound").forGetter(block -> block.sound),
			ExtraCodecs.intRange(1, 16).fieldOf("height").forGetter(block -> block.height),
			propertiesCodec()
	).apply(instance, PlushieBlock::new));

	private final SoundEvent sound;
	private final int height;
	private final VoxelShape shape;

	/** @param height height of the plushie in pixels */
	public PlushieBlock (SoundEvent sound, int height, Properties properties) {
		super(properties);
		this.sound = sound;
		this.height = height;
		shape = Block.box(5, 0, 5, 11, height, 11);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	@Override
	protected MapCodec<PlushieBlock> codec () {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition (StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	@Override
	public BlockState getStateForPlacement (BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
	}

	@Override
	protected InteractionResult useWithoutItem (BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		level.playSound(player, pos, sound, SoundSource.BLOCKS, 1, 1);
		return InteractionResult.SUCCESS;
	}

	@Override
	protected VoxelShape getShape (BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return shape;
	}

	@Override
	protected boolean isPathfindable (BlockState state, PathComputationType type) {
		return false;
	}
}
