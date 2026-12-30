package superhb.arcademod.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockMakers;
import superhb.arcademod.block.PrizeCounterBlock;
import superhb.arcademod.client.ClientPayloadHandler;
import superhb.arcademod.client.gui.PrizeCounterScreen;
import superhb.arcademod.network.BuyPrizePayload;
import superhb.arcademod.network.CloseMachinePayload;

class PrizeCounterCloseTest {
	private ServerPlayer player;
	private Map<UUID, GlobalPos> counters;

	@BeforeAll
	static void bootstrap () {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@BeforeEach
	@SuppressWarnings("unchecked")
	void open () throws ReflectiveOperationException {
		player = mock(ServerPlayer.class, withSettings().mockMaker(MockMakers.INLINE));
		when(player.getUUID()).thenReturn(UUID.randomUUID());
		ServerLevel level = mock(ServerLevel.class, withSettings().mockMaker(MockMakers.INLINE));
		when(player.level()).thenReturn(level);
		when(level.dimension()).thenReturn(Level.OVERWORLD);
		Field inventory = ServerPlayer.class.getField("inventoryMenu");
		inventory.setAccessible(true);
		inventory.set(player, mock(InventoryMenu.class));
		player.containerMenu = player.inventoryMenu;
		Field field = ArcadeServer.class.getDeclaredField("OPEN_COUNTERS");
		field.setAccessible(true);
		counters = (Map<UUID, GlobalPos>)field.get(null);
		counters.put(player.getUUID(), GlobalPos.of(Level.OVERWORLD, BlockPos.ZERO));
	}

	@AfterEach
	void leave () {
		ArcadeServer.onPlayerLeave(player);
	}

	@Test
	void leavingReachClosesTheCounterOnce () {
		assertClosedOnce();
	}

	@Test
	void breakingTheCounterClosesItOnce () {
		when(player.canInteractWithBlock(BlockPos.ZERO, 4)).thenReturn(true);
		when(player.level().getBlockState(BlockPos.ZERO)).thenReturn(Blocks.AIR.defaultBlockState());
		assertClosedOnce();
	}

	private void assertClosedOnce () {
		var replies = new ArrayList<CloseMachinePayload>();
		assertFalse(ArcadeServer.checkPrizeCounter(player, replies::add));
		assertFalse(counters.containsKey(player.getUUID()));
		assertFalse(ArcadeServer.checkPrizeCounter(player, replies::add));
		assertEquals(List.of(new CloseMachinePayload(0)), replies);
		verify(player, never()).closeContainer();
	}

	@Test
	void reachableCounterStaysOpen () {
		when(player.canInteractWithBlock(BlockPos.ZERO, 4)).thenReturn(true);
		BlockState state = mock(BlockState.class, withSettings().mockMaker(MockMakers.INLINE));
		PrizeCounterBlock block = mock(PrizeCounterBlock.class, withSettings().mockMaker(MockMakers.INLINE));
		when(state.getBlock()).thenReturn(block);
		when(player.level().getBlockState(BlockPos.ZERO)).thenReturn(state);
		assertTrue(ArcadeServer.checkPrizeCounter(player, reply -> fail()));
		assertTrue(counters.containsKey(player.getUUID()));
	}

	@Test
	void lateBuyLeavesAnotherMenuAlone () {
		player.containerMenu = mock(AbstractContainerMenu.class);
		ArcadeServer.handleBuyPrize(new BuyPrizePayload(0, 1), player);
		verify(player, never()).closeContainer();
		assertFalse(counters.containsKey(player.getUUID()));
	}

	@Test
	void closeReplyOnlyDismissesTheCounter () {
		Minecraft client = mock(Minecraft.class, withSettings().mockMaker(MockMakers.INLINE));
		try (var minecraft = mockStatic(Minecraft.class, withSettings().mockMaker(MockMakers.INLINE))) {
			minecraft.when(Minecraft::getInstance).thenReturn(client);
			PrizeCounterScreen counter = mock(PrizeCounterScreen.class);
			client.screen = counter;
			ClientPayloadHandler.closeMachine(new CloseMachinePayload(0));
			verify(counter, never()).onClose();
			when(counter.hasPendingPurchase()).thenReturn(true);
			ClientPayloadHandler.closeMachine(new CloseMachinePayload(7));
			verify(counter, never()).onClose();
			ClientPayloadHandler.closeMachine(new CloseMachinePayload(0));
			verify(counter).onClose();
			client.screen = mock(Screen.class);
			ClientPayloadHandler.closeMachine(new CloseMachinePayload(0));
			verify(client.screen, never()).onClose();
		}
	}
}
