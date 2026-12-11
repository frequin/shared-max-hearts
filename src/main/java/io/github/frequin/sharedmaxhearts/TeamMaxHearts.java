package io.github.frequin.sharedmaxhearts;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Server-side entry point to the Team's Max Hearts: read the world value and the cap, change the
 * value, and keep every player's base max health in line with it.
 *
 * <p>Every change goes through {@link #set}, which stores the value (saved and synced) and
 * reapplies it to all connected players. Players also get it on join and on respawn
 * ({@link PlayerArrival}). Lowering the cap below the value brings the value down to it; raising
 * the cap changes nothing.
 */
public final class TeamMaxHearts {

	private TeamMaxHearts() {
	}

	static void register() {
		ServerLifecycleEvents.SERVER_STARTED.register(TeamMaxHearts::get); // a new world stores its starting value
		GameRuleEvents.changeCallback(ModGameRules.MAX_HEARTS).register((newCap, server) ->
				lowerToCap(server, ModGameRules.clamp(ModGameRules.MAX_HEARTS, newCap)));
	}

	/**
	 * Brings the value down to the cap if it is above, as an ordinary lowering (no death message,
	 * no Game Over since the cap is at least 1). A value at or under the cap is kept.
	 */
	static void lowerToCap(MinecraftServer server, int cap) {
		MaxHearts current = get(server);
		MaxHearts capped = current.cappedAt(cap);
		if (!capped.equals(current)) {
			set(server, capped);
		}
	}

	/** The cap ({@code max_hearts} gamerule), brought back to its bounds. */
	public static int cap(MinecraftServer server) {
		return ModGameRules.getClamped(server, ModGameRules.MAX_HEARTS);
	}

	/** The world value. A world that has none yet starts at the cap, and stores it. */
	public static MaxHearts get(MinecraftServer server) {
		MaxHearts current = server.globalAttachments().getAttached(MaxHeartsAttachment.TYPE);
		if (current == null) {
			current = MaxHearts.startingAt(cap(server));
			server.globalAttachments().setAttached(MaxHeartsAttachment.TYPE, current);
		}
		return current;
	}

	/** Stores a new world value and applies it to every connected player. */
	public static void set(MinecraftServer server, MaxHearts value) {
		server.globalAttachments().setAttached(MaxHeartsAttachment.TYPE, value);
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			applyTo(player, value);
		}
	}

	/** Applies the current world value to a player who joins or respawns. */
	static void applyTo(ServerPlayer player) {
		applyTo(player, get(player.level().getServer()));
	}

	/**
	 * Sets the player's base max health to the value; effects and item bonuses stay on top.
	 * Current health is brought down at once (no damage); it is never raised. In hardcore the mod is
	 * inactive: the base stays vanilla.
	 */
	static void applyTo(ServerPlayer player, MaxHearts value) {
		AttributeInstance maxHealth = player.getAttribute(Attributes.MAX_HEALTH);
		if (maxHealth == null) {
			return;
		}
		if (Hardcore.isOn(player.level().getServer())) {
			maxHealth.setBaseValue(maxHealth.getAttribute().value().getDefaultValue());
			return;
		}
		// The attribute cannot go below 1; at 0 the world is in Game Over and players are spectators.
		maxHealth.setBaseValue(Math.max(1, value.halfHearts()));
		if (player.getHealth() > player.getMaxHealth()) {
			player.setHealth(player.getMaxHealth());
		}
	}
}
