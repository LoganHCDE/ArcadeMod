package superhb.arcademod.block;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import superhb.arcademod.config.ArcadeConfig;
import superhb.arcademod.game.ArcadeGame;
import superhb.arcademod.server.ArcadeServer;

/** A two blocks tall arcade machine. It lights up while it receives a redstone signal. */
public class ArcadeMachineBlock extends HorizontalDirectionalBlock {
	public static final MapCodec<ArcadeMachineBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			ArcadeGame.CODEC.fieldOf("game").forGetter(ArcadeMachineBlock::game),
			propertiesCodec()
	).apply(instance, ArcadeMachineBlock::new));
	public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
	public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

	private static final int POWERED_LIGHT = 10;

	// The back of the machine is flush with the block behind it.
	private static final VoxelShape NORTH_SHAPE = Block.box(1, 0, 0, 15, 16, 14);
	private static final VoxelShape SOUTH_SHAPE = Block.box(1, 0, 2, 15, 16, 16);
	private static final VoxelShape WEST_SHAPE = Block.box(0, 0, 1, 14, 16, 15);
	private static final VoxelShape EAST_SHAPE = Block.box(2, 0, 1, 16, 16, 15);

	private final ArcadeGame game;

	public ArcadeMachineBlock (ArcadeGame game, Properties properties) {
		super(properties);
		this.game = game;
		registerDefaultState(stateDefinition.any()
				.setValue(FACING, Direction.NORTH)
				.setValue(HALF, DoubleBlockHalf.LOWER)
				.setValue(POWERED, false));
	}

	public static int lightLevel (BlockState state) {
		return state.getValue(POWERED) ? POWERED_LIGHT : 0;
	}

	/** Whether the machine has power or does not need it. */
	public static boolean isUsable (BlockState state) {
		return !ArcadeConfig.requireRedstone() || state.getValue(POWERED);
	}

	public ArcadeGame game () {
		return game;
	}

	@Override
	protected MapCodec<ArcadeMachineBlock> codec () {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition (StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, HALF, POWERED);
	}

	@Override
	protected InteractionResult useWithoutItem (BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (player instanceof ServerPlayer serverPlayer) {
			if (isUsable(state)) {
				ArcadeServer.openMachine(serverPlayer, pos, game);
			} else {
				player.displayClientMessage(Component.translatable("text.arcademod.no_power"), true);
			}
		}
		return InteractionResult.SUCCESS;
	}

	@Nullable
	@Override
	public BlockState getStateForPlacement (BlockPlaceContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		BlockPos above = pos.above();
		if (pos.getY() >= level.getMaxY() || !level.getBlockState(above).canBeReplaced(context)) return null;
		return defaultBlockState()
				.setValue(FACING, context.getHorizontalDirection())
				.setValue(POWERED, level.hasNeighborSignal(pos) || level.hasNeighborSignal(above));
	}

	@Override
	public void setPlacedBy (Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
		level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
	}

	/** Removes this half when the other one is gone and copies its power, since a signal may only reach one of them. */
	@Override
	protected BlockState updateShape (BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
		if (direction == directionToOtherHalf(state)) {
			boolean complete = neighbor.is(this) && neighbor.getValue(HALF) != state.getValue(HALF);
			return complete ? state.setValue(POWERED, neighbor.getValue(POWERED)) : Blocks.AIR.defaultBlockState();
		}
		return super.updateShape(state, level, ticks, pos, direction, neighborPos, neighbor, random);
	}

	/** Only the lower half drops the machine, so it must not drop when a player who gets no drops breaks the upper half. */
	@Override
	public BlockState playerWillDestroy (Level level, BlockPos pos, BlockState state, Player player) {
		if (!level.isClientSide && (player.isCreative() || !player.hasCorrectToolForDrops(state))) {
			removeLowerHalfWithoutDrop(level, pos, state, player);
		}
		return super.playerWillDestroy(level, pos, state, player);
	}

	private void removeLowerHalfWithoutDrop (Level level, BlockPos pos, BlockState state, Player player) {
		if (state.getValue(HALF) != DoubleBlockHalf.UPPER) return;
		BlockPos below = pos.below();
		BlockState lower = level.getBlockState(below);
		if (!lower.is(this) || lower.getValue(HALF) != DoubleBlockHalf.LOWER) return;
		level.setBlock(below, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
		level.levelEvent(player, LevelEvent.PARTICLES_DESTROY_BLOCK, below, Block.getId(lower));
	}

	@Override
	protected void neighborChanged (BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
		boolean powered = level.hasNeighborSignal(pos) || level.hasNeighborSignal(pos.relative(directionToOtherHalf(state)));
		if (!defaultBlockState().is(block) && powered != state.getValue(POWERED)) {
			level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_CLIENTS);
		}
	}

	private static Direction directionToOtherHalf (BlockState state) {
		return state.getValue(HALF) == DoubleBlockHalf.LOWER ? Direction.UP : Direction.DOWN;
	}

	@Override
	protected VoxelShape getShape (BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return switch (state.getValue(FACING)) {
			case SOUTH -> SOUTH_SHAPE;
			case WEST -> WEST_SHAPE;
			case EAST -> EAST_SHAPE;
			default -> NORTH_SHAPE;
		};
	}

	@Override
	protected boolean isPathfindable (BlockState state, PathComputationType type) {
		return false;
	}
}
