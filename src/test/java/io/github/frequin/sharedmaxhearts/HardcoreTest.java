package io.github.frequin.sharedmaxhearts;

import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class HardcoreTest {

	@Test
	void cannotBeForcedOutsideTheGametestEnvironment() {
		assertThrows(IllegalStateException.class, () -> Hardcore.forceForTests(true));
	}
}
