package superhb.arcademod.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import superhb.arcademod.ArcadeMod;

/** A small arrow. Its message is only read by the narrator. */
class ArrowButton extends AbstractButton {
	private static final ResourceLocation TEXTURE = ArcadeMod.id("textures/gui/button_arrows.png");

	private final Type type;
	private final Runnable action;

	ArrowButton (int x, int y, Type type, Component message, Runnable action) {
		super(x, y, type.width, type.height, message);
		this.type = type;
		this.action = action;
	}

	@Override
	public void onPress () {
		action.run();
	}

	@Override
	protected void renderWidget (GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		int v = isHoveredOrFocused() ? type.height : 0;
		graphics.blit(RenderType::guiTextured, TEXTURE, getX(), getY(), type.u, v, type.width, type.height, 256, 256);
	}

	@Override
	protected void updateWidgetNarration (NarrationElementOutput output) {
		defaultButtonNarrationText(output);
	}

	enum Type {
		RIGHT(28, 7, 11), LEFT(35, 7, 11), DOWN(42, 11, 7), UP(53, 11, 7);

		private final int u;
		private final int width;
		private final int height;

		Type (int u, int width, int height) {
			this.u = u;
			this.width = width;
			this.height = height;
		}
	}
}
