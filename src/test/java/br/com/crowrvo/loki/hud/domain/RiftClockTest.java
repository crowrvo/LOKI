package br.com.crowrvo.loki.hud.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RiftClockTest {
	@Test
	void readsTimeLeftAndPause() {
		RiftClock clock = new RiftClock();
		clock.read("§759m00s Left     §7 §dWizard Tower     §b173/173 Mana     ", 0);
		assertEquals(3540, clock.left());
		assertTrue(clock.paused());
		assertEquals("59:00", clock.text());
		clock.read("§a29m30s Left     §b100/100 Mana", 1000);
		assertFalse(clock.paused());
		assertEquals(0.5f, clock.fraction(), 0.01f);
		assertTrue(clock.active(2000));
		assertFalse(clock.active(6000));
	}

	@Test
	void secondsOnly() {
		assertEquals(42, RiftClock.seconds("§a42s Left"));
		assertEquals(-1, RiftClock.seconds("§b100/100 Mana"));
	}

	@Test
	void hourglassGlyphBeforeLeft() {
		assertEquals(3534, RiftClock.seconds("§a58m54s\uE020 Left     §b173/173\uE003 Mana     "));
	}
}
