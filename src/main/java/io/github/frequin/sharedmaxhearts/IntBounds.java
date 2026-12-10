package io.github.frequin.sharedmaxhearts;

/** The bounds of an integer gamerule. An out-of-bounds value is brought back to the nearest bound. */
public record IntBounds(int min, int max) {

	public int clamp(int value) {
		return Math.clamp(value, min, max);
	}
}
