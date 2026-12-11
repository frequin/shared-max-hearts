package io.github.frequin.sharedmaxhearts;

import java.util.Optional;

/**
 * The rule of the Life Crystal, free of Minecraft classes: +1 heart for the whole Team,
 * capped (the excess is lost), refused at the cap. The item is {@link LifeCrystalItem}.
 */
public final class LifeCrystal {

	/** What one Life Crystal gives, in half-hearts. */
	public static final int GAIN = 2;

	private LifeCrystal() {
	}

	/** The Max Hearts after using a Life Crystal, or empty when the use is refused (at or above the cap, or in Game Over). */
	public static Optional<MaxHearts> use(MaxHearts current, int cap) {
		if (current.gameOver() || current.halfHearts() >= cap) {
			return Optional.empty();
		}
		return Optional.of(new MaxHearts(Math.min(cap, current.halfHearts() + GAIN), false));
	}
}
