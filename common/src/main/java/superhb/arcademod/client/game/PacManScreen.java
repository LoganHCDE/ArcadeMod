package superhb.arcademod.client.game;

import java.util.random.RandomGenerator;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import superhb.arcademod.ArcadeMod;
import superhb.arcademod.client.ArcadeKey;
import superhb.arcademod.client.gui.ArcadeScreen;
import superhb.arcademod.game.ArcadeGame;
import superhb.arcademod.game.pacman.Direction;
import superhb.arcademod.game.pacman.Ghost;
import superhb.arcademod.game.pacman.Maze;
import superhb.arcademod.game.pacman.PacMan;
import superhb.arcademod.game.pacman.PacManGame;
import superhb.arcademod.game.pacman.PacManGame.Background;
import superhb.arcademod.game.pacman.PacManGame.Event;
import superhb.arcademod.game.pacman.PacManGame.Phase;
import superhb.arcademod.registry.ArcadeSounds;

public class PacManScreen extends ArcadeScreen {
	private static final int GUI_WIDTH = 234;
	private static final int GUI_HEIGHT = 284;
	private static final int MAZE_WIDTH = 224;
	private static final int MAZE_HEIGHT = 248;
	/** Position of the maze in the machine. */
	private static final int MAZE_LEFT = 5;
	private static final int MAZE_TOP = 14;

	/** The maze is right of the background in the texture, with the small sprites below it. */
	private static final int MAZE_U = GUI_WIDTH;
	private static final int SPRITES_V = MAZE_HEIGHT;
	private static final int DOT = 2;
	private static final int ENERGIZER_U = MAZE_U + DOT;
	private static final int ENERGIZER = 8;
	private static final int GHOST_U = ENERGIZER_U + ENERGIZER;
	private static final int GHOST = 14;
	private static final int FRUIT_U = GHOST_U + 2 * GHOST;
	private static final int FRUIT = 14;
	private static final int PUPIL_V = SPRITES_V + DOT;
	private static final int PUPIL = 2;
	private static final int EYE_U = MAZE_U + 6;
	private static final int EYE_V = SPRITES_V + 8;
	private static final int EYE_WIDTH = 4;
	private static final int EYE_HEIGHT = 5;
	/** Distance between the left edges of both eyes. */
	private static final int EYE_DISTANCE = 6;
	private static final int MOUTH_V = SPRITES_V + 14;
	private static final int MOUTH_WIDTH = 12;
	private static final int MOUTH_HEIGHT = 2;
	private static final int DOOR_U = MAZE_U + 8;
	private static final int DOOR_V = SPRITES_V + 16;
	private static final int DOOR_WIDTH = 16;
	private static final int DOOR_HEIGHT = 2;
	private static final int PACMAN_V = 300;
	private static final int PACMAN = 15;
	/** The row that also contains the pictures of a dying Pac-Man. */
	private static final int PACMAN_UP_V = PACMAN_V + 2 * PACMAN;
	private static final int DEATH_FRAMES = 13;
	private static final int LIFE_DISTANCE = 14;

	private static final int BLUE = 0xFF2121DE;
	private static final int PALE = 0xFFF5F5FF;
	private static final int FLASHING_FACE = 0xFFFF0F0F;
	private static final int YELLOW = 0xFFFFFF00;

	private static final int LINE = 10;
	private static final int GAME_OVER_TICKS = 60;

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
	private PacManGame game;
	private int gameOverTicks;
	/** Part of the "waka waka" sound that comes next. */
	private int waka;

	public PacManScreen (boolean coinsRequired) {
		super(ArcadeGame.PACMAN, coinsRequired, ArcadeMod.id("textures/gui/pacman.png"), 512, GUI_WIDTH, GUI_HEIGHT, 0.8F);
	}

	@Override
	protected void showMainMenu () {
		page = Page.MAIN;
	}

	@Override
	protected int earnedTickets () {
		return game.tickets();
	}

	@Override
	protected void tickMachine () {
		if (page == Page.GAME_OVER && ++gameOverTicks >= GAME_OVER_TICKS) returnToMenu();
		if (page != Page.GAME) return;

		for (Event event : game.tick()) playSound(event);
		if (game.phase() == Phase.READY) waka = 0;
		loopOnly(game.background());
		if (game.phase() == Phase.GAME_OVER) {
			gameOverTicks = 0;
			page = Page.GAME_OVER;
			finishGame();
		}
	}

	private void playSound (Event event) {
		switch (event) {
			case DOT_EATEN -> {
				play(ArcadeSounds.PACMAN_WAKA.get(waka));
				waka = (waka + 1) % ArcadeSounds.PACMAN_WAKA.size();
			}
			case FRUIT_EATEN -> play(ArcadeSounds.PACMAN_FRUIT);
			case GHOST_EATEN -> play(ArcadeSounds.PACMAN_GHOST);
			case DIED -> play(ArcadeSounds.PACMAN_DEATH);
		}
	}

	private void loopOnly (Background background) {
		if (background != Background.SIREN) stopLoop(ArcadeSounds.PACMAN_SIREN);
		if (background != Background.FRIGHT) stopLoop(ArcadeSounds.PACMAN_FRIGHT);
		if (background != Background.EYES) stopLoop(ArcadeSounds.PACMAN_EAT);
		switch (background) {
			case SILENCE -> {}
			case SIREN -> loop(ArcadeSounds.PACMAN_SIREN);
			case FRIGHT -> loop(ArcadeSounds.PACMAN_FRIGHT);
			case EYES -> loop(ArcadeSounds.PACMAN_EAT);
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
			case CONTROLS -> {
				if (key == ArcadeKey.LEFT) page = Page.MAIN;
			}
			case SETTINGS -> {
				if (!onVolumeKeyPressed(key) && key == ArcadeKey.LEFT) page = Page.MAIN;
			}
			case GAME -> {
				switch (key) {
					case UP -> game.turn(Direction.UP);
					case DOWN -> game.turn(Direction.DOWN);
					case LEFT -> game.turn(Direction.LEFT);
					case RIGHT -> game.turn(Direction.RIGHT);
					default -> {}
				}
			}
			case GAME_OVER -> {}
		}
	}

	private void openOption () {
		switch (option) {
			case START -> {
				game = new PacManGame(RandomGenerator.getDefault());
				page = Page.GAME;
				startGame();
				play(ArcadeSounds.PACMAN_INTRO);
			}
			case CONTROLS -> page = Page.CONTROLS;
			case SETTINGS -> page = Page.SETTINGS;
		}
	}

	@Override
	protected void renderMachine (GuiGraphics graphics, int mouseX, int mouseY) {
		int x = menuCenterX();
		int y = menuCenterY();
		switch (page) {
			case MAIN -> {
				drawTitle(graphics, getTitle());
				for (Option entry : Option.values()) {
					int entryY = y - 30 + entry.ordinal() * LINE;
					drawCenteredText(graphics, entry.label, x, entryY, WHITE);
					if (entry == option) drawRightArrow(graphics, x - 30, entryY - 2);
				}
			}
			case CONTROLS -> {
				drawTitle(graphics, Option.CONTROLS.label);
				int lineY = y - 20;
				for (ArcadeKey key : ArcadeKey.values()) {
					if (key == ArcadeKey.SELECT) continue;
					drawText(graphics, keyHint(key, "control.arcademod." + key.id()), x - 30, lineY, WHITE);
					lineY += LINE;
				}
				drawBackHint(graphics);
			}
			case SETTINGS -> {
				drawTitle(graphics, Option.SETTINGS.label);
				drawVolume(graphics, x, y - 30);
				drawBackHint(graphics);
				drawText(graphics, volumeKeyHint(isEditingVolume()), mazeX(2), mazeY(GUI_HEIGHT - 40), WHITE);
			}
			case GAME -> renderGame(graphics);
			case GAME_OVER -> {
				drawCenteredText(graphics, Component.translatable("text.arcademod.gameover"), x, y - 20, WHITE);
				// The score ends at the center instead of being centered.
				Component score = Component.translatable("text.arcademod.score").append(": " + game.score());
				drawText(graphics, score, x - font.width(score), y, WHITE);
			}
		}
	}

	private void drawTitle (GuiGraphics graphics, Component title) {
		drawCenteredText(graphics, title, menuCenterX(), mazeY(2), WHITE);
	}

	private void drawBackHint (GuiGraphics graphics) {
		drawText(graphics, keyHint(ArcadeKey.LEFT, "option.arcademod.back"), mazeX(2), mazeY(GUI_HEIGHT - 30), WHITE);
	}

	/** Menus use half the size of the machine, but measured from the corner of the maze. */
	private int menuCenterX () {
		return mazeX(GUI_WIDTH / 2);
	}

	private int menuCenterY () {
		return mazeY(GUI_HEIGHT / 2);
	}

	private int mazeX (int x) {
		return left + MAZE_LEFT + x;
	}

	private int mazeY (int y) {
		return top + MAZE_TOP + y;
	}

	private void renderGame (GuiGraphics graphics) {
		draw(graphics, mazeX(0), mazeY(0), MAZE_U, 0, MAZE_WIDTH, MAZE_HEIGHT, game.isMazeWhite() ? WHITE : BLUE);
		draw(graphics, mazeX(104), mazeY(101), DOOR_U, DOOR_V, DOOR_WIDTH, DOOR_HEIGHT);
		drawFood(graphics);
		for (Ghost ghost : game.ghosts()) drawGhost(graphics, ghost);
		drawPacMan(graphics);
		for (int i = 0; i < game.lives(); i++) draw(graphics, mazeX(i * LIFE_DISTANCE), mazeY(MAZE_HEIGHT), PACMAN, pacManV(Direction.LEFT), PACMAN, PACMAN);
		if (game.isFruitVisible()) draw(graphics, mazeX(106), mazeY(133), FRUIT_U + game.fruit().ordinal() * FRUIT, SPRITES_V, FRUIT, FRUIT);
		if (game.phase() == Phase.READY) {
			drawCenteredText(graphics, Component.translatable("text.arcademod.ready"), mazeX(MAZE_WIDTH / 2), mazeY(MAZE_HEIGHT / 2 + 13), YELLOW);
		}
		drawText(graphics, Component.literal(String.valueOf(game.score())), mazeX(30), mazeY(-8), WHITE);
	}

	private void drawFood (GuiGraphics graphics) {
		for (int row = 0; row < Maze.ROWS; row++) {
			for (int column = 0; column < Maze.COLUMNS; column++) {
				int x = mazeX(column * Maze.TILE);
				int y = mazeY(row * Maze.TILE);
				switch (game.maze().food(column, row)) {
					case NONE -> {}
					case DOT -> draw(graphics, x + 3, y + 3, MAZE_U, SPRITES_V, DOT, DOT);
					case ENERGIZER -> {
						if (game.areEnergizersVisible()) draw(graphics, x, y, ENERGIZER_U, SPRITES_V, ENERGIZER, ENERGIZER);
					}
				}
			}
		}
	}

	private void drawPacMan (GuiGraphics graphics) {
		PacMan pacMan = game.pacMan();
		int x = mazeX(pacMan.x() - 4);
		int y = mazeY(pacMan.y() - 4);
		if (game.phase() == Phase.DYING) {
			if (game.deathFrame() < DEATH_FRAMES) draw(graphics, x, y, game.deathFrame() * PACMAN, PACMAN_UP_V, PACMAN, PACMAN);
		} else {
			draw(graphics, x, y, pacMan.isMouthOpen() ? PACMAN : 0, pacManV(pacMan.direction()), PACMAN, PACMAN);
		}
	}

	private static int pacManV (Direction direction) {
		return switch (direction) {
			case RIGHT -> PACMAN_V;
			case LEFT -> PACMAN_V + PACMAN;
			case UP -> PACMAN_UP_V;
			case DOWN -> PACMAN_V + 3 * PACMAN;
		};
	}

	private void drawGhost (GuiGraphics graphics, Ghost ghost) {
		int x = mazeX(ghost.x());
		int y = mazeY(ghost.y());
		boolean flashing = game.areGhostsFlashing();
		if (!ghost.isEyes()) {
			int color = color(ghost.name());
			if (ghost.isFrightened()) color = flashing ? PALE : BLUE;
			draw(graphics, x - 3, y - 3, GHOST_U + game.ghostFrame() * GHOST, SPRITES_V, GHOST, GHOST, color);
		}
		if (ghost.isFrightened()) {
			int color = flashing ? FLASHING_FACE : PALE;
			draw(graphics, x + 1, y + 1, MAZE_U, PUPIL_V, PUPIL, PUPIL, color);
			draw(graphics, x + 5, y + 1, MAZE_U, PUPIL_V, PUPIL, PUPIL, color);
			draw(graphics, x - 2, y + 5, MAZE_U, MOUTH_V, MOUTH_WIDTH, MOUTH_HEIGHT, color);
			return;
		}
		switch (ghost.direction()) {
			case LEFT -> drawEyes(graphics, x - 2, y, 0, 2);
			case RIGHT -> drawEyes(graphics, x, y, 2, 2);
			case UP -> drawEyes(graphics, x - 1, y - 2, 1, 0);
			case DOWN -> drawEyes(graphics, x - 1, y + 1, 1, 3);
		}
	}

	/** Draws both eyes with the pupils at a position inside of each eye. */
	private void drawEyes (GuiGraphics graphics, int x, int y, int pupilX, int pupilY) {
		for (int eyeX = x; eyeX <= x + EYE_DISTANCE; eyeX += EYE_DISTANCE) {
			draw(graphics, eyeX, y, EYE_U, EYE_V, EYE_WIDTH, EYE_HEIGHT);
			draw(graphics, eyeX + pupilX, y + pupilY, MAZE_U, PUPIL_V, PUPIL, PUPIL, BLUE);
		}
	}

	private static int color (Ghost.Name name) {
		return switch (name) {
			case BLINKY -> 0xFFFF0707;
			case PINKY -> 0xFFFFB8DE;
			case INKY -> 0xFF07FFFF;
			case CLYDE -> 0xFFFF9F07;
		};
	}
}
