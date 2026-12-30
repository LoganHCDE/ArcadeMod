package superhb.arcademod.client;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;
import superhb.arcademod.client.gui.PrizeCounterScreen;
import superhb.arcademod.registry.ArcadeItems;
import superhb.arcademod.server.Prize;

class PrizePriceTest {
	@Test
	void lateFailureCannotMarkAnAffordablePrizeRed () {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		Minecraft client = mock(Minecraft.class);
		client.player = mock(LocalPlayer.class);
		Inventory inventory = mock(Inventory.class);
		when(client.player.getInventory()).thenReturn(inventory);
		when(inventory.countItem(ArcadeItems.TICKET)).thenReturn(1);
		Font text = mock(Font.class);
		GuiGraphics graphics = mock(GuiGraphics.class);
		Prize expensive = new Prize(new ItemStack(Items.DIAMOND), 100);
		Prize cheap = new Prize(new ItemStack(Items.STONE), 1);
		PrizeCounterScreen screen = new PrizeCounterScreen(Component.empty(), List.of(expensive, cheap)) {
			{
				minecraft = client;
				font = text;
			}

			@Override
			public void renderBackground (GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {}
		};

		// Switch to stone before the response to the diamond purchase arrives.
		screen.mouseScrolled(0, 0, 0, -1);
		screen.onPurchaseResult(false);
		screen.render(graphics, 0, 0, 0);
		verify(graphics).drawString(text, Component.translatable("text.arcademod.cost", 1L), 60, 60, 0xFF404040, false);

		screen.mouseScrolled(0, 0, 0, 1);
		screen.onPurchaseResult(false);
		screen.render(graphics, 0, 0, 0);
		verify(graphics).drawString(text, Component.translatable("text.arcademod.cost", 100L), 60, 60, 0xFFFF0000, false);

		when(inventory.countItem(ArcadeItems.TICKET)).thenReturn(100);
		screen.render(graphics, 0, 0, 0);
		verify(graphics).drawString(text, Component.translatable("text.arcademod.cost", 100L), 60, 60, 0xFF404040, false);
	}
}
