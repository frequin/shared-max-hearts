package io.github.frequin.sharedmaxhearts.gametest;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonPrimitive;
import com.mojang.serialization.JsonOps;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.CommandSource;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import io.github.frequin.sharedmaxhearts.MaxHearts;
import io.github.frequin.sharedmaxhearts.MaxHeartsAttachment;
import io.github.frequin.sharedmaxhearts.ModGameRules;
import io.github.frequin.sharedmaxhearts.TeamMaxHearts;

/**
 * The shared Max Hearts: storage, application to players, {@code /maxhearts get}.
 *
 * <p>Global attachments and gamerules are server-wide and the tests of a batch run in the same
 * tick, so each test sets the state it needs and asserts synchronously.
 */
public class MaxHeartsGameTests {

	private static void reset(MinecraftServer server, int cap, int value) {
		server.getGameRules().set(ModGameRules.MAX_HEARTS, cap, server);
		TeamMaxHearts.set(server, new MaxHearts(value, false));
	}

	@GameTest
	public void aNewWorldStartsAtTheCap(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		server.getGameRules().set(ModGameRules.MAX_HEARTS, 12, server);
		server.globalAttachments().removeAttached(MaxHeartsAttachment.TYPE);

		helper.assertValueEqual(TeamMaxHearts.get(server), new MaxHearts(12, false), "starting Max Hearts");
		helper.assertTrue(server.globalAttachments().hasAttached(MaxHeartsAttachment.TYPE), "starting value is stored");
		reset(server, 20, 20);
		helper.succeed();
	}

	@GameTest
	public void getShowsValueAndCapInHearts(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		reset(server, 20, 20);
		helper.assertValueEqual(runGet(server), "Max Hearts: 10 / 10", "/maxhearts get at the start");

		reset(server, 20, 15);
		helper.assertValueEqual(runGet(server), "Max Hearts: 7.5 / 10", "/maxhearts get at 7.5");

		TeamMaxHearts.set(server, new MaxHearts(0, true));
		helper.assertValueEqual(runGet(server), "Max Hearts: 0 / 10 (Game Over)", "/maxhearts get in Game Over");
		reset(server, 20, 20);
		helper.succeed();
	}

	@GameTest
	public void aJoiningPlayerGetsTheValueAsBaseMaxHealth(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		reset(server, 20, 14);

		ServerPlayer player = helper.makeMockServerPlayerInLevel();

		helper.assertValueEqual(player.getAttribute(Attributes.MAX_HEALTH).getBaseValue(), 14.0, "base max health on join");
		helper.assertValueEqual(player.getMaxHealth(), 14.0f, "max health on join");
		reset(server, 20, 20);
		helper.succeed();
	}

	@GameTest
	public void aChangeIsAppliedToConnectedPlayersWithoutDamage(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		reset(server, 20, 20);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setHealth(20.0f);

		TeamMaxHearts.set(server, new MaxHearts(16, false));

		helper.assertValueEqual(player.getMaxHealth(), 16.0f, "max health after the change");
		helper.assertValueEqual(player.getHealth(), 16.0f, "current health brought down to the new cap");
		helper.assertTrue(player.hurtTime == 0, "no hurt animation");

		TeamMaxHearts.set(server, new MaxHearts(18, false));
		helper.assertValueEqual(player.getHealth(), 16.0f, "no healing when the cap rises");
		reset(server, 20, 20);
		helper.succeed();
	}

	@GameTest
	public void healthBoostAndItemBonusesStackOnTop(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		reset(server, 20, 10);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.addEffect(new MobEffectInstance(MobEffects.HEALTH_BOOST, 1200, 0)); // +4
		player.getAttribute(Attributes.MAX_HEALTH).addTransientModifier(new AttributeModifier(
				Identifier.fromNamespaceAndPath("shared_max_hearts_gametest", "item_bonus"), 2.0, AttributeModifier.Operation.ADD_VALUE));
		player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 1200, 0)); // 4 absorption points
		helper.assertValueEqual(player.getAbsorptionAmount(), 4.0f, "absorption before the change");

		TeamMaxHearts.set(server, new MaxHearts(12, false));

		helper.assertValueEqual(player.getAttribute(Attributes.MAX_HEALTH).getBaseValue(), 12.0, "base max health");
		helper.assertValueEqual(player.getMaxHealth(), 18.0f, "base + health boost + item bonus");
		helper.assertValueEqual(player.getAbsorptionAmount(), 4.0f, "absorption untouched");
		reset(server, 20, 20);
		helper.succeed();
	}

	@GameTest
	public void aRespawnedPlayerGetsTheCurrentValue(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		reset(server, 20, 12);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(20.0); // drifted, e.g. edited by another mod

		ServerPlayer respawned = server.getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);

		helper.assertValueEqual(respawned.getAttribute(Attributes.MAX_HEALTH).getBaseValue(), 12.0, "base max health after respawn");
		reset(server, 20, 20);
		helper.succeed();
	}

	@GameTest
	public void anOutOfBoundsCapIsBroughtToTheNearestBound(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		server.getGameRules().set(ModGameRules.MAX_HEARTS, 99, server);
		helper.assertValueEqual(TeamMaxHearts.cap(server), 40, "cap above 40");
		server.getGameRules().set(ModGameRules.MAX_HEARTS, 0, server);
		helper.assertValueEqual(TeamMaxHearts.cap(server), 1, "cap below 1");
		helper.assertValueEqual(ModGameRules.MAX_HEARTS.valueCodec().parse(JsonOps.INSTANCE, new JsonPrimitive(99)).getOrThrow(),
				40, "out-of-bounds saved value");
		reset(server, 20, 20);
		helper.succeed();
	}

	@GameTest
	public void theValueIsSavedWithTheWorldAndSyncedToClients(GameTestHelper helper) {
		helper.assertTrue(MaxHeartsAttachment.TYPE.isPersistent(), "persistent");
		helper.assertTrue(MaxHeartsAttachment.TYPE.isSynced(), "synced");
		MaxHearts value = new MaxHearts(7, true);
		var encoded = MaxHeartsAttachment.CODEC.encodeStart(JsonOps.INSTANCE, value).getOrThrow();
		helper.assertValueEqual(MaxHeartsAttachment.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow(), value, "codec round trip");
		helper.succeed();
	}

	private static String runGet(MinecraftServer server) {
		List<Component> out = new ArrayList<>();
		CommandSource capture = new CommandSource() {
			@Override public void sendSystemMessage(Component message) { out.add(message); }
			@Override public boolean acceptsSuccess() { return true; }
			@Override public boolean acceptsFailure() { return true; }
			@Override public boolean shouldInformAdmins() { return false; }
		};
		server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSource(capture), "maxhearts get");
		return out.isEmpty() ? "<no output>" : out.getFirst().getString();
	}
}
