package io.github.frequin.sharedmaxhearts.gametest;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.CommandSource;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.server.permissions.PermissionSet;

import io.github.frequin.sharedmaxhearts.MaxHearts;
import io.github.frequin.sharedmaxhearts.ModGameRules;
import io.github.frequin.sharedmaxhearts.TeamMaxHearts;

/**
 * {@code /maxhearts set <half-hearts>} (op level 2).
 *
 * <p>Global attachments and gamerules are server-wide and the tests of a batch start in the same
 * tick, so each test sets the state it needs, asserts synchronously and restores the default.
 */
public class MaxHeartsSetGameTests {

	private static void reset(MinecraftServer server, int cap, int value) {
		server.getGameRules().set(ModGameRules.MAX_HEARTS, cap, server);
		TeamMaxHearts.set(server, new MaxHearts(value, false));
	}

	@GameTest
	public void anOpSetsTheValueAndPlayersHealthFollows(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		reset(server, 20, 20);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setHealth(20.0f);

		String out = run(server, LevelBasedPermissionSet.GAMEMASTER, "maxhearts set 16");

		helper.assertValueEqual(out, "Max Hearts set to 8 (16 in half-hearts)", "feedback");
		helper.assertValueEqual(TeamMaxHearts.get(server).halfHearts(), 16, "stored value");
		helper.assertValueEqual(player.getMaxHealth(), 16.0f, "max health");
		helper.assertValueEqual(player.getHealth(), 16.0f, "current health brought down to the new value");
		reset(server, 20, 20);
		helper.succeed();
	}

	@GameTest
	public void aValueAboveTheCapIsRefused(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		reset(server, 20, 14);

		String out = run(server, LevelBasedPermissionSet.GAMEMASTER, "maxhearts set 30");

		helper.assertValueEqual(out, "Value above the cap: 10 (20 in half-hearts)", "refusal");
		helper.assertValueEqual(TeamMaxHearts.get(server).halfHearts(), 14, "value unchanged");
		reset(server, 20, 20);
		helper.succeed();
	}

	@GameTest
	public void aNonOpCannotSet(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		reset(server, 20, 14);

		run(server, LevelBasedPermissionSet.ALL, "maxhearts set 4");

		helper.assertValueEqual(TeamMaxHearts.get(server).halfHearts(), 14, "value unchanged");
		helper.assertTrue(!server.getCommands().getDispatcher().getRoot().getChild("maxhearts").getChild("set")
				.canUse(server.createCommandSourceStack().withPermission(LevelBasedPermissionSet.ALL)), "set hidden from non-ops");
		reset(server, 20, 20);
		helper.succeed();
	}

	/** Runs a command with the given permissions and returns its first feedback line. */
	private static String run(MinecraftServer server, PermissionSet permissions, String command) {
		List<Component> out = new ArrayList<>();
		CommandSource capture = new CommandSource() {
			@Override public void sendSystemMessage(Component message) { out.add(message); }
			@Override public boolean acceptsSuccess() { return true; }
			@Override public boolean acceptsFailure() { return true; }
			@Override public boolean shouldInformAdmins() { return false; }
		};
		server.getCommands().performPrefixedCommand(
				server.createCommandSourceStack().withSource(capture).withPermission(permissions), command);
		return out.isEmpty() ? "<no output>" : out.getFirst().getString();
	}
}
