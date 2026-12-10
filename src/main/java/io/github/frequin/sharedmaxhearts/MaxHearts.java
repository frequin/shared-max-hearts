package io.github.frequin.sharedmaxhearts;

/**
 * The world's Max Hearts: one value shared by the whole Team, in half-hearts, plus the
 * Game Over flag (kept apart because vanilla max health cannot be 0).
 *
 * <p>Pure value object, free of Minecraft classes so it can be unit-tested. Codecs live in
 * {@link MaxHeartsAttachment}.
 */
public record MaxHearts(int halfHearts, boolean gameOver) {

	/** Bounds of the {@code max_hearts} gamerule (the cap), in half-hearts. */
	public static final IntBounds CAP_BOUNDS = new IntBounds(1, 40);
	public static final int DEFAULT_CAP = 20;

	public MaxHearts {
		if (halfHearts < 0) {
			throw new IllegalArgumentException("halfHearts < 0: " + halfHearts);
		}
	}

	/** A new world starts at the cap, not over. */
	public static MaxHearts startingAt(int cap) {
		return new MaxHearts(CAP_BOUNDS.clamp(cap), false);
	}

	/** The value after losing {@code loss} half-hearts, floored at 0. Game Over is not decided here. */
	public MaxHearts minus(int loss) {
		return new MaxHearts(Math.max(0, halfHearts - loss), gameOver);
	}

	/** This value brought down to the cap if above it; a value at or under the cap is kept. */
	public MaxHearts cappedAt(int cap) {
		return halfHearts > cap ? new MaxHearts(cap, gameOver) : this;
	}
}
