package io.github.frequin.sharedmaxhearts;

import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;

/**
 * A player joins or respawns: they get the Team's Max Hearts, then become a spectator if the
 * game has ended. One handler per event, so the order does not depend on registration order.
 */
final class PlayerArrival {

	private PlayerArrival() {
	}

	static void register() {
		ServerPlayerEvents.JOIN.register(player -> {
			TeamMaxHearts.applyTo(player);
			GameOver.onJoin(player);
		});
		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
			TeamMaxHearts.applyTo(newPlayer);
			GameOver.onRespawn(newPlayer);
		});
	}
}
