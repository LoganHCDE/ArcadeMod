package superhb.arcademod.server;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;

/** Takes items from and gives items to players. */
final class Inventories {
	private Inventories () {}

	/** Removes the items if the player has enough of them. Otherwise nothing is taken. */
	static boolean take (ServerPlayer player, Item item, int count) {
		Inventory inventory = player.getInventory();
		if (inventory.countItem(item) < count) return false;
		int remaining = count;
		for (int slot = 0; slot < inventory.getContainerSize() && remaining > 0; slot++) {
			ItemStack stack = inventory.getItem(slot);
			if (!stack.is(item)) continue;
			int taken = Math.min(remaining, stack.getCount());
			inventory.removeItem(slot, taken);
			remaining -= taken;
		}
		player.containerMenu.broadcastChanges();
		return true;
	}

	/** Gives the items, split into valid stacks. They are dropped if they don't fit or if a dead player would lose them. */
	static void give (ServerPlayer player, ItemStack prototype, int count) {
		boolean losesInventory = player.isDeadOrDying() && !player.serverLevel().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY);
		int remaining = count;
		while (remaining > 0) {
			int size = Math.min(remaining, prototype.getMaxStackSize());
			ItemStack stack = prototype.copyWithCount(size);
			if (losesInventory) player.drop(stack, true, false);
			else player.getInventory().placeItemBackInInventory(stack);
			remaining -= size;
		}
		player.containerMenu.broadcastChanges();
	}
}
