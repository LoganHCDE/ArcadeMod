package superhb.arcademod.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class PrizeListTest {
	private static HolderLookup.Provider registries;

	@BeforeAll
	static void loadRegistries () {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		registries = VanillaRegistries.createLookup();
	}

	private static List<Prize> parse (String entries) {
		return PrizeList.parse((JsonArray)JsonParser.parseString(entries), registries);
	}

	@Test
	void rejectsCostsThatWouldRoundOrWrap () {
		List<Prize> prizes = parse("""
				[
					{"item": "minecraft:diamond", "cost": 1.9},
					{"item": "minecraft:diamond", "cost": 4294967297},
					{"item": "minecraft:diamond", "cost": -4294967295},
					{"item": "minecraft:diamond", "cost": 1e10000},
					{"item": "minecraft:diamond", "cost": 1e9999999999},
					{"item": "minecraft:iron_ingot", "cost": 1},
					{"item": "minecraft:iron_ingot", "cost": 2147483647}
				]""");
		assertEquals(List.of(1, Integer.MAX_VALUE), prizes.stream().map(Prize::cost).toList());
	}

	@Test
	void readsItemsWithComponents () {
		List<Prize> prizes = parse("""
				[
					{"item": "minecraft:diamond", "cost": 128},
					{"item": "minecraft:diamond_sword", "components": {"minecraft:enchantments": {"levels": {"minecraft:sharpness": 5}}}, "cost": 500}
				]""");
		assertEquals(2, prizes.size());
		assertTrue(prizes.get(0).stack().is(Items.DIAMOND));
		assertEquals(128, prizes.get(0).cost());
		assertEquals(1, prizes.get(1).stack().get(DataComponents.ENCHANTMENTS).size());
	}

	@Test
	void skipsOnlyTheEntriesThatAreWrong () {
		List<Prize> prizes = parse("""
				[
					{"item": "missing_mod:thing", "cost": 1},
					{"item": "minecraft:air", "cost": 1},
					{"item": "minecraft:diamond", "cost": 0},
					{"item": "minecraft:diamond", "cost": -5},
					{"item": "minecraft:diamond"},
					{"cost": 5},
					"diamond",
					{"item": "minecraft:ender_pearl", "cost": 16}
				]""");
		assertEquals(1, prizes.size());
		assertTrue(prizes.getFirst().stack().is(Items.ENDER_PEARL));
	}

	@Test
	void skipsAnEntryWithAWrongComponent () {
		List<Prize> prizes = parse("""
				[
					{"item": "minecraft:diamond_sword", "components": {"minecraft:damage": -1, "minecraft:rarity": "epic"}, "cost": 500},
					{"item": "minecraft:diamond_sword", "components": {"minecraft:enchantments": {"levels": {"minecraft:sharpnes": 5}}}, "cost": 500},
					{"item": "minecraft:diamond_sword", "components": {"minecraft:enchantment": {"levels": {"minecraft:sharpness": 5}}}, "cost": 500}
				]""");
		assertEquals(List.of(), prizes);
	}
}
