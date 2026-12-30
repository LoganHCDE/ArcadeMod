package superhb.arcademod.client.game;

import java.util.Arrays;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import superhb.arcademod.ArcadeMod;
import superhb.arcademod.client.ArcadeKey;
import superhb.arcademod.client.gui.ArcadeScreen;
import superhb.arcademod.game.tetris.TetrisGame;
import superhb.arcademod.game.tetris.Tetromino;
import superhb.arcademod.game.tetris.Tetromino.Cell;
import superhb.arcademod.network.OpenMachinePayload;
import superhb.arcademod.registry.ArcadeSounds;

public class TetrisScreen extends ArcadeScreen {
	private static final int GUI_WIDTH = 210;
	private static final int GUI_HEIGHT = 254;
	/** Distance between the edge of the machine and the board. */
	private static final int BORDER = 10;
	private static final int CELL = 13;
	private static final int PREVIEW_CELL = 11;
	/** Both block sprites are right of the background in the texture. */
	private static final int BLOCK_U = GUI_WIDTH;
	private static final int PREVIEW_U = BLOCK_U + CELL;
	/** The menus are centered on the board, not on the machine. */
	private static final int BOARD_CENTER = BORDER + TetrisGame.WIDTH * CELL / 2;
	/** Position of the preview box and the texts next to the board. */
	private static final int SIDE_X = 150;
	private static final int PREVIEW_Y = 18;
	private static final int SIDE_WIDTH = 50;
	private static final int ARROW_OFFSET = 40;
	private static final int LINE = 10;
	private static final int GAME_OVER_TICKS = 60;
	private static final int SIDE_COLOR = 0xFF404040;

	private enum Page { MAIN, LEVEL, CONTROLS, SETTINGS, GAME, GAME_OVER }

	private enum Option {
		START("start"), CONTROLS("control"), SETTINGS("setting");

		private final Component label;

		Option (String name) {
			label = Component.translatable("option.arcademod." + name);
		}
	}

	private Page page = Page.MAIN;
	private Option option = Option.START;
	private int startLevel = TetrisGame.MIN_LEVEL;
	private TetrisGame tetris;
	private int gameOverTicks;
	/** The arrow key that was pressed last. It wins while both are held down. */
	private ArcadeKey lastArrow = ArcadeKey.LEFT;

	public TetrisScreen (OpenMachinePayload machine) {
		super(machine, ArcadeMod.id("textures/gui/tetrominoes.png"), 256, GUI_WIDTH, GUI_HEIGHT, 0.9F);
	}

	@Override
	protected int insertCoinOffset () {
		return -30;
	}

	@Override
	protected int insertCoinButtonBottom () {
		return 32;
	}

	@Override
	protected void showMainMenu () {
		page = Page.MAIN;
		startLevel = TetrisGame.MIN_LEVEL;
	}

	@Override
	protected int earnedTickets () {
		return tetris.tickets();
	}

	@Override
	protected void tickMachine () {
		if (page == Page.GAME_OVER && ++gameOverTicks >= GAME_OVER_TICKS) {
			returnToMenu();
		} else if (page == Page.GAME) {
			tetris.tick(heldDirection(), isHeld(ArcadeKey.DOWN));
			if (tetris.isGameOver()) {
				page = Page.GAME_OVER;
				gameOverTicks = 0;
				finishGame();
			} else {
				loop(ArcadeSounds.TETRIS_THEME);
			}
		}
	}

	private int heldDirection () {
		boolean left = isHeld(ArcadeKey.LEFT);
		boolean right = isHeld(ArcadeKey.RIGHT);
		if (left && right) return lastArrow == ArcadeKey.LEFT ? TetrisGame.LEFT : TetrisGame.RIGHT;
		if (left) return TetrisGame.LEFT;
		return right ? TetrisGame.RIGHT : 0;
	}

	@Override
	protected void onKeyPressed (ArcadeKey key) {
		switch (page) {
			case MAIN -> {
				if (key == ArcadeKey.UP) option = previous(Option.values(), option);
				if (key == ArcadeKey.DOWN) option = next(Option.values(), option);
				if (key == ArcadeKey.SELECT) openOption();
			}
			case LEVEL -> {
				if (key == ArcadeKey.UP) startLevel = Math.min(TetrisGame.MAX_LEVEL, startLevel + 1);
				if (key == ArcadeKey.DOWN) startLevel = Math.max(TetrisGame.MIN_LEVEL, startLevel - 1);
				if (key == ArcadeKey.LEFT) page = Page.MAIN;
				if (key == ArcadeKey.SELECT) start();
			}
			case CONTROLS -> {
				if (key == ArcadeKey.LEFT) page = Page.MAIN;
			}
			case SETTINGS -> {
				if (!onVolumeKeyPressed(key) && key == ArcadeKey.LEFT) page = Page.MAIN;
			}
			case GAME -> {
				if (key == ArcadeKey.LEFT || key == ArcadeKey.RIGHT) lastArrow = key;
				switch (key) {
					case UP -> tetris.rotate();
					case DOWN -> tetris.softDrop();
					case LEFT -> tetris.shift(TetrisGame.LEFT);
					case RIGHT -> tetris.shift(TetrisGame.RIGHT);
					default -> {}
				}
			}
			case GAME_OVER -> {}
		}
	}

	private void openOption () {
		page = switch (option) {
			case START -> Page.LEVEL;
			case CONTROLS -> Page.CONTROLS;
			case SETTINGS -> Page.SETTINGS;
		};
	}

	private void start () {
		tetris = new TetrisGame(createRandom(), startLevel);
		page = Page.GAME;
		startGame();
	}

	@Override
	protected void renderMachine (GuiGraphics graphics, int mouseX, int mouseY) {
		int x = left + BOARD_CENTER;
		switch (page) {
			case MAIN -> {
				drawTitle(graphics, getTitle());
				for (Option entry : Option.values()) {
					int y = centerY + entry.ordinal() * LINE;
					drawCenteredText(graphics, entry.label, x, y, WHITE);
					if (entry == option) drawRightArrow(graphics, x - ARROW_OFFSET, y - 2);
				}
			}
			case LEVEL -> {
				drawText(graphics, Component.translatable("text.arcademod.level_select.tetris"), x - ARROW_OFFSET, centerY, WHITE);
				drawCenteredText(graphics, Component.literal("[" + startLevel + "]"), x + 35, centerY, WHITE);
				drawUpArrow(graphics, x + 29, centerY - LINE);
				drawDownArrow(graphics, x + 29, centerY + LINE);
				drawBackHint(graphics);
			}
			case CONTROLS -> {
				drawTitle(graphics, Option.CONTROLS.label);
				List<Component> hints = Arrays.stream(ArcadeKey.values()).map(TetrisScreen::controlHint).toList();
				// Long key names would run off the board if the lines started at a fixed place.
				int width = hints.stream().mapToInt(font::width).max().orElse(0);
				int hintX = Math.max(left + BORDER + 2, x - width / 2);
				for (int i = 0; i < hints.size(); i++) drawText(graphics, hints.get(i), hintX, centerY + (i - 1) * LINE, WHITE);
				drawBackHint(graphics);
			}
			case SETTINGS -> {
				drawTitle(graphics, Option.SETTINGS.label);
				drawVolume(graphics, x, centerY);
				drawText(graphics, volumeKeyHint(isEditingVolume()), left + BORDER + 2, top + GUI_HEIGHT - 30, WHITE);
				drawBackHint(graphics);
			}
			case GAME -> renderGame(graphics);
			case GAME_OVER -> {
				drawCenteredText(graphics, Component.translatable("text.arcademod.gameover"), x, centerY - 20, WHITE);
				drawCenteredText(graphics, label("text.arcademod.score", tetris.score()), x, centerY - LINE, WHITE);
			}
		}
	}

	private static Component controlHint (ArcadeKey key) {
		return keyHint(key, "control.arcademod." + (key == ArcadeKey.UP ? "up.tetris" : key.id()));
	}

	private void drawTitle (GuiGraphics graphics, Component title) {
		drawCenteredText(graphics, title, left + BOARD_CENTER, top + BORDER + 2, WHITE);
	}

	private void drawBackHint (GuiGraphics graphics) {
		drawText(graphics, keyHint(ArcadeKey.LEFT, "option.arcademod.back"), left + BORDER + 2, top + GUI_HEIGHT - 20, WHITE);
	}

	private void renderGame (GuiGraphics graphics) {
		for (int y = 0; y < TetrisGame.HEIGHT; y++) {
			for (int x = 0; x < TetrisGame.WIDTH; x++) {
				Tetromino block = tetris.blockAt(x, y);
				if (block != null) drawBlock(graphics, block, x, y);
			}
		}
		for (Cell cell : tetris.piece().cells()) drawBlock(graphics, tetris.piece().shape(), cell.x(), cell.y());
		drawPreview(graphics, tetris.next());

		drawText(graphics, Component.translatable("text.arcademod.next.tetris").append(":"), left + SIDE_X, top + BORDER, SIDE_COLOR);
		drawSideText(graphics, label("text.arcademod.level", tetris.level()), top + 56);
		drawSideText(graphics, label("text.arcademod.row.tetris", tetris.rows()), top + 81);
		drawSideText(graphics, label("text.arcademod.score", tetris.score()), top + 106);
	}

	private void drawBlock (GuiGraphics graphics, Tetromino shape, int x, int y) {
		draw(graphics, left + BORDER + x * CELL, top + BORDER + y * CELL, BLOCK_U, 0, CELL, CELL, color(shape));
	}

	private void drawPreview (GuiGraphics graphics, Tetromino shape) {
		// The offsets center each shape in the preview box.
		int x = left + SIDE_X + switch (shape) {
			case I -> 3;
			case O -> 14;
			default -> 8;
		};
		int y = top + PREVIEW_Y - (shape == Tetromino.I ? 2 : 8);
		for (Cell cell : shape.cells(0)) {
			draw(graphics, x + cell.x() * PREVIEW_CELL, y + cell.y() * PREVIEW_CELL, PREVIEW_U, 0, PREVIEW_CELL, PREVIEW_CELL, color(shape));
		}
	}

	/** Text next to the board, wrapped so that long numbers and translations stay on the machine. */
	private void drawSideText (GuiGraphics graphics, Component text, int y) {
		graphics.drawWordWrap(font, text, left + SIDE_X, y, SIDE_WIDTH, SIDE_COLOR, false);
	}

	private static MutableComponent label (String translationKey, int value) {
		return Component.translatable(translationKey).append(": " + value);
	}

	private static int color (Tetromino shape) {
		return switch (shape) {
			case I -> 0xFF00FFFF;
			case J -> 0xFF0000FF;
			case L -> 0xFFFF8C00;
			case S -> 0xFF00FF00;
			case Z -> 0xFFFF0000;
			case O -> 0xFFFFFF00;
			case T -> 0xFFFF1493;
		};
	}
}
