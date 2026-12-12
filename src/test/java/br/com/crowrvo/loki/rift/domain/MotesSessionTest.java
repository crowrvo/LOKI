package br.com.crowrvo.loki.rift.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MotesSessionTest {
	private static final long MIN = 60_000;

	@Test
	void ratePerHourAndRestartOnSpend() {
		MotesSession m = new MotesSession();
		m.update(1000, 0);
		assertEquals(0, m.perHour(30_000));
		for (int i = 1; i <= 15; i++) m.update(1000 + 100L * i, 2 * MIN * i);
		assertEquals(3000, m.perHour(30 * MIN), 0.1);
		assertEquals(1500, m.gained());
		m.update(500, 31 * MIN);
		assertEquals(0, m.gained());
		assertEquals(500, m.current());
	}

	@Test
	void idleFreezesThenRestarts() {
		MotesSession m = new MotesSession();
		m.update(0, 0);
		m.update(600, 4 * MIN);
		m.update(600, 30 * MIN);
		assertEquals(9000, m.perHour(30 * MIN), 0.1);
		m.update(700, 31 * MIN);
		assertEquals(0, m.gained());
	}
}
