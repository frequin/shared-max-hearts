package io.github.frequin.sharedmaxhearts;

import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

/**
 * Game Over: when the Max Hearts reach 0, every player becomes a spectator and the world is
 * kept. Living players switch at once, the dead one at respawn, latecomers at join (with the end
 * title again). A player an op put back in survival switches again at the next join or respawn; no
 * continuous watch.
 *
 * <p>Only {@code /maxhearts set n>0} lifts it, and lifting changes no game mode.
 */
public final class GameOver {

	public static final String TITLE_KEY = SharedMaxHearts.MOD_ID + ".game_over.title";
	public static final String SUBTITLE_KEY = SharedMaxHearts.MOD_ID + ".game_over.subtitle";
	public static final String CHAT_KEY = SharedMaxHearts.MOD_ID + ".game_over.chat";

	private GameOver() {
	}

	/** A latecomer during Game Over becomes a spectator and sees the end title. */
	static void onJoin(ServerPlayer player) {
		if (isOver(player.level().getServer())) {
			toSpectator(player);
			showTitle(player);
		}
	}

	/** A player respawning during Game Over becomes a spectator. */
	static void onRespawn(ServerPlayer player) {
		if (isOver(player.level().getServer())) {
			toSpectator(player);
		}
	}

	/** Whether the mod enforces Game Over now. Never in hardcore, where vanilla death rules apply. */
	public static boolean isOver(MinecraftServer server) {
		return !Hardcore.isOn(server) && TeamMaxHearts.get(server).gameOver();
	}

	/**
	 * Ends the game: the value is 0 and flagged over, every player is told (title and chat) and
	 * every living player becomes a spectator. Dead players switch at respawn.
	 */
	public static void begin(MinecraftServer server) {
		TeamMaxHearts.set(server, new MaxHearts(0, true));
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			showTitle(player);
			if (!player.isDeadOrDying()) {
				toSpectator(player);
			}
		}
		server.getPlayerList().broadcastSystemMessage(Component.translatable(CHAT_KEY), false);
	}

	private static void toSpectator(ServerPlayer player) {
		player.setGameMode(GameType.SPECTATOR);
	}

	private static void showTitle(ServerPlayer player) {
		player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable(SUBTITLE_KEY)));
		player.connection.send(new ClientboundSetTitleTextPacket(Component.translatable(TITLE_KEY)));
	}
}
