package superhb.arcademod.registry;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import superhb.arcademod.ArcadeMod;
import superhb.arcademod.block.ArcadeMachineBlock;

/** All items. The fields are set while the loader registers items. */
public final class ArcadeItems {
	/** Everything in the order of the creative tab. */
	private static final List<Item> ITEMS = new ArrayList<>();

	public static Item COIN;
	public static Item TICKET;

	private ArcadeItems () {}

	public static void register (BiConsumer<ResourceLocation, Item> registry) {
		COIN = register(registry, ArcadeMod.id("coin"), Item::new, new Item.Properties());
		TICKET = register(registry, ArcadeMod.id("ticket"), Item::new, new Item.Properties());
		ArcadeBlocks.MACHINES.values().forEach(block -> registerBlockItem(registry, block));
		registerBlockItem(registry, ArcadeBlocks.PRIZE_COUNTER);
		registerBlockItem(registry, ArcadeBlocks.CREEPER_PLUSHIE);
		registerBlockItem(registry, ArcadeBlocks.PIG_PLUSHIE);
	}

	/** @param builder a fresh builder, which some loaders extend with their own options */
	public static void registerTab (CreativeModeTab.Builder builder, BiConsumer<ResourceLocation, CreativeModeTab> registry) {
		registry.accept(ArcadeMod.id("arcade_mod"), builder
				.title(Component.translatable("itemGroup.arcademod"))
				.icon(() -> new ItemStack(COIN))
				.displayItems((parameters, output) -> ITEMS.forEach(output::accept))
				.build());
	}

	private static void registerBlockItem (BiConsumer<ResourceLocation, Item> registry, Block block) {
		register(registry, BuiltInRegistries.BLOCK.getKey(block), properties -> createBlockItem(block, properties), new Item.Properties().useBlockDescriptionPrefix());
	}

	static BlockItem createBlockItem (Block block, Item.Properties properties) {
		// Clear the upper plant first, as doors do, so its removal cannot break the lower half.
		if (block instanceof ArcadeMachineBlock) return new DoubleHighBlockItem(block, properties);
		return new BlockItem(block, properties);
	}

	private static Item register (BiConsumer<ResourceLocation, Item> registry, ResourceLocation id, Function<Item.Properties, Item> factory, Item.Properties properties) {
		Item item = factory.apply(properties.setId(ResourceKey.create(Registries.ITEM, id)));
		registry.accept(id, item);
		ITEMS.add(item);
		return item;
	}
}
