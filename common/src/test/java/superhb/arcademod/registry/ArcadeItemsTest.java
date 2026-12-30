package superhb.arcademod.registry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.lang.reflect.Field;
import java.util.IdentityHashMap;
import net.minecraft.SharedConstants;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.junit.jupiter.api.Test;
import superhb.arcademod.ArcadeMod;
import superhb.arcademod.block.ArcadeMachineBlock;
import superhb.arcademod.game.ArcadeGame;

class ArcadeItemsTest {
	@Test
	void machinesMakeRoomForTheirUpperHalf () throws ReflectiveOperationException {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		// Give constructors temporary holders without registering anything in the shared registries.
		Field holders = MappedRegistry.class.getDeclaredField("unregisteredIntrusiveHolders");
		holders.setAccessible(true);
		Field frozen = MappedRegistry.class.getDeclaredField("frozen");
		frozen.setAccessible(true);
		boolean blockFrozen = frozen.getBoolean(BuiltInRegistries.BLOCK);
		boolean itemFrozen = frozen.getBoolean(BuiltInRegistries.ITEM);
		Object blocks = holders.get(BuiltInRegistries.BLOCK);
		Object items = holders.get(BuiltInRegistries.ITEM);
		try {
			frozen.setBoolean(BuiltInRegistries.BLOCK, false);
			frozen.setBoolean(BuiltInRegistries.ITEM, false);
			holders.set(BuiltInRegistries.BLOCK, new IdentityHashMap<>());
			holders.set(BuiltInRegistries.ITEM, new IdentityHashMap<>());
			for (ArcadeGame game : ArcadeGame.values()) {
				var id = ArcadeMod.id(game.machineId());
				ArcadeMachineBlock machine = new ArcadeMachineBlock(game, BlockBehaviour.Properties.of()
						.setId(ResourceKey.create(Registries.BLOCK, id)));
				BlockItem item = ArcadeItems.createBlockItem(machine, new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)));
				assertInstanceOf(DoubleHighBlockItem.class, item);
				assertSame(machine, item.getBlock());
			}
			Item.Properties properties = new Item.Properties().setId(ResourceKey.create(Registries.ITEM, ArcadeMod.id("single")));
			assertEquals(BlockItem.class, ArcadeItems.createBlockItem(Blocks.STONE, properties).getClass());
		} finally {
			holders.set(BuiltInRegistries.ITEM, items);
			holders.set(BuiltInRegistries.BLOCK, blocks);
			frozen.setBoolean(BuiltInRegistries.ITEM, itemFrozen);
			frozen.setBoolean(BuiltInRegistries.BLOCK, blockFrozen);
		}
	}
}
