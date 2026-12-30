package superhb.arcademod.client.game;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import superhb.arcademod.ArcadeMod;
import superhb.arcademod.client.ArcadeKey;
import superhb.arcademod.client.gui.ArcadeScreen;
import superhb.arcademod.game.snake.SnakeGame;
import superhb.arcademod.game.snake.SnakeGame.Cell;
import superhb.arcademod.game.snake.SnakeGame.Direction;
import superhb.arcademod.network.OpenMachinePayload;

public class SnakeScreen extends ArcadeScreen {
	private static final int GUI_WIDTH = 150;
	private static final int GUI_HEIGHT = 207;
	/** Distance between the edge of the machine and the board. */
	private static final int BORDER = 10;
	private static final int CELL = 5;
	private static final int POINT = 3;
	/** Sprites are below the background in the texture. */
	private static final int SPRITES_V = GUI_HEIGHT;
	private static final int ARROW_WIDTH = 7;
	private static final int ARROW_HEIGHT = 11;
	private static final int LINE = 10;
	/** Left end of the texts that explain the keys. */
	private static final int HINT_X = 14;
	private static final int GAME_OVER_TICKS = 60;
	private static final int SCORE_COLOR = 0xFF404040;

	private enum Page { MAIN, DIFFICULTY, CONTROLS, GAME, GAME_OVER }

	private enum Option {
		START("start"), DIFFICULTY("difficulty"), CONTROLS("control");

		private final Component label;

		Option (String name) {
			label = Component.translatable("option.arcademod." + name);
		}
	}

	private enum Difficulty {
		EASY("easy", 4), MEDIUM("medium", 3), HARD("hard", 2), EXTREME("extreme", 1);

		private final Component label;
		private final int ticksPerStep;

		Difficulty (String name, int ticksPerStep) {
			label = Component.translatable("option.arcademod.difficulty." + name);
			this.ticksPerStep = ticksPerStep;
		}
	}

	private Page page = Page.MAIN;
	private Option option = Option.START;
	private Difficulty difficulty = Difficulty.EASY;
	private SnakeGame snake;
	private int ticks;

	public SnakeScreen (OpenMachinePayload machine) {
		super(machine, ArcadeMod.id("textures/gui/snake.png"), 256, GUI_WIDTH, GUI_HEIGHT, 1);
	}

	@Override
	protected void showMainMenu () {
		page = Page.MAIN;
	}

	@Override
	protected int earnedTickets () {
		return snake.tickets();
	}

	@Override
	protected void tickMachine () {
		ticks++;
		if (page == Page.GAME_OVER && ticks >= GAME_OVER_TICKS) {
			returnToMenu();
		} else if (page == Page.GAME && ticks >= difficulty.ticksPerStep) {
			ticks = 0;
			snake.step();
			if (snake.isGameOver()) {
				page = Page.GAME_OVER;
				finishGame();
			}
		}
	}

	@Override
	protected void onKeyPressed (ArcadeKey key) {
		switch (page) {
			case MAIN -> {
				if (key == ArcadeKey.UP) option = previous(Option.values(), option);
				if (key == ArcadeKey.DOWN) option = next(Option.values(), option);
				if (key == ArcadeKey.SELECT) openOption();
			}
			case DIFFICULTY -> {
				if (key == ArcadeKey.UP) difficulty = previous(Difficulty.values(), difficulty);
				if (key == ArcadeKey.DOWN) difficulty = next(Difficulty.values(), difficulty);
				if (key == ArcadeKey.SELECT || key == ArcadeKey.LEFT) page = Page.MAIN;
			}
			case CONTROLS -> {
				if (key == ArcadeKey.LEFT) page = Page.MAIN;
			}
			case GAME -> {
				switch (key) {
					case UP -> snake.turn(Direction.UP);
					case DOWN -> snake.turn(Direction.DOWN);
					case LEFT -> snake.turn(Direction.LEFT);
					case RIGHT -> snake.turn(Direction.RIGHT);
					default -> {}
				}
			}
			case GAME_OVER -> {}
		}
	}

	private void openOption () {
		switch (option) {
			case START -> {
				snake = new SnakeGame(createRandom());
				ticks = 0;
				page = Page.GAME;
				startGame();
			}
			case DIFFICULTY -> page = Page.DIFFICULTY;
			case CONTROLS -> page = Page.CONTROLS;
		}
	}

	@Override
	protected void renderMachine (GuiGraphics graphics, int mouseX, int mouseY) {
		switch (page) {
			case MAIN -> {
				drawTitle(graphics, getTitle());
				for (Option entry : Option.values()) drawEntry(graphics, entry.label, entry.ordinal(), entry == option);
			}
			case DIFFICULTY -> {
				drawTitle(graphics, Option.DIFFICULTY.label);
				for (Difficulty entry : Difficulty.values()) drawEntry(graphics, entry.label, entry.ordinal(), entry == difficulty);
			}
			case CONTROLS -> {
				drawTitle(graphics, Option.CONTROLS.label);
				int y = centerY - LINE;
				for (ArcadeKey key : ArcadeKey.values()) {
					drawHint(graphics, keyHint(key, "control.arcademod." + key.id()), y);
					y += LINE;
				}
				drawHint(graphics, keyHint(ArcadeKey.LEFT, "option.arcademod.back"), top + GUI_HEIGHT - 34);
			}
			case GAME -> renderGame(graphics);
			case GAME_OVER -> {
				drawCenteredText(graphics, Component.translatable("text.arcademod.gameover"), centerX, centerY - 20, WHITE);
				drawCenteredText(graphics, score(), centerX, centerY - LINE, WHITE);
			}
		}
	}

	private void drawHint (GuiGraphics graphics, Component hint, int y) {
		drawFittingText(graphics, hint, left + HINT_X, y, GUI_WIDTH - BORDER - HINT_X, WHITE);
	}

	private void drawTitle (GuiGraphics graphics, Component title) {
		drawCenteredText(graphics, title, centerX, top + BORDER + 1, WHITE);
	}

	private void drawEntry (GuiGraphics graphics, Component label, int line, boolean selected) {
		int y = centerY + line * LINE;
		drawCenteredText(graphics, label, centerX, y, WHITE);
		if (selected) draw(graphics, left + BORDER + 30, y - 2, 0, SPRITES_V, ARROW_WIDTH, ARROW_HEIGHT);
	}

	private void renderGame (GuiGraphics graphics) {
		Cell point = snake.point();
		draw(graphics, boardX(point) + 1, boardY(point) + 1, ARROW_WIDTH + CELL, SPRITES_V, POINT, POINT);
		drawBody(graphics, snake.head());
		for (Cell cell : snake.tail()) drawBody(graphics, cell);
		drawCenteredText(graphics, score(), centerX, centerY + 93, SCORE_COLOR);
	}

	private void drawBody (GuiGraphics graphics, Cell cell) {
		draw(graphics, boardX(cell), boardY(cell), ARROW_WIDTH, SPRITES_V, CELL, CELL);
	}

	private int boardX (Cell cell) {
		return left + BORDER + cell.x() * CELL;
	}

	private int boardY (Cell cell) {
		return top + BORDER + cell.y() * CELL;
	}

	private MutableComponent score () {
		return Component.translatable("text.arcademod.score").append(": " + snake.score());
	}
}
