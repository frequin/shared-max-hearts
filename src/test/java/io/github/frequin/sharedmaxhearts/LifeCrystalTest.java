package io.github.frequin.sharedmaxhearts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.junit.jupiter.api.Test;

/** Using a Life Crystal: +1 heart for the Team, capped, refused at the cap. */
class LifeCrystalTest {

	@Test
	void belowTheCapTheTeamGainsOneHeart() {
		assertEquals(Optional.of(new MaxHearts(18, false)), LifeCrystal.use(new MaxHearts(16, false), 20));
	}

	@Test
	void halfAHeartBelowTheCapReachesTheCapAndTheExcessIsLost() {
		assertEquals(Optional.of(new MaxHearts(20, false)), LifeCrystal.use(new MaxHearts(19, false), 20));
	}

	@Test
	void atTheCapItIsRefused() {
		assertTrue(LifeCrystal.use(new MaxHearts(20, false), 20).isEmpty());
	}

	@Test
	void aboveTheCapItIsRefused() {
		assertTrue(LifeCrystal.use(new MaxHearts(22, false), 20).isEmpty());
	}

	@Test
	void inGameOverItIsRefused() {
		assertTrue(LifeCrystal.use(new MaxHearts(0, true), 20).isEmpty());
	}
}
