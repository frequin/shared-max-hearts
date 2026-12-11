package io.github.frequin.sharedmaxhearts;

import java.util.Optional;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.gamerules.GameRule;

/**
 * Perte par mort: every effective death of a player costs the whole Team Max Hearts, by the
 * difficulty at the moment of death ({@code death_loss_*} gamerules), floored at 0.
 *
 * <p>Hooked on {@code AFTER_DEATH}, which does not fire when a totem saves the player, and fires
 * whatever {@code keepInventory} says. The lowered value goes through {@link TeamMaxHearts#set},
 * which brings every connected player's health down to it.
 */
public final class DeathLoss {

	public static final String CHAT_KEY = SharedMaxHearts.MOD_ID + ".death.chat";

	private DeathLoss() {
	}

	static void register() {
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof ServerPlayer player) {
				onDeath(player).ifPresent(change -> DeathScreenLine.send(player, change));
			}
		});
	}

	/**
	 * Applies the loss for this death and tells the Team. Returns the before/after values
	 * (e.g. for the death screen line), or empty when the death cost nothing (always in hardcore).
	 */
	public static Optional<Change> onDeath(ServerPlayer player) {
		MinecraftServer server = player.level().getServer();
		if (Hardcore.isOn(server)) {
			return Optional.empty();
		}
		int loss = lossFor(server, player.level().getDifficulty());
		MaxHearts before = TeamMaxHearts.get(server);
		MaxHearts after = before.minus(loss);
		if (after.halfHearts() == before.halfHearts()) {
			return Optional.empty();
		}
		TeamMaxHearts.set(server, after);
		Change change = new Change(before.halfHearts(), after.halfHearts());
		HeartsText.broadcastChange(player, CHAT_KEY, change.before(), change.after());
		if (after.halfHearts() == 0) {
			GameOver.begin(server);
		}
		return Optional.of(change);
	}

	/** Half-hearts lost by a death in this difficulty. */
	public static int lossFor(MinecraftServer server, Difficulty difficulty) {
		GameRule<Integer> rule = switch (difficulty) {
			case PEACEFUL -> ModGameRules.DEATH_LOSS_PEACEFUL;
			case EASY -> ModGameRules.DEATH_LOSS_EASY;
			case NORMAL -> ModGameRules.DEATH_LOSS_NORMAL;
			case HARD -> ModGameRules.DEATH_LOSS_HARD;
		};
		return ModGameRules.getClamped(server, rule);
	}

	/** The Max Hearts before and after a death, in half-hearts. */
	public record Change(int before, int after) {

		public int lost() {
			return before - after;
		}
	}
}
