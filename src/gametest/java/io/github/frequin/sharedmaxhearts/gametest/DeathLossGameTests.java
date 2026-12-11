package io.github.frequin.sharedmaxhearts.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.mojang.authlib.GameProfile;

import io.netty.channel.embedded.EmbeddedChannel;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.gamerules.GameRules;

import io.github.frequin.sharedmaxhearts.MaxHearts;
import io.github.frequin.sharedmaxhearts.ModGameRules;
import io.github.frequin.sharedmaxhearts.TeamMaxHearts;

/**
 * Every effective death costs the whole Team Max Hearts, by difficulty.
 *
 * <p>Difficulty, gamerules and the world value are server-wide and the tests of a batch start in
 * the same tick, so each test sets the state it needs, asserts synchronously and restores it.
 */
public class DeathLossGameTests {

	private static void reset(MinecraftServer server, int value) {
		server.setDifficulty(Difficulty.NORMAL, true);
		server.getGameRules().set(ModGameRules.MAX_HEARTS, 20, server);
		server.getGameRules().set(ModGameRules.DEATH_LOSS_NORMAL, 2, server);
		server.getGameRules().set(GameRules.KEEP_INVENTORY, false, server);
		TeamMaxHearts.set(server, new MaxHearts(value, false));
	}

	private static MaxHearts afterADeathIn(GameTestHelper helper, Difficulty difficulty, int start) {
		MinecraftServer server = helper.getLevel().getServer();
		reset(server, start);
		server.setDifficulty(difficulty, true);
		RecordingPlayer.join(helper, "Alex").kill(helper.getLevel());
		MaxHearts after = TeamMaxHearts.get(server);
		reset(server, 20);
		return after;
	}

	@GameTest
	public void theLossDependsOnTheDifficulty(GameTestHelper helper) {
		helper.assertValueEqual(afterADeathIn(helper, Difficulty.EASY, 18), new MaxHearts(17, false), "easy: 9 → 8.5");
		helper.assertValueEqual(afterADeathIn(helper, Difficulty.PEACEFUL, 18), new MaxHearts(17, false), "peaceful: 9 → 8.5");
		helper.assertValueEqual(afterADeathIn(helper, Difficulty.HARD, 20), new MaxHearts(16, false), "hard: 10 → 8");
		helper.succeed();
	}

	@GameTest
	public void aTotemThatSavesThePlayerAvoidsTheLoss(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		reset(server, 20);
		RecordingPlayer alex = RecordingPlayer.join(helper, "Alex");
		alex.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));

		alex.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 1000.0f);

		helper.assertTrue(alex.getMainHandItem().isEmpty(), "the totem was used");
		helper.assertTrue(alex.isAlive(), "the totem saved the player");
		helper.assertValueEqual(TeamMaxHearts.get(server), new MaxHearts(20, false), "Max Hearts after a totem save");
		reset(server, 20);
		helper.succeed();
	}

	@GameTest
	public void keepInventoryDoesNotPreventTheLoss(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		reset(server, 20);
		server.getGameRules().set(GameRules.KEEP_INVENTORY, true, server);

		RecordingPlayer.join(helper, "Alex").kill(helper.getLevel());

		helper.assertValueEqual(TeamMaxHearts.get(server), new MaxHearts(18, false), "Max Hearts after a death with keepInventory");
		reset(server, 20);
		helper.succeed();
	}

	@GameTest
	public void anotherPlayerIsBroughtDownToTheNewCapWithoutDamage(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		reset(server, 20);
		RecordingPlayer alex = RecordingPlayer.join(helper, "Alex");
		RecordingPlayer bob = RecordingPlayer.join(helper, "Bob");
		bob.setHealth(20.0f);

		alex.kill(helper.getLevel());

		helper.assertValueEqual(bob.getMaxHealth(), 18.0f, "Bob's max health");
		helper.assertValueEqual(bob.getHealth(), 18.0f, "Bob's health");
		helper.assertTrue(bob.hurtTime == 0, "Bob was not hurt");
		reset(server, 20);
		helper.succeed();
	}

	@GameTest
	public void aPlayerOfflineDuringTwoDeathsJoinsWithTheLoweredCap(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		reset(server, 20);
		RecordingPlayer.join(helper, "Alex").kill(helper.getLevel());
		RecordingPlayer.join(helper, "Bob").kill(helper.getLevel());

		RecordingPlayer latecomer = RecordingPlayer.join(helper, "Latecomer");

		helper.assertValueEqual(latecomer.getMaxHealth(), 16.0f, "max health of a player joining after two deaths");
		reset(server, 20);
		helper.succeed();
	}

	@GameTest
	public void aDeathWithoutLossChangesNothingAndSaysNothing(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		reset(server, 20);
		server.getGameRules().set(ModGameRules.DEATH_LOSS_NORMAL, 0, server);
		RecordingPlayer alex = RecordingPlayer.join(helper, "Alex");
		RecordingPlayer witness = RecordingPlayer.join(helper, "Witness");

		alex.kill(helper.getLevel());

		helper.assertValueEqual(TeamMaxHearts.get(server), new MaxHearts(20, false), "Max Hearts after a death without loss");
		helper.assertTrue(witness.chat().stream().noneMatch(line -> line.contains("Max Hearts")), "no Max Hearts message: " + witness.chat());
		reset(server, 20);
		helper.succeed();
	}

	@GameTest
	public void aDeathInNormalCostsOneHeartForEveryone(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		reset(server, 20);
		RecordingPlayer alex = RecordingPlayer.join(helper, "Alex");
		RecordingPlayer witness = RecordingPlayer.join(helper, "Witness");

		alex.kill(helper.getLevel());

		helper.assertValueEqual(TeamMaxHearts.get(server), new MaxHearts(18, false), "Max Hearts after a death in normal");
		String expected = "Alex died: Max Hearts 10 → 9";
		helper.assertTrue(alex.chat().contains(expected), "the dead player's chat: " + alex.chat());
		helper.assertTrue(witness.chat().contains(expected), "another player's chat: " + witness.chat());

		ServerPlayer respawned = server.getPlayerList().respawn(alex, false, Entity.RemovalReason.KILLED);
		helper.assertValueEqual(respawned.getMaxHealth(), 18.0f, "max health after respawn");
		helper.assertValueEqual(respawned.getHealth(), 18.0f, "respawned at full health");
		reset(server, 20);
		helper.succeed();
	}

	/** A mock player (as {@link GameTestHelper#makeMockServerPlayerInLevel}) that records the chat it receives. */
	static final class RecordingPlayer extends ServerPlayer {

		private final List<Component> chat = new ArrayList<>();

		private RecordingPlayer(ServerLevel level, CommonListenerCookie cookie) {
			super(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
		}

		static RecordingPlayer join(GameTestHelper helper, String name) {
			ServerLevel level = helper.getLevel();
			CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), name), false);
			RecordingPlayer player = new RecordingPlayer(level, cookie);
			net.minecraft.network.Connection connection = new net.minecraft.network.Connection(PacketFlow.SERVERBOUND);
			new EmbeddedChannel(connection);
			level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
			player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket()); // else the player cannot be hurt
			player.setGameMode(GameType.SURVIVAL);
			return player;
		}

		@Override
		public void sendSystemMessage(Component message, boolean overlay) {
			if (!overlay) {
				chat.add(message);
			}
			super.sendSystemMessage(message, overlay);
		}

		List<String> chat() {
			return chat.stream().map(Component::getString).toList();
		}
	}
}
