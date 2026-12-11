package io.github.frequin.sharedmaxhearts.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import io.github.frequin.sharedmaxhearts.MaxHearts;
import io.github.frequin.sharedmaxhearts.ModGameRules;
import io.github.frequin.sharedmaxhearts.TeamMaxHearts;

/**
 * Changing the {@code max_hearts} gamerule mid-game.
 *
 * <p>The gamerule is server-wide, so these tests run in their own environment (own batch, away
 * from the other tests), and restore the cap and the value when done.
 */
public class CapChangeGameTests {

	private static final String ENVIRONMENT = "shared_max_hearts_gametest:max_hearts_cap_change";

	@GameTest(environment = ENVIRONMENT)
	public void loweringTheCapBelowTheValueLowersTheValueAndRaisingItDoesNot(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		setCap(server, 20);
		TeamMaxHearts.set(server, new MaxHearts(16, false));
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setHealth(16.0f);

		runCommand(server, "gamerule shared_max_hearts:max_hearts 12");

		helper.assertValueEqual(TeamMaxHearts.get(server), new MaxHearts(12, false), "value after lowering the cap to 12");
		helper.assertValueEqual(player.getMaxHealth(), 12.0f, "max health after lowering the cap");
		helper.assertValueEqual(player.getHealth(), 12.0f, "current health brought down to the new cap");
		helper.assertTrue(player.hurtTime == 0, "no hurt animation");
		helper.assertTrue(player.isAlive(), "no death");

		runCommand(server, "gamerule shared_max_hearts:max_hearts 20");

		helper.assertValueEqual(TeamMaxHearts.get(server), new MaxHearts(12, false), "value after raising the cap back to 20");
		helper.assertValueEqual(player.getHealth(), 12.0f, "no healing when the cap rises");

		restore(server);
		helper.succeed();
	}

	@GameTest(environment = ENVIRONMENT)
	public void loweringTheCapToOrAboveTheValueChangesNothing(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		setCap(server, 20);
		TeamMaxHearts.set(server, new MaxHearts(10, false));

		runCommand(server, "gamerule shared_max_hearts:max_hearts 10");
		helper.assertValueEqual(TeamMaxHearts.get(server), new MaxHearts(10, false), "value equal to the new cap");

		TeamMaxHearts.set(server, new MaxHearts(0, true));
		runCommand(server, "gamerule shared_max_hearts:max_hearts 1");
		helper.assertValueEqual(TeamMaxHearts.get(server), new MaxHearts(0, true), "Game Over untouched");

		restore(server);
		helper.succeed();
	}

	private static void setCap(MinecraftServer server, int cap) {
		server.getGameRules().set(ModGameRules.MAX_HEARTS, cap, server);
	}

	private static void restore(MinecraftServer server) {
		setCap(server, MaxHearts.DEFAULT_CAP);
		TeamMaxHearts.set(server, new MaxHearts(MaxHearts.DEFAULT_CAP, false));
	}

	private static void runCommand(MinecraftServer server, String command) {
		server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command);
	}
}
