package io.github.frequin.sharedmaxhearts;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Player-facing texts shared by several features. All go through {@code shared_max_hearts.} keys. */
public final class HeartsText {

	public static final String WHOLE_KEY = SharedMaxHearts.MOD_ID + ".hearts.whole";
	public static final String HALF_KEY = SharedMaxHearts.MOD_ID + ".hearts.half";

	private HeartsText() {
	}

	/** A quantity of half-hearts shown in hearts, at most one decimal ("7.5" / "7,5"). */
	public static Component hearts(int halfHearts) {
		HeartCount count = HeartCount.ofHalfHearts(halfHearts);
		return Component.translatable(count.hasHalf() ? HALF_KEY : WHOLE_KEY, count.wholeHearts());
	}

	/**
	 * Tells every player that what this player did changed the Max Hearts, in the chat:
	 * "Alex …: Max Hearts 8 → 9". The key takes the player, then the values before and after.
	 */
	static void broadcastChange(ServerPlayer player, String key, int beforeHalfHearts, int afterHalfHearts) {
		player.level().getServer().getPlayerList().broadcastSystemMessage(Component.translatable(key,
				player.getDisplayName(), hearts(beforeHalfHearts), hearts(afterHalfHearts)), false);
	}
}
