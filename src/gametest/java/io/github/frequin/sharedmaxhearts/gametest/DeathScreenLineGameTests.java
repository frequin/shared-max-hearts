package io.github.frequin.sharedmaxhearts.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.mojang.authlib.GameProfile;

import io.netty.channel.embedded.EmbeddedChannel;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.gamerules.GameRules;

import io.github.frequin.sharedmaxhearts.DeathLoss;
import io.github.frequin.sharedmaxhearts.DeathScreenLine;
import io.github.frequin.sharedmaxhearts.MaxHearts;
import io.github.frequin.sharedmaxhearts.ModGameRules;
import io.github.frequin.sharedmaxhearts.TeamMaxHearts;

/**
 * The death screen line "Max Hearts: 9 (−1)": the server tells the
 * dead player, and only them, what their death cost.
 *
 * <p>Deaths change the server-wide value, so these tests run in their own environment (own batch),
 * assert synchronously and restore the state when done.
 */
public class DeathScreenLineGameTests {

	private static final String ENVIRONMENT = "shared_max_hearts_gametest:death_screen_line";

	private static void reset(MinecraftServer server, int value, int normalLoss) {
		server.setDifficulty(Difficulty.NORMAL, true);
		server.getGameRules().set(ModGameRules.MAX_HEARTS, 20, server);
		server.getGameRules().set(ModGameRules.DEATH_LOSS_NORMAL, normalLoss, server);
		server.getGameRules().set(GameRules.KEEP_INVENTORY, false, server);
		TeamMaxHearts.set(server, new MaxHearts(value, false));
	}

	@GameTest(environment = ENVIRONMENT)
	public void theDeadPlayerAloneIsToldWhatTheirDeathCost(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		reset(server, 20, 2);
		ListeningPlayer alex = ListeningPlayer.join(helper, "Alex");
		ListeningPlayer witness = ListeningPlayer.join(helper, "Witness");

		alex.kill(helper.getLevel());

		helper.assertValueEqual(alex.deathScreenLosses(), List.of(new DeathScreenLine.LossPayload(new DeathLoss.Change(20, 18))), "payloads to the dead player");
		helper.assertValueEqual(witness.deathScreenLosses(), List.of(), "payloads to another player");
		reset(server, 20, 2);
		helper.succeed();
	}

	@GameTest(environment = ENVIRONMENT)
	public void aHalfHeartLossIsSentAsIs(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		reset(server, 18, 1);
		ListeningPlayer alex = ListeningPlayer.join(helper, "Alex");

		alex.kill(helper.getLevel());

		helper.assertValueEqual(alex.deathScreenLosses(), List.of(new DeathScreenLine.LossPayload(new DeathLoss.Change(18, 17))), "payloads to the dead player");
		reset(server, 20, 2);
		helper.succeed();
	}

	@GameTest(environment = ENVIRONMENT)
	public void aDeathWithoutLossSendsNothing(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		reset(server, 20, 0);
		ListeningPlayer alex = ListeningPlayer.join(helper, "Alex");

		alex.kill(helper.getLevel());

		helper.assertValueEqual(alex.deathScreenLosses(), List.of(), "payloads to the dead player");
		reset(server, 20, 2);
		helper.succeed();
	}

	/** A survival mock player whose connection keeps the packets the server sends it. */
	static final class ListeningPlayer extends ServerPlayer {

		private EmbeddedChannel channel;

		private ListeningPlayer(ServerLevel level, CommonListenerCookie cookie) {
			super(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
		}

		static ListeningPlayer join(GameTestHelper helper, String name) {
			ServerLevel level = helper.getLevel();
			CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), name), false);
			ListeningPlayer player = new ListeningPlayer(level, cookie);
			net.minecraft.network.Connection connection = new net.minecraft.network.Connection(PacketFlow.SERVERBOUND);
			player.channel = new EmbeddedChannel(connection);
			level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
			player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket()); // else the player cannot be hurt
			player.setGameMode(GameType.SURVIVAL);
			return player;
		}

		/** Death screen payloads sent to this player so far. */
		List<DeathScreenLine.LossPayload> deathScreenLosses() {
			List<DeathScreenLine.LossPayload> losses = new ArrayList<>();
			for (Object sent : channel.outboundMessages()) {
				if (sent instanceof ClientboundCustomPayloadPacket packet && packet.payload() instanceof DeathScreenLine.LossPayload loss) {
					losses.add(loss);
				}
			}
			return losses;
		}
	}
}
