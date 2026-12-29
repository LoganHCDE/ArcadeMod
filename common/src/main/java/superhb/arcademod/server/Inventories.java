package superhb.arcademod.server;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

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

	/** Gives the items, split into valid stacks. What does not fit is dropped at the player's feet. */
	static void give (ServerPlayer player, ItemStack prototype, int count) {
		int remaining = count;
		while (remaining > 0) {
			int size = Math.min(remaining, prototype.getMaxStackSize());
			player.getInventory().placeItemBackInInventory(prototype.copyWithCount(size));
			remaining -= size;
		}
		player.containerMenu.broadcastChanges();
	}
}
