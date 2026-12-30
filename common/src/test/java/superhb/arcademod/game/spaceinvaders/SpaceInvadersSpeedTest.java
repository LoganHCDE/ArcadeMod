package superhb.arcademod.game.spaceinvaders;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.random.RandomGenerator;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import superhb.arcademod.game.spaceinvaders.Formation.Invader;
import superhb.arcademod.game.spaceinvaders.SpaceInvadersGame.Phase;
import superhb.arcademod.game.spaceinvaders.SpaceInvadersGame.Steering;

class SpaceInvadersSpeedTest {
	private static final RandomGenerator FIRST_INVADER = () -> 0;

	/** Distance the invaders and tank travel in 16 ticks, in pixels. */
	@ParameterizedTest
	@CsvSource({ "1, 12, 43", "2, 12, 43", "3, 16, 43", "4, 16, 48", "5, 32, 48", "19, 32, 48", "20, 32, 43" })
	void wavesGetFaster (int level, int invaders, int tank) {
		SpaceInvadersGame game = new SpaceInvadersGame(FIRST_INVADER, event -> {}, level);
		for (int i = 0; i < SpaceInvadersGame.READY_TICKS; i++) game.tick(Steering.NONE);
		assertEquals(Phase.PLAYING, game.phase());
		Invader invader = new Invader(0, 0);
		int invaderX = game.formation().x(invader);
		int tankX = game.tankX();

		for (int tick = 0; tick < 16; tick++) game.tick(Steering.RIGHT);

		assertEquals(invaders, invaderX - game.formation().x(invader), 1);
		assertEquals(tank, game.tankX() - tankX, 1);
	}
}
