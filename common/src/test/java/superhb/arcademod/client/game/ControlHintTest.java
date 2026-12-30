package superhb.arcademod.client.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.server.Bootstrap;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import superhb.arcademod.client.ArcadeKey;
import superhb.arcademod.game.ArcadeGame;
import superhb.arcademod.network.OpenMachinePayload;

class ControlHintTest {
	@BeforeAll
	static void bootstrap () {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@ParameterizedTest
	@ValueSource(ints = {80, 126, 180})
	void snakeHintsFitTheBoardWithoutEnlargingShortLabels (int width) {
		Font text = mock(Font.class);
		when(text.width(any(FormattedText.class))).thenReturn(width);
		SnakeScreen screen = new SnakeScreen(new OpenMachinePayload(1, ArcadeGame.SNAKE, false)) {
			{
				font = text;
			}
		};
		screen.onKeyPressed(ArcadeKey.UP);
		screen.onKeyPressed(ArcadeKey.SELECT);

		PoseStack pose = new PoseStack();
		GuiGraphics graphics = mock(GuiGraphics.class);
		when(graphics.pose()).thenReturn(pose);
		List<Float> ends = new ArrayList<>();
		when(graphics.drawString(eq(text), any(Component.class), anyInt(), anyInt(), anyInt(), eq(false))).thenAnswer(call -> {
			Component label = call.getArgument(1);
			int x = call.getArgument(2);
			if (label.getString().startsWith("[")) {
				ends.add(pose.last().pose().transformPosition(x + width, 0, 0, new Vector3f()).x);
			}
			return 0;
		});
		screen.renderMachine(graphics, 0, 0);
		assertEquals(6, ends.size());
		// Hints start at 14 and the right border starts at 140.
		for (float end : ends) assertEquals(Math.min(14 + width, 140), end, 0.001F);
		assertEquals(1, pose.last().pose().m00());
	}
}
