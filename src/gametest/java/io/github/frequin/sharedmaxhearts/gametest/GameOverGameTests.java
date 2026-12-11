package io.github.frequin.sharedmaxhearts.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.mojang.authlib.GameProfile;
import com.mojang.logging.LogUtils;

import io.netty.channel.embedded.EmbeddedChannel;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.CommandSource;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.TagValueInput;

import io.github.frequin.sharedmaxhearts.MaxHearts;
import io.github.frequin.sharedmaxhearts.ModGameRules;
import io.github.frequin.sharedmaxhearts.TeamMaxHearts;

/**
 * Game Over: reaching 0 turns every player into a spectator, and only {@code /maxhearts set n>0}
 * lifts it (see docs/adr/0001-game-over-stored-with-the-value.md).
 *
 * <p>Game Over is server-wide: it changes the game mode of every connected player. These
 * tests run in their own environment (own batch), assert synchronously, then lift the state and
 * disconnect their players.
 */
public class GameOverGameTests {

	private static final String ENVIRONMENT = "shared_max_hearts_gametest:game_over";
	private static final String TITLE = "Game Over";
	private static final String SUBTITLE = "Max Hearts fell to 0";
	private static final String CHAT = "Game Over: Max Hearts fell to 0";

	private static void reset(MinecraftServer server, int value) {
		server.setDifficulty(Difficulty.NORMAL, true);
		server.getGameRules().set(ModGameRules.MAX_HEARTS, MaxHearts.DEFAULT_CAP, server);
		server.getGameRules().set(ModGameRules.DEATH_LOSS_NORMAL, 2, server);
		TeamMaxHearts.set(server, new MaxHearts(value, false));
	}

	private static void restore(MinecraftServer server, ServerPlayer... players) {
		reset(server, MaxHearts.DEFAULT_CAP);
		for (ServerPlayer player : players) {
			server.getPlayerList().remove(player);
		}
	}

	private static GameType modeOf(ServerPlayer player) {
		return player.gameMode.getGameModeForPlayer();
	}

	@GameTest(environment = ENVIRONMENT)
	public void aDeathThatBringsTheValueToZeroEndsTheGameForEveryone(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		reset(server, 1);
		Watcher alex = Watcher.join(helper, "Alex", GameType.SURVIVAL);
		Watcher bob = Watcher.join(helper, "Bob", GameType.SURVIVAL);

		alex.kill(helper.getLevel());

		helper.assertValueEqual(TeamMaxHearts.get(server), new MaxHearts(0, true), "value floored at 0, Game Over");
		for (Watcher player : List.of(alex, bob)) {
			helper.assertTrue(player.titles().contains(TITLE), player.getPlainTextName() + "'s titles: " + player.titles());
			helper.assertTrue(player.subtitles().contains(SUBTITLE), player.getPlainTextName() + "'s subtitles: " + player.subtitles());
			helper.assertTrue(player.chat().contains(CHAT), player.getPlainTextName() + "'s chat: " + player.chat());
		}
		helper.assertValueEqual(modeOf(bob), GameType.SPECTATOR, "a living player becomes spectator at once");
		helper.assertValueEqual(modeOf(alex), GameType.SURVIVAL, "the dead player waits for respawn");

		ServerPlayer respawned = server.getPlayerList().respawn(alex, false, Entity.RemovalReason.KILLED);
		helper.assertValueEqual(modeOf(respawned), GameType.SPECTATOR, "the dead player is spectator at respawn");

		restore(server, respawned, bob);
		helper.succeed();
	}

	@GameTest(environment = ENVIRONMENT)
	public void aPlayerJoiningAfterTheEndSeesTheTitleAndBecomesSpectator(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		reset(server, 1);
		Watcher alex = Watcher.join(helper, "Alex", GameType.SURVIVAL);
		alex.kill(helper.getLevel());

		Watcher latecomer = Watcher.join(helper, new GameProfile(UUID.randomUUID(), "Latecomer"));

		helper.assertValueEqual(modeOf(latecomer), GameType.SPECTATOR, "latecomer's game mode");
		helper.assertTrue(latecomer.titles().contains(TITLE), "latecomer's titles: " + latecomer.titles());
		helper.assertTrue(latecomer.subtitles().contains(SUBTITLE), "latecomer's subtitles: " + latecomer.subtitles());
		restore(server, alex, latecomer);
		helper.succeed();
	}

	@GameTest(environment = ENVIRONMENT)
	public void aPlayerPutBackInSurvivalIsSpectatorAgainAfterReconnectingOrRespawning(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		reset(server, 1);
		Watcher alex = Watcher.join(helper, "Alex", GameType.SURVIVAL);
		Watcher bob = Watcher.join(helper, "Bob", GameType.SURVIVAL);
		alex.kill(helper.getLevel());

		bob.setGameMode(GameType.SURVIVAL); // as an op's /gamemode survival
		helper.assertValueEqual(modeOf(bob), GameType.SURVIVAL, "no continuous watch: Bob stays in survival for now");
		server.getPlayerList().remove(bob);
		Watcher bobAgain = Watcher.join(helper, bob.getGameProfile());
		helper.assertValueEqual(modeOf(bobAgain), GameType.SPECTATOR, "Bob's game mode after reconnecting");

		bobAgain.setGameMode(GameType.SURVIVAL);
		bobAgain.kill(helper.getLevel());
		ServerPlayer respawned = server.getPlayerList().respawn(bobAgain, false, Entity.RemovalReason.KILLED);
		helper.assertValueEqual(modeOf(respawned), GameType.SPECTATOR, "Bob's game mode after respawning");

		restore(server, alex, respawned);
		helper.succeed();
	}

	@GameTest(environment = ENVIRONMENT)
	public void setZeroEndsTheGameLikeADeath(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		reset(server, 20);
		Watcher alex = Watcher.join(helper, "Alex", GameType.SURVIVAL);

		String out = runCommand(server, "maxhearts set 0");

		helper.assertValueEqual(out, "Max Hearts set to 0 (0 in half-hearts), Game Over", "feedback");
		helper.assertValueEqual(TeamMaxHearts.get(server), new MaxHearts(0, true), "value after set 0");
		helper.assertValueEqual(modeOf(alex), GameType.SPECTATOR, "Alex's game mode");
		helper.assertTrue(alex.titles().contains(TITLE), "Alex's titles: " + alex.titles());
		helper.assertTrue(alex.chat().contains(CHAT), "Alex's chat: " + alex.chat());
		helper.assertValueEqual(runCommand(server, "maxhearts get"), "Max Hearts: 0 / 10 (Game Over)", "get");
		restore(server, alex);
		helper.succeed();
	}

	@GameTest(environment = ENVIRONMENT)
	public void setAboveZeroLiftsTheEndWithoutChangingGameModes(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		reset(server, 1);
		Watcher alex = Watcher.join(helper, "Alex", GameType.SURVIVAL);
		Watcher bob = Watcher.join(helper, "Bob", GameType.SURVIVAL);
		alex.kill(helper.getLevel());
		ServerPlayer respawned = server.getPlayerList().respawn(alex, false, Entity.RemovalReason.KILLED);

		String out = runCommand(server, "maxhearts set 4");

		helper.assertValueEqual(out, "Max Hearts set to 2 (4 in half-hearts), Game Over lifted", "feedback");
		helper.assertValueEqual(TeamMaxHearts.get(server), new MaxHearts(4, false), "value after set 4");
		helper.assertValueEqual(modeOf(respawned), GameType.SPECTATOR, "Alex stays spectator");
		helper.assertValueEqual(modeOf(bob), GameType.SPECTATOR, "Bob stays spectator");

		bob.setGameMode(GameType.SURVIVAL); // the op puts Bob back in survival
		helper.assertValueEqual(bob.getMaxHealth(), 4.0f, "Bob's max health once back in survival");
		helper.assertValueEqual(runCommand(server, "maxhearts set 6"), "Max Hearts set to 3 (6 in half-hearts)", "no suffix outside Game Over");
		restore(server, respawned, bob);
		helper.succeed();
	}

	/** Runs a command as the server (op) and returns its first feedback line. */
	private static String runCommand(MinecraftServer server, String command) {
		List<Component> out = new ArrayList<>();
		CommandSource capture = new CommandSource() {
			@Override public void sendSystemMessage(Component message) { out.add(message); }
			@Override public boolean acceptsSuccess() { return true; }
			@Override public boolean acceptsFailure() { return true; }
			@Override public boolean shouldInformAdmins() { return false; }
		};
		server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSource(capture), command);
		return out.isEmpty() ? "<no output>" : out.getFirst().getString();
	}

	/**
	 * A player connected through an in-memory channel (as {@link GameTestHelper#makeMockServerPlayerInLevel},
	 * without its always-creative override) that records the chat and titles it receives.
	 */
	static final class Watcher extends ServerPlayer {

		private final List<Component> chat = new ArrayList<>();
		private EmbeddedChannel channel;

		private Watcher(ServerLevel level, CommonListenerCookie cookie) {
			super(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
		}

		/** Connects a new player and puts it in {@code mode} once joined. */
		static Watcher join(GameTestHelper helper, String name, GameType mode) {
			Watcher player = join(helper, new GameProfile(UUID.randomUUID(), name));
			player.setGameMode(mode);
			return player;
		}

		/** Connects a player as a real login does: its saved data (game mode included) is loaded first. */
		static Watcher join(GameTestHelper helper, GameProfile profile) {
			ServerLevel level = helper.getLevel();
			CommonListenerCookie cookie = CommonListenerCookie.createInitial(profile, false);
			Watcher player = new Watcher(level, cookie);
			try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(LogUtils.getLogger())) {
				level.getServer().getPlayerList().loadPlayerData(player.nameAndId())
						.map(tag -> TagValueInput.create(reporter, level.registryAccess(), tag))
						.ifPresent(player::load);
			}
			net.minecraft.network.Connection connection = new net.minecraft.network.Connection(PacketFlow.SERVERBOUND);
			player.channel = new EmbeddedChannel(connection);
			level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
			player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket()); // else the player cannot be hurt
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

		List<String> titles() {
			return sent().stream().filter(ClientboundSetTitleTextPacket.class::isInstance)
					.map(p -> ((ClientboundSetTitleTextPacket) p).text().getString()).toList();
		}

		List<String> subtitles() {
			return sent().stream().filter(ClientboundSetSubtitleTextPacket.class::isInstance)
					.map(p -> ((ClientboundSetSubtitleTextPacket) p).text().getString()).toList();
		}

		private List<Object> sent() {
			channel.flushOutbound();
			return List.copyOf(channel.outboundMessages());
		}
	}
}
