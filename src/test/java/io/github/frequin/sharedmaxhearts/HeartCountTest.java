package io.github.frequin.sharedmaxhearts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class HeartCountTest {

	@Test
	void anEvenNumberOfHalfHeartsShowsWholeHearts() {
		HeartCount ten = HeartCount.ofHalfHearts(20);
		assertEquals(10, ten.wholeHearts());
		assertFalse(ten.hasHalf());
	}

	@Test
	void anOddNumberOfHalfHeartsShowsOneDecimal() {
		HeartCount sevenAndAHalf = HeartCount.ofHalfHearts(15);
		assertEquals(7, sevenAndAHalf.wholeHearts());
		assertTrue(sevenAndAHalf.hasHalf());
	}

	@Test
	void zeroIsZeroHearts() {
		HeartCount zero = HeartCount.ofHalfHearts(0);
		assertEquals(0, zero.wholeHearts());
		assertFalse(zero.hasHalf());
	}
}
