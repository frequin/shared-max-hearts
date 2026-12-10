package io.github.frequin.sharedmaxhearts;

import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;

/**
 * A player joins or respawns: they get the Team's Max Hearts.
 */
final class PlayerArrival {

	private PlayerArrival() {
	}

	static void register() {
		ServerPlayerEvents.JOIN.register(player -> {
			TeamMaxHearts.applyTo(player);
		});
		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
			TeamMaxHearts.applyTo(newPlayer);
		});
	}
}
