package io.github.frequin.sharedmaxhearts;

/**
 * A quantity of half-hearts as shown to players: whole hearts plus at most one ".5".
 * The decimal separator is left to the translation ({@code shared_max_hearts.hearts.half}).
 */
public record HeartCount(int wholeHearts, boolean hasHalf) {

	public static HeartCount ofHalfHearts(int halfHearts) {
		return new HeartCount(halfHearts / 2, halfHearts % 2 != 0);
	}
}
