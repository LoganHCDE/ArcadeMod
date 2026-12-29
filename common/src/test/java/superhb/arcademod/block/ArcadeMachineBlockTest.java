package superhb.arcademod.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.IdentityHashMap;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import superhb.arcademod.ArcadeMod;
import superhb.arcademod.game.ArcadeGame;

class ArcadeMachineBlockTest {
	private static ArcadeMachineBlock machine;

	@BeforeAll
	static void createBlock () throws ReflectiveOperationException {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		// Blocks can only be created while the registry is open, which is over after the bootstrap.
		setRegistryField("frozen", false);
		setRegistryField("unregisteredIntrusiveHolders", new IdentityHashMap<>());
		machine = new ArcadeMachineBlock(ArcadeGame.SNAKE, BlockBehaviour.Properties.of()
				.setId(ResourceKey.create(Registries.BLOCK, ArcadeMod.id("snake_machine"))));
		setRegistryField("unregisteredIntrusiveHolders", null);
		setRegistryField("frozen", true);
	}

	private static void setRegistryField (String name, Object value) throws ReflectiveOperationException {
		Field field = MappedRegistry.class.getDeclaredField(name);
		field.setAccessible(true);
		field.set(BuiltInRegistries.BLOCK, value);
	}

	private static BlockState half (DoubleBlockHalf half, boolean powered) {
		return machine.defaultBlockState().setValue(ArcadeMachineBlock.HALF, half).setValue(ArcadeMachineBlock.POWERED, powered);
	}

	private static BlockState update (BlockState state, Direction direction, BlockState neighbor) {
		BlockPos pos = BlockPos.ZERO;
		return machine.updateShape(state, null, null, pos, direction, pos.relative(direction), neighbor, null);
	}

	@Test
	void halvesShareTheirPower () {
		for (boolean powered : new boolean[] {true, false}) {
			BlockState lower = half(DoubleBlockHalf.LOWER, powered);
			BlockState upper = half(DoubleBlockHalf.UPPER, powered);
			assertEquals(upper, update(half(DoubleBlockHalf.UPPER, !powered), Direction.DOWN, lower));
			assertEquals(lower, update(half(DoubleBlockHalf.LOWER, !powered), Direction.UP, upper));
		}
	}

	@Test
	void halfDisappearsWithoutTheOtherOne () {
		BlockState air = Blocks.AIR.defaultBlockState();
		BlockState lower = half(DoubleBlockHalf.LOWER, true);
		assertTrue(update(lower, Direction.UP, air).isAir());
		assertTrue(update(lower, Direction.UP, lower).isAir());
		assertEquals(lower, update(lower, Direction.NORTH, air));
	}
}
