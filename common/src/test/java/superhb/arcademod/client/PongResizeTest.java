package superhb.arcademod.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

import com.mojang.blaze3d.platform.Window;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Random;
import net.minecraft.SharedConstants;
import net.minecraft.client.InputType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.Font;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.Test;
import org.mockito.MockMakers;
import superhb.arcademod.client.game.PongScreen;
import superhb.arcademod.game.ArcadeGame;
import superhb.arcademod.game.pong.PongGame;
import superhb.arcademod.network.OpenMachinePayload;

class PongResizeTest {
	@Test
	void resizeTracksTheMouseWithoutWaitingForMovement () throws ReflectiveOperationException {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		Minecraft client = mock(Minecraft.class);
		when(client.getLastInputType()).thenReturn(InputType.NONE);
		Window window = mock(Window.class, withSettings().mockMaker(MockMakers.INLINE));
		when(client.getWindow()).thenReturn(window);
		when(window.getScreenHeight()).thenReturn(780);
		MouseHandler mouse = mock(MouseHandler.class);
		when(mouse.ypos()).thenReturn(390.0);
		Field handler = Minecraft.class.getField("mouseHandler");
		handler.setAccessible(true);
		handler.set(client, mouse);

		PongScreen screen = new PongScreen(new OpenMachinePayload(1, ArcadeGame.PONG, false)) {
			{
				minecraft = client;
				font = mock(Font.class);
			}
		};
		Field pong = PongScreen.class.getDeclaredField("pong");
		pong.setAccessible(true);
		screen.resize(client, 436, 260);
		assertNull(pong.get(screen));
		verifyNoInteractions(mouse);

		// Enter the game without grabbing the cursor or contacting a server.
		PongGame game = new PongGame(new Random(1));
		pong.set(screen, game);
		Field page = PongScreen.class.getDeclaredField("page");
		page.setAccessible(true);
		page.set(screen, Arrays.stream(page.getType().getEnumConstants()).filter(p -> p.toString().equals("GAME")).findFirst().orElseThrow());

		// Same mouse height at GUI scale 3. Only the window bottom moved.
		screen.resize(client, 436, 260);
		screen.mouseMoved(0, 130);
		assertEquals(75, game.playerY());
		when(window.getScreenHeight()).thenReturn(990);
		screen.resize(client, 436, 330);
		assertSame(game, pong.get(screen));
		assertEquals(40, game.playerY());
		screen.mouseMoved(42, 130);
		assertEquals(40, game.playerY());
	}
}
