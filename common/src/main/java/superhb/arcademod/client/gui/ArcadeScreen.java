package superhb.arcademod.client.gui;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.random.RandomGenerator;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;
import superhb.arcademod.ArcadeMod;
import superhb.arcademod.client.ArcadeKey;
import superhb.arcademod.client.sound.LoopingSound;
import superhb.arcademod.config.ClientConfig;
import superhb.arcademod.network.MachineActionPayload;
import superhb.arcademod.network.MachineInputPayload;
import superhb.arcademod.network.OpenMachinePayload;
import superhb.arcademod.platform.Platform;
import superhb.arcademod.registry.ArcadeSounds;

/**
 * Base of all arcade machine screens. It takes the coins, talks to the server, and offers helpers for drawing, sound and
 * input. A game draws itself in its own pixel coordinates: ({@link #left}, {@link #top}) is the upper left corner of the
 * machine's texture, and everything is scaled to fit the window.
 */
public abstract class ArcadeScreen extends Screen {
	protected static final int WHITE = 0xFFFFFFFF;
	protected static final int GRAY = 0xFF808080;
	protected static final int RED = 0xFFFF0000;

	private static final ResourceLocation ARROWS = ArcadeMod.id("textures/gui/gui_arrows.png");
	private static final int ARROWS_SIZE = 128;
	private static final int BUTTON_HEIGHT = 20;

	private final OpenMachinePayload machine;
	private final ResourceLocation texture;
	private final int textureSize;
	private final int guiWidth;
	private final int guiHeight;
	private final float preferredScale;

	/** Upper left corner of the machine's texture. */
	protected int left, top;
	/** Center of the machine's texture. */
	protected int centerX, centerY;
	private float scale = 1;
	private long nextInputReport;

	private boolean waitingForCoins;
	private boolean coinsRejected;
	private boolean playing;
	private boolean closed;
	private boolean editingVolume;
	private int pendingVolume;

	private Button insertCoinButton;
	private final LinkedHashSet<ArcadeKey> heldKeys = new LinkedHashSet<>();
	private final Map<SoundEvent, LoopingSound> loops = new HashMap<>();

	/**
	 * @param machine        what the server said about the machine
	 * @param texture        square texture that contains the background of the machine at (0, 0)
	 * @param textureSize    width and height of the texture file
	 * @param guiWidth       width of the background
	 * @param guiHeight      height of the background
	 * @param preferredScale scale of the machine, reduced automatically if the window is too small
	 */
	protected ArcadeScreen (OpenMachinePayload machine, ResourceLocation texture, int textureSize, int guiWidth, int guiHeight, float preferredScale) {
		super(Component.translatable(machine.game().translationKey()));
		this.machine = machine;
		this.texture = texture;
		this.textureSize = textureSize;
		this.guiWidth = guiWidth;
		this.guiHeight = guiHeight;
		this.preferredScale = preferredScale;
		waitingForCoins = machine.coinsRequired();
	}

	/** Identifies the visit to the machine that this screen belongs to. */
	public final int session () {
		return machine.session();
	}

	// What a game implements

	/** Runs 20 times per second once the coins are paid, both in the menus and in the game. */
	protected abstract void tickMachine ();

	/** Draws everything on top of the background once the coins are paid. The mouse position is in the machine's coordinates. */
	protected abstract void renderMachine (GuiGraphics graphics, int mouseX, int mouseY);

	/** Called once when a control is pressed. Use {@link #isHeld} for controls that act while they are held down. */
	protected abstract void onKeyPressed (ArcadeKey key);

	/** Tickets the current game is worth. Paid when the player leaves in the middle of a game. */
	protected abstract int earnedTickets ();

	/** Goes back to the main menu of the game. Called before the first game and after {@link #returnToMenu}. */
	protected abstract void showMainMenu ();

	/** Horizontal center of the insert coin page relative to the center of the machine. */
	protected int insertCoinOffset () {
		return 0;
	}

	/** Distance between the insert coin button and the bottom of the machine. */
	protected int insertCoinButtonBottom () {
		return 30;
	}

	// Game flow

	/** Uses up the coins and starts a game. */
	protected final void startGame () {
		playing = true;
		send(MachineActionPayload.Action.START, 0);
	}

	/** Ends the game and pays the tickets it is worth. The game can keep showing its game over page. */
	protected final void finishGame () {
		if (!playing) return;
		playing = false;
		stopLoops();
		send(MachineActionPayload.Action.FINISH, Math.max(0, earnedTickets()));
	}

	/** Leaves the game over page. Asks for new coins if they are needed. */
	protected final void returnToMenu () {
		waitingForCoins = machine.coinsRequired();
		coinsRejected = false;
		showMainMenu();
		updateButton();
	}

	/** Randomness for a new game. RandomGenerator.getDefault() is not an option, because it crashes on Forge. */
	protected static RandomGenerator createRandom () {
		return new Random();
	}

	/** Whether a game is running that has not been finished yet. */
	protected final boolean isPlaying () {
		return playing;
	}

	/** Called when the server answered an attempt to insert coins. */
	public final void onCoinResult (boolean accepted) {
		if (closed || !waitingForCoins) return;
		waitingForCoins = !accepted;
		coinsRejected = !accepted;
		updateButton();
	}

	private void insertCoins () {
		play(ArcadeSounds.INSERT_COIN);
		send(MachineActionPayload.Action.INSERT_COINS, 0);
	}

	private void send (MachineActionPayload.Action action, int tickets) {
		sendToServer(new MachineActionPayload(machine.session(), action, tickets));
	}

	protected void sendToServer (CustomPacketPayload payload) {
		// The connection is already gone when the screen closes because the player disconnected.
		if (minecraft.getConnection() != null) Platform.INSTANCE.sendToServer(payload);
	}

	/** Only report new input. A held key or an open screen alone is not activity. */
	protected final void reportInput (String control) {
		if (!playing) return;
		long now = Util.getMillis();
		if (now < nextInputReport) return;
		MachineInputPayload input = new MachineInputPayload(machine.session(), control);
		if (!input.appliesTo(machine.game())) return;
		// Paddle movement can arrive many times per frame.
		nextInputReport = now + 1000;
		sendToServer(input);
	}

	/** Converts a mouse position to the coordinates of the machine. */
	protected final double toMachine (double screenPosition) {
		return screenPosition / scale;
	}

	// Drawing

	/** Draws a part of the machine's texture. */
	protected final void draw (GuiGraphics graphics, int x, int y, int u, int v, int width, int height) {
		draw(graphics, x, y, u, v, width, height, WHITE);
	}

	/** Draws a part of the machine's texture multiplied with an ARGB color. */
	protected final void draw (GuiGraphics graphics, int x, int y, int u, int v, int width, int height, int color) {
		graphics.blit(RenderType::guiTextured, texture, x, y, u, v, width, height, textureSize, textureSize, color);
	}

	protected final void drawText (GuiGraphics graphics, Component text, int x, int y, int color) {
		graphics.drawString(font, text, x, y, color, false);
	}

	/** Draws text smaller if it is too wide. The names of keys are long in some languages. */
	protected final void drawFittingText (GuiGraphics graphics, Component text, int x, int y, int maxWidth, int color) {
		int width = font.width(text);
		if (width <= maxWidth) {
			drawText(graphics, text, x, y, color);
			return;
		}
		float size = (float)maxWidth / width;
		graphics.pose().pushPose();
		graphics.pose().translate(x, y, 0);
		graphics.pose().scale(size, size, 1);
		drawText(graphics, text, 0, 0, color);
		graphics.pose().popPose();
	}

	protected final void drawCenteredText (GuiGraphics graphics, Component text, int x, int y, int color) {
		drawText(graphics, text, x - font.width(text) / 2, y, color);
	}

	protected final void drawLeftArrow (GuiGraphics graphics, int x, int y) {
		drawArrow(graphics, x, y, 7, 7, 11);
	}

	protected final void drawRightArrow (GuiGraphics graphics, int x, int y) {
		drawArrow(graphics, x, y, 0, 7, 11);
	}

	protected final void drawUpArrow (GuiGraphics graphics, int x, int y) {
		drawArrow(graphics, x, y, 25, 11, 7);
	}

	protected final void drawDownArrow (GuiGraphics graphics, int x, int y) {
		drawArrow(graphics, x, y, 14, 11, 7);
	}

	private void drawArrow (GuiGraphics graphics, int x, int y, int u, int width, int height) {
		graphics.blit(RenderType::guiTextured, ARROWS, x, y, u, 0, width, height, ARROWS_SIZE, ARROWS_SIZE);
	}

	/** Text such as "[Left] Back". */
	protected static Component keyHint (ArcadeKey key, String translationKey) {
		return key.label().copy().append(" ").append(Component.translatable(translationKey));
	}

	@Override
	public void renderBackground (GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.renderBackground(graphics, mouseX, mouseY, partialTick);
		graphics.pose().pushPose();
		graphics.pose().scale(scale, scale, 1);
		draw(graphics, left, top, 0, 0, guiWidth, guiHeight);
		if (waitingForCoins) renderInsertCoinPage(graphics);
		else renderMachine(graphics, (int)Math.round(toMachine(mouseX)), (int)Math.round(toMachine(mouseY)));
		graphics.pose().popPose();
	}

	private void renderInsertCoinPage (GuiGraphics graphics) {
		int x = centerX + insertCoinOffset();
		drawCenteredText(graphics, Component.translatable("button.arcademod.insert").append("..."), x, centerY, WHITE);
		if (coinsRejected) {
			int cost = machine.game().cost();
			String key = cost == 1 ? "text.arcademod.needed" : "text.arcademod.needed_plural";
			drawCenteredText(graphics, Component.translatable(key, cost), x, centerY + 10, RED);
		}
	}

	// Volume setting

	protected final boolean isEditingVolume () {
		return editingVolume;
	}

	/** Handles a control on a page that shows the volume. Returns false if the page should handle it, for example to go back. */
	protected final boolean onVolumeKeyPressed (ArcadeKey key) {
		if (key == ArcadeKey.SELECT) {
			if (editingVolume) ClientConfig.setVolume(pendingVolume);
			else pendingVolume = ClientConfig.volume();
			editingVolume = !editingVolume;
			return true;
		}
		if (!editingVolume) return false;
		if (key == ArcadeKey.LEFT) pendingVolume = Math.max(0, pendingVolume - 10);
		if (key == ArcadeKey.RIGHT) pendingVolume = Math.min(100, pendingVolume + 10);
		return true;
	}

	protected final void drawVolume (GuiGraphics graphics, int x, int y) {
		int color = editingVolume ? WHITE : GRAY;
		int volume = editingVolume ? pendingVolume : ClientConfig.volume();
		int steps = volume / 10;
		drawCenteredText(graphics, Component.translatable("text.arcademod.volume"), x, y, WHITE);
		drawCenteredText(graphics, Component.literal("[" + "||".repeat(steps) + " ".repeat(10 - steps) + "] " + volume + "%"), x, y + 10, color);
	}

	/** Shows which key edits or saves the volume. */
	protected static Component volumeKeyHint (boolean editing) {
		return keyHint(ArcadeKey.SELECT, editing ? "text.arcademod.save" : "text.arcademod.edit");
	}

	// Sound

	protected final void play (SoundEvent sound) {
		float volume = ClientConfig.volume() / 100F;
		if (volume > 0) minecraft.getSoundManager().play(uiSound(sound, volume));
	}

	/** Comes from the machine the player looks at, so it is equally loud everywhere and uses the volume for blocks. */
	private static SoundInstance uiSound (SoundEvent sound, float volume) {
		return new SimpleSoundInstance(sound.location(), SoundSource.BLOCKS, volume, 1, SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true);
	}

	/** Makes sure that a sound repeats. Can be called every tick. */
	protected final void loop (SoundEvent sound) {
		loop(sound, 1);
	}

	protected final void loop (SoundEvent sound, float loudness) {
		SoundManager manager = minecraft.getSoundManager();
		LoopingSound running = loops.get(sound);
		if (running != null && !running.isStopped() && manager.isActive(running)) return;
		LoopingSound started = new LoopingSound(sound, loudness);
		loops.put(sound, started);
		manager.play(started);
	}

	protected final void stopLoop (SoundEvent sound) {
		LoopingSound running = loops.remove(sound);
		if (running != null) {
			running.finish();
			minecraft.getSoundManager().stop(running);
		}
	}

	protected final void stopLoops () {
		Set.copyOf(loops.keySet()).forEach(this::stopLoop);
	}

	// Input

	protected final boolean isHeld (ArcadeKey key) {
		return heldKeys.contains(key);
	}

	/** The last horizontal key still held, including presses before the game started. */
	@Nullable
	protected final ArcadeKey horizontalKey () {
		for (ArcadeKey key : heldKeys.reversed()) {
			if (key == ArcadeKey.LEFT || key == ArcadeKey.RIGHT) return key;
		}
		return null;
	}

	protected final void setCursorVisible (boolean visible) {
		GLFW.glfwSetInputMode(minecraft.getWindow().getWindow(), GLFW.GLFW_CURSOR, visible ? GLFW.GLFW_CURSOR_NORMAL : GLFW.GLFW_CURSOR_HIDDEN);
	}

	@Override
	public boolean keyPressed (int keyCode, int scanCode, int modifiers) {
		if (closed) return true;
		if (keyCode == GLFW.GLFW_KEY_ESCAPE && editingVolume) {
			editingVolume = false;
			return true;
		}
		ArcadeKey key = ArcadeKey.find(keyCode, scanCode);
		if (key == null) return super.keyPressed(keyCode, scanCode, modifiers);
		return press(key);
	}

	private boolean press (ArcadeKey key) {
		// The window repeats the event while a key is held down.
		if (closed || !heldKeys.add(key)) return true;
		if (!waitingForCoins) onKeyPressed(key);
		else if (key == ArcadeKey.SELECT) insertCoins();
		reportInput(key.id());
		return true;
	}

	@Override
	public boolean keyReleased (int keyCode, int scanCode, int modifiers) {
		ArcadeKey key = ArcadeKey.find(keyCode, scanCode);
		if (key != null) heldKeys.remove(key);
		return super.keyReleased(keyCode, scanCode, modifiers);
	}

	@Override
	public boolean mouseClicked (double mouseX, double mouseY, int button) {
		// Let the insert coin button handle a click on it just once.
		if (super.mouseClicked(mouseX, mouseY, button)) return true;
		ArcadeKey key = ArcadeKey.findMouse(button);
		return key != null && press(key);
	}

	@Override
	public boolean mouseReleased (double mouseX, double mouseY, int button) {
		ArcadeKey key = ArcadeKey.findMouse(button);
		if (key != null) heldKeys.remove(key);
		return super.mouseReleased(mouseX, mouseY, button) || key != null;
	}

	/** Entry above the selected one in a menu, starting over at the bottom. */
	protected static <T extends Enum<T>> T previous (T[] entries, T selected) {
		return entries[(selected.ordinal() + entries.length - 1) % entries.length];
	}

	/** Entry below the selected one in a menu, starting over at the top. */
	protected static <T extends Enum<T>> T next (T[] entries, T selected) {
		return entries[(selected.ordinal() + 1) % entries.length];
	}

	// Screen

	@Override
	protected void init () {
		scale = Math.min(preferredScale, Math.min((float)width / guiWidth, (float)height / guiHeight));
		centerX = Math.round(width / 2F / scale);
		centerY = Math.round(height / 2F / scale);
		left = centerX - guiWidth / 2;
		top = centerY - guiHeight / 2;

		Component label = Component.translatable("button.arcademod.insert");
		int buttonWidth = font.width(label) + 12;
		int buttonX = Math.round((centerX + insertCoinOffset()) * scale) - buttonWidth / 2;
		int buttonY = Math.round((top + guiHeight - insertCoinButtonBottom()) * scale);
		insertCoinButton = addRenderableWidget(new InsertCoinButton(buttonX, buttonY, buttonWidth, label));
		updateButton();
	}

	private void updateButton () {
		if (insertCoinButton != null) insertCoinButton.visible = waitingForCoins && !closed;
	}

	@Override
	public final void tick () {
		// A resource pack prompt can restore this screen after the server session ended.
		if (closed) {
			if (minecraft.screen == this) onClose();
		} else if (!waitingForCoins) tickMachine();
	}

	/** Runs for every way to leave the screen, so the player always gets the tickets or the unused coins. */
	@Override
	public void removed () {
		if (closed) return;
		closed = true;
		finishGame();
		stopLoops();
		send(MachineActionPayload.Action.CLOSE, 0);
	}

	@Override
	public boolean isPauseScreen () {
		return false;
	}

	private final class InsertCoinButton extends Button {
		InsertCoinButton (int x, int y, int width, Component label) {
			super(x, y, width, BUTTON_HEIGHT, label, button -> insertCoins(), DEFAULT_NARRATION);
		}

		/** The coin makes its own sound. */
		@Override
		public void playDownSound (SoundManager manager) {}
	}
}
