package superhb.arcademod.client.gui;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.ScrollWheelHandler;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.navigation.CommonInputs;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import superhb.arcademod.ArcadeMod;
import superhb.arcademod.network.BuyPrizePayload;
import superhb.arcademod.platform.Platform;
import superhb.arcademod.registry.ArcadeItems;
import superhb.arcademod.server.ArcadeServer;
import superhb.arcademod.server.Prize;

/** Lets the player pick a prize and an amount, and buy it with tickets. */
public class PrizeCounterScreen extends Screen {
	private static final ResourceLocation TEXTURE = ArcadeMod.id("textures/gui/prize_box.png");
	private static final int GUI_WIDTH = 124;
	private static final int GUI_HEIGHT = 74;
	private static final int DARK_GRAY = 0xFF404040;
	private static final int RED = 0xFFFF0000;
	private static final int WHITE = 0xFFFFFFFF;
	private static final int ITEM_SIZE = 16;
	private static final int ITEM_X = 31;
	private static final int ITEM_Y = 29;

	// A partial scroll over one control should not move the other.
	private final ScrollWheelHandler prizeScroll = new ScrollWheelHandler();
	private final ScrollWheelHandler amountScroll = new ScrollWheelHandler();
	private final List<Prize> prizes;
	private final Set<Integer> heldSelectKeys = new HashSet<>();
	private int selected;
	private int amount = 1;
	private boolean notEnoughTickets;
	private int pendingPurchases;
	private int left, top;

	public PrizeCounterScreen (Component title, List<Prize> prizes) {
		super(title);
		this.prizes = prizes;
	}

	@Override
	protected void init () {
		left = (width - GUI_WIDTH) / 2;
		top = (height - GUI_HEIGHT) / 2;
		addRenderableWidget(new ArrowButton(left + 51, top + 32, ArrowButton.Type.RIGHT, Component.translatable("button.arcademod.next_prize"), () -> select(selected + 1)));
		addRenderableWidget(new ArrowButton(left + 20, top + 32, ArrowButton.Type.LEFT, Component.translatable("button.arcademod.previous_prize"), () -> select(selected - 1)));
		addRenderableWidget(new ArrowButton(left + 85, top + 19, ArrowButton.Type.UP, Component.translatable("button.arcademod.more"), () -> changeAmount(1)));
		addRenderableWidget(new ArrowButton(left + 85, top + 48, ArrowButton.Type.DOWN, Component.translatable("button.arcademod.less"), () -> changeAmount(-1)));
		addRenderableWidget(Button.builder(Component.translatable("button.arcademod.buy"), button -> buy())
				.bounds(left + 24, top + GUI_HEIGHT - 25, 30, 20)
				.build());
	}

	private void select (int index) {
		selected = Math.floorMod(index, prizes.size());
		notEnoughTickets = false;
	}

	/** Steps by ten while shift is held. */
	private void changeAmount (int step) {
		amount = Math.clamp(amount + (hasShiftDown() ? step * 10 : step), 1, ArcadeServer.MAX_PRIZE_AMOUNT);
		notEnoughTickets = false;
	}

	private void buy () {
		pendingPurchases++;
		Platform.INSTANCE.sendToServer(new BuyPrizePayload(selected, amount));
	}

	public boolean hasPendingPurchase () {
		return pendingPurchases > 0;
	}

	public void onPurchaseResult (boolean bought) {
		if (pendingPurchases > 0) pendingPurchases--;
		notEnoughTickets = !bought;
	}

	@Override
	public boolean keyPressed (int keyCode, int scanCode, int modifiers) {
		// Only the arrow buttons may repeat. Holding Buy would spend tickets repeatedly.
		if (CommonInputs.selected(keyCode) && !heldSelectKeys.add(keyCode) && getFocused() instanceof Button) return true;
		return super.keyPressed(keyCode, scanCode, modifiers);
	}

	@Override
	public boolean keyReleased (int keyCode, int scanCode, int modifiers) {
		heldSelectKeys.remove(keyCode);
		return super.keyReleased(keyCode, scanCode, modifiers);
	}

	@Override
	public void removed () {
		heldSelectKeys.clear();
	}

	@Override
	public boolean mouseScrolled (double mouseX, double mouseY, double scrollX, double scrollY) {
		if (super.mouseScrolled(mouseX, mouseY, scrollX, scrollY)) return true;
		if (scrollY == 0) return false;
		boolean overPrize = mouseX < left + GUI_WIDTH / 2.0;
		ScrollWheelHandler wheel = overPrize ? prizeScroll : amountScroll;
		int step = Integer.signum(wheel.onMouseScroll(0, scrollY).y);
		if (step == 0) return true;
		if (overPrize) select(selected - step);
		else changeAmount(step);
		return true;
	}

	@Override
	public void renderBackground (GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.renderBackground(graphics, mouseX, mouseY, partialTick);
		graphics.blit(RenderType::guiTextured, TEXTURE, left, top, 0, 0, GUI_WIDTH, GUI_HEIGHT, 256, 256);
	}

	@Override
	public void render (GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		Prize prize = prizes.get(selected);

		drawCentered(graphics, title, width / 2, top + 5, DARK_GRAY);
		drawCentered(graphics, Component.literal(Integer.toString(amount)), left + 91, top + 34, WHITE);
		int tickets = minecraft.player.getInventory().countItem(ArcadeItems.TICKET);
		long price = (long)prize.cost() * amount;
		Component cost = Component.translatable("text.arcademod.cost", price);
		// The reply may be for a different prize or amount.
		int color = notEnoughTickets && tickets < price ? RED : DARK_GRAY;
		graphics.drawString(font, cost, left + 60, top + 60, color, false);

		ItemStack stack = prize.stack();
		int itemX = left + ITEM_X;
		int itemY = top + ITEM_Y;
		graphics.renderItem(stack, itemX, itemY);
		graphics.renderItemDecorations(font, stack, itemX, itemY);
		if (mouseX >= itemX && mouseX < itemX + ITEM_SIZE && mouseY >= itemY && mouseY < itemY + ITEM_SIZE) {
			graphics.renderTooltip(font, stack, mouseX, mouseY);
		}
		renderTicketCount(graphics, tickets);
	}

	private void renderTicketCount (GuiGraphics graphics, int tickets) {
		Component text = Component.translatable("text.arcademod.tickets", tickets);
		graphics.drawCenteredString(font, text, width / 2, top + GUI_HEIGHT + 5, WHITE);
	}

	private void drawCentered (GuiGraphics graphics, Component text, int x, int y, int color) {
		graphics.drawString(font, text, x - font.width(text) / 2, y, color, false);
	}

	@Override
	public boolean isPauseScreen () {
		return false;
	}
}
