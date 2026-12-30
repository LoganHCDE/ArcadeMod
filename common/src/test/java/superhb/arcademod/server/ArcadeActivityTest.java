package superhb.arcademod.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

import io.netty.buffer.Unpooled;
import java.lang.reflect.Field;
import java.util.Map;
import java.util.UUID;
import net.minecraft.SharedConstants;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;
import org.mockito.MockMakers;
import superhb.arcademod.block.ArcadeMachineBlock;
import superhb.arcademod.client.game.TetrisScreen;
import superhb.arcademod.game.ArcadeGame;
import superhb.arcademod.network.MachineActionPayload;
import superhb.arcademod.network.MachineInputPayload;
import superhb.arcademod.network.OpenMachinePayload;
import superhb.arcademod.registry.ArcadeItems;

class ArcadeActivityTest {
	private ServerPlayer player;
	private MachineSession session;
	private long now = 100_000;

	@BeforeAll
	static void bootstrap () {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@BeforeEach
	@SuppressWarnings("unchecked")
	void open () throws ReflectiveOperationException {
		player = mock(ServerPlayer.class, withSettings().mockMaker(MockMakers.INLINE));
		UUID id = new UUID(42, 7);
		when(player.getUUID()).thenReturn(id);
		when(player.isCreative()).thenReturn(true);
		when(player.getRootVehicle()).thenReturn(player);
		when(player.canInteractWithBlock(BlockPos.ZERO, 4)).thenReturn(true);
		doCallRealMethod().when(player).resetLastActionTime();
		when(player.getLastActionTime()).thenCallRealMethod();
		ServerLevel level = mock(ServerLevel.class, withSettings().mockMaker(MockMakers.INLINE));
		when(player.level()).thenReturn(level);
		when(player.serverLevel()).thenReturn(level);
		when(level.dimension()).thenReturn(Level.OVERWORLD);
		BlockState state = mock(BlockState.class, withSettings().mockMaker(MockMakers.INLINE));
		ArcadeMachineBlock block = mock(ArcadeMachineBlock.class);
		when(block.game()).thenReturn(ArcadeGame.TETRIS);
		when(state.getBlock()).thenReturn(block);
		when(level.getBlockState(BlockPos.ZERO)).thenReturn(state);
		session = new MachineSession(7, ArcadeGame.TETRIS, GlobalPos.of(Level.OVERWORLD, BlockPos.ZERO), false, new TicketAllowance());
		Field field = ArcadeServer.class.getDeclaredField("SESSIONS");
		field.setAccessible(true);
		((Map<UUID, MachineSession>)field.get(null)).put(id, session);
	}

	@AfterEach
	void close () {
		ArcadeServer.onPlayerLeave(player);
	}

	@Test
	void inputCodecKeepsTheSessionAndControl () {
		var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
		try {
			var paddle = new MachineInputPayload(1234, "paddle");
			MachineInputPayload.CODEC.encode(buffer, paddle);
			assertEquals(paddle, MachineInputPayload.CODEC.decode(buffer));
			assertTrue(paddle.appliesTo(ArcadeGame.PONG));
			assertFalse(new MachineInputPayload(7, "up").appliesTo(ArcadeGame.PONG));
			assertFalse(new MachineInputPayload(7, "down").appliesTo(ArcadeGame.SPACE_INVADERS));
		} finally {
			buffer.release();
		}
	}

	@Test
	void onlyAcceptedStartsCount () {
		ArcadeServer.handleMachineAction(new MachineActionPayload(8, MachineActionPayload.Action.START, 0), player);
		verify(player, never()).resetLastActionTime();
		var start = new MachineActionPayload(7, MachineActionPayload.Action.START, 0);
		ArcadeServer.handleMachineAction(start, player);
		ArcadeServer.handleMachineAction(start, player);
		verify(player).resetLastActionTime();
	}

	@Test
	void onlyCompletedTransactionsCount () {
		MachineSession paid = new MachineSession(8, session.game(), session.pos(), true, new TicketAllowance());
		Prize prize = new Prize(new ItemStack(Items.APPLE), 3);
		try (var inventory = mockStatic(Inventories.class, withSettings().mockMaker(MockMakers.INLINE))) {
			assertFalse(ArcadeServer.insertCoins(player, paid));
			assertTrue(paid.acceptsCoins());
			assertFalse(ArcadeServer.buyPrize(player, prize, 2));
			assertFalse(ArcadeServer.buyPrize(player, new Prize(prize.stack(), Integer.MAX_VALUE), 2));
			verify(player, never()).resetLastActionTime();

			inventory.when(() -> Inventories.take(player, ArcadeItems.COIN, 2)).thenReturn(true);
			inventory.when(() -> Inventories.take(player, ArcadeItems.TICKET, 6)).thenReturn(true);
			assertTrue(ArcadeServer.insertCoins(player, paid));
			assertFalse(paid.acceptsCoins());
			verify(player).resetLastActionTime();
			assertTrue(ArcadeServer.buyPrize(player, prize, 2));
			inventory.verify(() -> Inventories.give(player, prize.stack(), 2));
			verify(player, times(2)).resetLastActionTime();
		}
	}

	@Test
	void rejectsInputOutsideTheRunningGame () {
		var right = new MachineInputPayload(7, "right");
		ArcadeServer.handleMachineInput(right, player);
		session.start(0);
		ArcadeServer.handleMachineInput(new MachineInputPayload(8, "right"), player);
		ArcadeServer.handleMachineInput(new MachineInputPayload(7, "paddle"), player);
		ArcadeServer.handleMachineInput(new MachineInputPayload(7, "select"), player);
		when(player.isSpectator()).thenReturn(true);
		ArcadeServer.handleMachineInput(right, player);
		when(player.isSpectator()).thenReturn(false);
		when(player.canInteractWithBlock(BlockPos.ZERO, 4)).thenReturn(false);
		ArcadeServer.handleMachineInput(right, player);
		when(player.canInteractWithBlock(BlockPos.ZERO, 4)).thenReturn(true);
		assertEquals(10, session.finish(100, 0));
		ArcadeServer.handleMachineInput(right, player);
		verify(player, never()).resetLastActionTime();
	}

	@Test
	void gameplayCountsButAnIdleScreenStillTimesOut () throws ReflectiveOperationException {
		// Run the vanilla idle check without an actual connection or a minute-long sleep.
		ServerGamePacketListenerImpl listener = mock(ServerGamePacketListenerImpl.class, withSettings().mockMaker(MockMakers.INLINE));
		listener.player = player;
		MinecraftServer server = mock(MinecraftServer.class);
		when(server.getPlayerIdleTimeout()).thenReturn(1);
		Field serverField = ServerCommonPacketListenerImpl.class.getDeclaredField("server");
		serverField.setAccessible(true);
		serverField.set(listener, server);
		for (String name : new String[]{"chatSpamThrottler", "dropSpamThrottler"}) {
			Field field = ServerGamePacketListenerImpl.class.getDeclaredField(name);
			field.setAccessible(true);
			field.set(listener, mock(field.getType(), withSettings().mockMaker(MockMakers.INLINE)));
		}
		doCallRealMethod().when(listener).tick();
		try (var clock = mockStatic(Util.class, withSettings().mockMaker(MockMakers.INLINE).defaultAnswer(call ->
				call.getMethod().getName().equals("getMillis") ? now : call.callRealMethod()))) {
			player.resetLastActionTime();
			TetrisScreen screen = new TetrisScreen(new OpenMachinePayload(7, ArcadeGame.TETRIS, false)) {
				{
					minecraft = mock(Minecraft.class);
					when(minecraft.getSoundManager()).thenReturn(mock(SoundManager.class));
				}

				@Override
				protected void sendToServer (CustomPacketPayload payload) {
					if (payload instanceof MachineActionPayload action) ArcadeServer.handleMachineAction(action, player);
					if (payload instanceof MachineInputPayload input) ArcadeServer.handleMachineInput(input, player);
				}
			};
			screen.tick();
			verify(player).resetLastActionTime();
			press(screen, GLFW.GLFW_KEY_ENTER);
			press(screen, GLFW.GLFW_KEY_ENTER);
			for (int i = 0; i < 3; i++) {
				now += 21_000;
				if (i == 2) screen.keyPressed(GLFW.GLFW_KEY_RIGHT, 0, 0);
				else press(screen, i == 1 ? GLFW.GLFW_KEY_LEFT : GLFW.GLFW_KEY_RIGHT);
				screen.tick();
				assertEquals(now, player.getLastActionTime());
				listener.tick();
			}
			verify(listener, never()).disconnect(any(Component.class));
			// Neither a repeated key event nor a control ignored by this game counts.
			now += 61_000;
			screen.keyPressed(GLFW.GLFW_KEY_RIGHT, 0, 0);
			screen.tick();
			press(screen, GLFW.GLFW_KEY_ENTER);
			listener.tick();
			verify(listener).disconnect(Component.translatable("multiplayer.disconnect.idling"));
		}
	}

	private void press (TetrisScreen screen, int key) {
		screen.keyPressed(key, 0, 0);
		screen.keyReleased(key, 0, 0);
	}
}
