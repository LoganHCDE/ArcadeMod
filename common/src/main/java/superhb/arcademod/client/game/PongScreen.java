package superhb.arcademod.client.game;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import superhb.arcademod.ArcadeMod;
import superhb.arcademod.client.ArcadeKey;
import superhb.arcademod.client.gui.ArcadeScreen;
import superhb.arcademod.game.pong.PongGame;
import superhb.arcademod.network.OpenMachinePayload;
import superhb.arcademod.registry.ArcadeSounds;

public class PongScreen extends ArcadeScreen {
	private static final int GUI_WIDTH = 252;
	private static final int GUI_HEIGHT = 166;
	/** Distance between the edge of the machine and the field. */
	private static final int BORDER = 8;
	/** The menus are laid out around this point, a bit right of the middle of the machine. */
	private static final int MENU_CENTER = BORDER + GUI_WIDTH / 2;
	private static final int LINE = 10;
	/** Distance between the left edge of the field and the line in its middle that the scores are placed around. */
	private static final int SCORE_CENTER = 120;

	// Texture. The lines of the field are right of the background, the sprites below it.
	private static final int PADDLE_V = GUI_HEIGHT;
	private static final int BALL_U = PongGame.PADDLE_WIDTH;
	private static final int DIGIT_V = PADDLE_V + PongGame.PADDLE_HEIGHT;
	private static final int DIGIT_WIDTH = 12;
	private static final int DIGIT_HEIGHT = 20;
	private static final int WINNER_V = DIGIT_V + DIGIT_HEIGHT;
	private static final int WINNER_WIDTH = 86;
	private static final int LOSER_WIDTH = 65;
	private static final int RESULT_HEIGHT = 17;
	private static final int LOSER_V = WINNER_V + RESULT_HEIGHT;

	private enum Page { MAIN, CONTROLS, SETTINGS, GAME, GAME_OVER }

	private enum Option {
		START("start"), CONTROLS("control"), SETTINGS("setting");

		private final Component label;

		Option (String name) {
			label = Component.translatable("option.arcademod." + name);
		}
	}

	private Page page = Page.MAIN;
	private Option option = Option.START;
	private PongGame pong;

	public PongScreen (OpenMachinePayload machine) {
		super(machine, ArcadeMod.id("textures/gui/pong.png"), 512, GUI_WIDTH, GUI_HEIGHT, 1);
	}

	@Override
	protected void showMainMenu () {
		page = Page.MAIN;
	}

	@Override
	protected int earnedTickets () {
		return pong.tickets();
	}

	@Override
	protected void tickMachine () {
		if (page != Page.GAME) return;
		for (PongGame.Event event : pong.tick()) play(sound(event));
		if (pong.isGameOver()) {
			page = Page.GAME_OVER;
			setCursorVisible(true);
			finishGame();
		}
	}

	private static SoundEvent sound (PongGame.Event event) {
		return switch (event) {
			case WALL -> ArcadeSounds.PONG_WALL;
			case HIT -> ArcadeSounds.PONG_HIT;
			case MISS -> ArcadeSounds.PONG_MISS;
		};
	}

	@Override
	protected void onKeyPressed (ArcadeKey key) {
		switch (page) {
			case MAIN -> {
				if (key == ArcadeKey.UP) option = previous(Option.values(), option);
				if (key == ArcadeKey.DOWN) option = next(Option.values(), option);
				if (key == ArcadeKey.SELECT) openOption();
			}
			case CONTROLS -> {
				if (key == ArcadeKey.LEFT) page = Page.MAIN;
			}
			case SETTINGS -> {
				if (!onVolumeKeyPressed(key) && key == ArcadeKey.LEFT) page = Page.MAIN;
			}
			case GAME -> {}
			case GAME_OVER -> {
				if (key == ArcadeKey.SELECT) returnToMenu();
			}
		}
	}

	private void openOption () {
		switch (option) {
			case START -> {
				pong = new PongGame(createRandom());
				syncPaddle();
				page = Page.GAME;
				setCursorVisible(false);
				startGame();
			}
			case CONTROLS -> page = Page.CONTROLS;
			case SETTINGS -> page = Page.SETTINGS;
		}
	}

	@Override
	protected void init () {
		super.init();
		// Resizing the field does not send a mouse movement.
		if (page == Page.GAME) syncPaddle();
	}

	private void syncPaddle () {
		movePaddle(minecraft.mouseHandler.ypos() * height / minecraft.getWindow().getScreenHeight());
	}

	@Override
	public void mouseMoved (double mouseX, double mouseY) {
		if (page != Page.GAME) return;
		int previous = pong.playerY();
		movePaddle(mouseY);
		if (pong.playerY() != previous) reportInput("paddle");
	}

	/** Moves the top of the player's paddle to a height on the screen. */
	private void movePaddle (double screenY) {
		pong.movePlayer((int)Math.round(toMachine(screenY)) - top - BORDER);
	}

	@Override
	public void removed () {
		setCursorVisible(true);
		super.removed();
	}

	@Override
	protected void renderMachine (GuiGraphics graphics, int mouseX, int mouseY) {
		switch (page) {
			case MAIN -> {
				drawTitle(graphics, getTitle());
				for (Option entry : Option.values()) {
					int y = top + BORDER + GUI_HEIGHT / 2 + (entry.ordinal() - 1) * LINE;
					drawCenteredText(graphics, entry.label, left + MENU_CENTER, y, WHITE);
					if (entry == option) drawRightArrow(graphics, left + MENU_CENTER - 30, y - 2);
				}
			}
			case CONTROLS -> {
				drawCenteredText(graphics, Component.translatable("control.arcademod.mouse.pong"), centerX, top + BORDER + GUI_HEIGHT / 2, WHITE);
				drawBackHint(graphics);
			}
			case SETTINGS -> {
				drawTitle(graphics, Option.SETTINGS.label);
				drawVolume(graphics, left + MENU_CENTER, top + BORDER + GUI_HEIGHT / 2 - 30);
				drawText(graphics, volumeKeyHint(isEditingVolume()), left + BORDER + 2, top + BORDER + GUI_HEIGHT - 33, WHITE);
				drawBackHint(graphics);
			}
			case GAME -> renderField(graphics);
			case GAME_OVER -> {
				renderField(graphics);
				renderResult(graphics);
			}
		}
	}

	private void drawTitle (GuiGraphics graphics, Component title) {
		drawCenteredText(graphics, title, left + MENU_CENTER, top + BORDER + 2, WHITE);
	}

	private void drawBackHint (GuiGraphics graphics) {
		drawText(graphics, keyHint(ArcadeKey.LEFT, "option.arcademod.back"), left + BORDER + 2, top + BORDER + GUI_HEIGHT - 23, WHITE);
	}

	private void renderField (GuiGraphics graphics) {
		int x = left + BORDER;
		int y = top + BORDER;
		int middle = x + SCORE_CENTER;
		draw(graphics, x, y, GUI_WIDTH, 0, PongGame.FIELD_WIDTH, PongGame.FIELD_HEIGHT);
		drawScore(graphics, pong.aiScore(), middle - 30, middle - 40, y + 7);
		drawScore(graphics, pong.playerScore(), middle + 14, middle + 28, y + 7);
		draw(graphics, x + pong.ballX(), y + pong.ballY(), BALL_U, PADDLE_V, PongGame.BALL_SIZE, PongGame.BALL_SIZE);
		drawPaddle(graphics, x + PongGame.AI_X, y + pong.aiY());
		drawPaddle(graphics, x + PongGame.PLAYER_X, y + pong.playerY());
	}

	/** A single digit is at onesX. With two digits the one further from the middle line moves over. */
	private void drawScore (GuiGraphics graphics, int score, int onesX, int otherX, int y) {
		if (score < 10) {
			drawDigit(graphics, score, onesX, y);
		} else {
			drawDigit(graphics, score / 10, Math.min(onesX, otherX), y);
			drawDigit(graphics, score % 10, Math.max(onesX, otherX), y);
		}
	}

	private void drawDigit (GuiGraphics graphics, int digit, int x, int y) {
		draw(graphics, x, y, digit * DIGIT_WIDTH, DIGIT_V, DIGIT_WIDTH, DIGIT_HEIGHT, GRAY);
	}

	private void drawPaddle (GuiGraphics graphics, int x, int y) {
		draw(graphics, x, y, 0, PADDLE_V, PongGame.PADDLE_WIDTH, PongGame.PADDLE_HEIGHT);
	}

	private void renderResult (GuiGraphics graphics) {
		int x = left + BORDER;
		int y = top + BORDER;
		if (pong.isWon()) draw(graphics, x + 10, y + 30, 0, WINNER_V, WINNER_WIDTH, RESULT_HEIGHT);
		else draw(graphics, x + 10, y + 30, 0, LOSER_V, LOSER_WIDTH, RESULT_HEIGHT);
		drawText(graphics, ArcadeKey.SELECT.label(), x + 2, y + GUI_HEIGHT - 40, WHITE);
		drawText(graphics, Component.translatable("text.arcademod.return_menu"), x + 2, y + GUI_HEIGHT - 30, WHITE);
	}
}
