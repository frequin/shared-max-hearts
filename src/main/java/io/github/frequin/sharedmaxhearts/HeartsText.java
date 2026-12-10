package io.github.frequin.sharedmaxhearts;

import net.minecraft.network.chat.Component;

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
}
