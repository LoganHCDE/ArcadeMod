package superhb.arcademod.client.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import superhb.arcademod.server.Prize;

class PrizeCounterScreenTest {
	private PrizeCounterScreen screen;

	@BeforeAll
	static void bootstrap () {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	private void scrollDown (double distance, int times) {
		for (int i = 0; i < times; i++) screen.mouseScrolled(0, 0, 0, -distance);
	}

	private int selected () throws ReflectiveOperationException {
		Field field = PrizeCounterScreen.class.getDeclaredField("selected");
		field.setAccessible(true);
		return field.getInt(screen);
	}

	@BeforeEach
	void open () {
		Prize prize = new Prize(new ItemStack(Items.DIAMOND), 1);
		screen = new PrizeCounterScreen(Component.empty(), List.of(prize, prize, prize, prize, prize, prize));
	}

	@Test
	void mouseWheelMovesOnePrizePerNotch () throws ReflectiveOperationException {
		scrollDown(1, 2);
		assertEquals(2, selected());
		scrollDown(3, 1);
		assertEquals(3, selected());
		assertFalse(screen.mouseScrolled(0, 0, 1, 0));
	}

	/** Touchpads report a movement in many small steps. */
	@Test
	void touchpadNeedsTheDistanceOfANotch () throws ReflectiveOperationException {
		scrollDown(0.25, 3);
		assertEquals(0, selected());
		scrollDown(0.25, 1);
		assertEquals(1, selected());
		scrollDown(0.25, 4);
		assertEquals(2, selected());
	}

	@Test
	void amountFractionsCannotChangeThePrize () throws ReflectiveOperationException {
		assertTrue(screen.mouseScrolled(90, 0, 0, -0.75));
		scrollDown(0.25, 1);
		assertEquals(0, selected());
		scrollDown(0.25, 3);
		assertEquals(1, selected());
	}

	@Test
	void reversingDirectionDiscardsThePreviousFraction () throws ReflectiveOperationException {
		scrollDown(0.75, 1);
		screen.mouseScrolled(0, 0, 0, 0.25);
		scrollDown(0.25, 1);
		assertEquals(0, selected());
		screen.mouseScrolled(0, 0, 0, 1);
		assertEquals(5, selected());
	}
}
