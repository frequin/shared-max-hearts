package io.github.frequin.sharedmaxhearts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

class MaxHeartsTest {

	@Test
	void aNewWorldStartsAtTheCapAndNotOver() {
		MaxHearts start = MaxHearts.startingAt(20);
		assertEquals(20, start.halfHearts());
		assertFalse(start.gameOver());
	}

	@Test
	void theCapIsClampedToItsBounds() {
		assertEquals(1, MaxHearts.CAP_BOUNDS.clamp(0));
		assertEquals(1, MaxHearts.CAP_BOUNDS.clamp(-5));
		assertEquals(40, MaxHearts.CAP_BOUNDS.clamp(41));
		assertEquals(12, MaxHearts.CAP_BOUNDS.clamp(12));
	}
}
