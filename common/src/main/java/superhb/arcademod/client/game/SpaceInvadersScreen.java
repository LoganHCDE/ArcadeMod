package superhb.arcademod.client.game;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import superhb.arcademod.ArcadeMod;
import superhb.arcademod.client.ArcadeKey;
import superhb.arcademod.client.gui.ArcadeScreen;
import superhb.arcademod.game.spaceinvaders.Formation;
import superhb.arcademod.game.spaceinvaders.Formation.Invader;
import superhb.arcademod.game.spaceinvaders.SpaceInvadersGame;
import superhb.arcademod.game.spaceinvaders.SpaceInvadersGame.Bomb;
import superhb.arcademod.game.spaceinvaders.SpaceInvadersGame.Event;
import superhb.arcademod.game.spaceinvaders.SpaceInvadersGame.MysteryShip;
import superhb.arcademod.game.spaceinvaders.SpaceInvadersGame.Phase;
import superhb.arcademod.game.spaceinvaders.SpaceInvadersGame.Shot;
import superhb.arcademod.game.spaceinvaders.SpaceInvadersGame.Steering;
import superhb.arcademod.network.OpenMachinePayload;
import superhb.arcademod.registry.ArcadeSounds;

public class SpaceInvadersScreen extends ArcadeScreen {
	private static final int GUI_WIDTH = 234;
	private static final int GUI_HEIGHT = 284;
	/** Position of the board on the machine. */
	private static final int BOARD_X = 5;
	private static final int BOARD_Y = 14;
	private static final int BOARD_WIDTH = 224;
	private static final int BOARD_HEIGHT = 248;
	private static final int LINE = 10;

	private static final int INVADER = 14;
	private static final int INVADERS_U = 244;
	private static final int INVADERS_V = BOARD_HEIGHT;
	private static final int SHIP_U = INVADERS_U + 8 * INVADER;
	/** Invaders, the mystery ship, bombs and shots are drawn this far up and left of their position. */
	private static final int SPRITE_OFFSET = 3;
	private static final int TANK = 15;
	private static final int TANK_OFFSET = 4;
	private static final int TANK_V = 300;
	private static final int EXPLOSION_V = 330;
	private static final int EXPLOSION_FRAMES = 13;
	private static final int EXPLOSION_FRAME_TICKS = 2;
	private static final int LIFE_SPACING = 14;

	private static final int BOARD_COLOR = 0xFF2121DE;
	private static final int READY_COLOR = 0xFFFFFF00;
	/** The board starts to blink this long after a wave was cleared. */
	private static final int BLINK_DELAY = 40;
	private static final int BLINK_TICKS = 5;
	private static final int GAME_OVER_TICKS = 60;
	private static final float THEME_LOUDNESS = 0.8F;

	/** Looks of the invaders from the top row to the bottom row. */
	private static final List<InvaderLook> LOOKS = List.of(
			new InvaderLook(INVADERS_U + 2 * INVADER, 0xFF1DE2FF),
			new InvaderLook(INVADERS_U + 4 * INVADER, 0xFF1EB432),
			new InvaderLook(INVADERS_U + 6 * INVADER, 0xFFFFB400),
			new InvaderLook(INVADERS_U, 0xFFB41EB4));

	private record InvaderLook(int u, int color) {}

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
	private SpaceInvadersGame game;
	/** The arrow key that was pressed last. It wins while both are held down. */
	private ArcadeKey lastArrow = ArcadeKey.LEFT;
	private int gameOverTicks;

	public SpaceInvadersScreen (OpenMachinePayload machine) {
		super(machine, ArcadeMod.id("textures/gui/spaceinvaders.png"), 512, GUI_WIDTH, GUI_HEIGHT, 0.8F);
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
		if (page == Page.GAME) {
			game.tick(steering());
			if (game.phase() == Phase.GAME_OVER) {
				page = Page.GAME_OVER;
				gameOverTicks = 0;
				finishGame();
			} else if (game.phase() != Phase.READY) {
				loop(ArcadeSounds.SPACE_INVADERS_THEME, THEME_LOUDNESS);
			}
		} else if (page == Page.GAME_OVER && ++gameOverTicks >= GAME_OVER_TICKS) {
			returnToMenu();
		}
	}

	private Steering steering () {
		boolean left = isHeld(ArcadeKey.LEFT);
		boolean right = isHeld(ArcadeKey.RIGHT);
		if (left && right) return lastArrow == ArcadeKey.LEFT ? Steering.LEFT : Steering.RIGHT;
		if (left) return Steering.LEFT;
		return right ? Steering.RIGHT : Steering.NONE;
	}

	private void onEvent (Event event) {
		play(switch (event) {
			case SHOT_FIRED -> ArcadeSounds.SPACE_INVADERS_SHOOT;
			case TARGET_DESTROYED -> ArcadeSounds.SPACE_INVADERS_DESTROYED;
			case TANK_DESTROYED -> ArcadeSounds.SPACE_INVADERS_EXPLODE;
		});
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
				if (key == ArcadeKey.UP) game.fire();
				if (key == ArcadeKey.LEFT || key == ArcadeKey.RIGHT) lastArrow = key;
			}
			case GAME_OVER -> {}
		}
	}

	private void openOption () {
		switch (option) {
			case START -> {
				game = new SpaceInvadersGame(createRandom(), this::onEvent);
				page = Page.GAME;
				startGame();
			}
			case CONTROLS -> page = Page.CONTROLS;
			case SETTINGS -> page = Page.SETTINGS;
		}
	}

	@Override
	protected void renderMachine (GuiGraphics graphics, int mouseX, int mouseY) {
		// The menus are centered on the machine, but relative to the corner of the board.
		int x = centerX + BOARD_X;
		int y = centerY + BOARD_Y;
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
				int hintWidth = left + BOARD_X + BOARD_WIDTH - x + 30;
				drawFittingText(graphics, keyHint(ArcadeKey.UP, "control.arcademod.up.spaceinvaders"), x - 30, y - 20, hintWidth, WHITE);
				drawFittingText(graphics, keyHint(ArcadeKey.LEFT, "control.arcademod.left"), x - 30, y, hintWidth, WHITE);
				drawFittingText(graphics, keyHint(ArcadeKey.RIGHT, "control.arcademod.right"), x - 30, y + LINE, hintWidth, WHITE);
				drawFooter(graphics, keyHint(ArcadeKey.LEFT, "option.arcademod.back"), 0);
			}
			case SETTINGS -> {
				drawTitle(graphics, Option.SETTINGS.label);
				drawVolume(graphics, x, y - 30);
				drawFooter(graphics, volumeKeyHint(isEditingVolume()), 1);
				drawFooter(graphics, keyHint(ArcadeKey.LEFT, "option.arcademod.back"), 0);
			}
			case GAME -> renderGame(graphics);
			case GAME_OVER -> {
				drawCenteredText(graphics, Component.translatable("text.arcademod.gameover"), x, y - 20, WHITE);
				Component score = Component.translatable("text.arcademod.score").append(": " + game.score());
				drawCenteredText(graphics, score, x, y, WHITE);
			}
		}
	}

	private void drawTitle (GuiGraphics graphics, Component title) {
		drawCenteredText(graphics, title, centerX + BOARD_X, top + BOARD_Y + 2, WHITE);
	}

	/** Draws a line at the bottom of a page, counted from below. */
	private void drawFooter (GuiGraphics graphics, Component text, int line) {
		drawFittingText(graphics, text, left + BOARD_X + 2, top + GUI_HEIGHT - 16 - line * LINE, BOARD_WIDTH - 2, WHITE);
	}

	private void renderGame (GuiGraphics graphics) {
		int boardX = left + BOARD_X;
		int boardY = top + BOARD_Y;
		draw(graphics, boardX, boardY, GUI_WIDTH, 0, BOARD_WIDTH, BOARD_HEIGHT, isBoardLit() ? WHITE : BOARD_COLOR);

		if (game.phase() != Phase.READY) drawInvaders(graphics);
		drawTank(graphics);
		for (int i = 0; i < game.lives(); i++) {
			draw(graphics, boardX + i * LIFE_SPACING, boardY + BOARD_HEIGHT, 0, TANK_V, TANK, TANK);
		}
		Shot shot = game.shot();
		if (shot != null) drawSprite(graphics, shot.x(), shot.y(), 30, 301, 14, 4, RED);
		for (Bomb bomb : game.bombs()) {
			drawSprite(graphics, bomb.x(), bomb.y(), bomb.alternate() ? 257 : 240, 270, 14, 14, LOOKS.get(bomb.row()).color);
		}
		MysteryShip ship = game.ship();
		if (ship != null) drawSprite(graphics, ship.x(), SpaceInvadersGame.SHIP_Y, SHIP_U, INVADERS_V, INVADER, INVADER, color(ship));

		if (game.phase() == Phase.READY) {
			drawCenteredText(graphics, Component.translatable("text.arcademod.ready"), boardX + BOARD_WIDTH / 2, boardY + BOARD_HEIGHT / 2 + 13, READY_COLOR);
		}
		drawText(graphics, Component.translatable("text.arcademod.score").append(" " + game.score()), boardX + 10, boardY + 6, WHITE);
		drawText(graphics, Component.translatable("text.arcademod.level").append(" " + game.level()), boardX + 170, boardY + 6, WHITE);
	}

	/** The board blinks after a wave was cleared. */
	private boolean isBoardLit () {
		int ticks = game.phaseTicks() - BLINK_DELAY;
		return game.phase() == Phase.CLEARED && ticks >= 0 && ticks / BLINK_TICKS % 2 == 0;
	}

	private void drawInvaders (GuiGraphics graphics) {
		Formation formation = game.formation();
		int poseU = formation.isAlternatePose() ? INVADER : 0;
		for (Invader invader : formation.invaders()) {
			InvaderLook look = LOOKS.get(invader.row());
			drawSprite(graphics, formation.x(invader), formation.y(invader), look.u + poseU, INVADERS_V, INVADER, INVADER, look.color);
		}
	}

	private void drawTank (GuiGraphics graphics) {
		int x = left + BOARD_X + game.tankX() - TANK_OFFSET;
		int y = top + BOARD_Y + SpaceInvadersGame.TANK_Y - TANK_OFFSET;
		if (game.phase() != Phase.EXPLODING) {
			draw(graphics, x, y, 0, TANK_V, TANK, TANK);
			return;
		}
		int frame = game.phaseTicks() / EXPLOSION_FRAME_TICKS;
		if (frame < EXPLOSION_FRAMES) draw(graphics, x, y, frame * TANK, EXPLOSION_V, TANK, TANK);
	}

	private void drawSprite (GuiGraphics graphics, int x, int y, int u, int v, int width, int height, int color) {
		draw(graphics, left + BOARD_X + x - SPRITE_OFFSET, top + BOARD_Y + y - SPRITE_OFFSET, u, v, width, height, color);
	}

	private static int color (MysteryShip ship) {
		int red = ship.bright() ? 142 : 100;
		int green = ship.bright() ? brighten(ship.green()) : ship.green();
		int blue = ship.bright() ? brighten(ship.blue()) : ship.blue();
		return 0xFF000000 | red << 16 | green << 8 | blue;
	}

	private static int brighten (int component) {
		return Math.min(255, component * 10 / 7);
	}
}
