package br.com.crowrvo.loki.levelup.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SkillGainsTest {
	@Test
	void readsTheActionBarFormats() {
		SkillGains.Gain g = SkillGains.parse("98/100     +7.8 Mining (3,446/3.5k)     100/100 Mana");
		assertEquals("Mining", g.skill());
		assertEquals(7.8, g.amount(), 1e-9);
		assertEquals(3446, g.current(), 1e-9);
		assertEquals(3500, g.next(), 1e-9);
		assertEquals(3446 / 3500.0, g.fraction(), 1e-9);

		SkillGains.Gain percent = SkillGains.parse("+1,234.5 Farming (45.25%)");
		assertEquals(1234.5, percent.amount(), 1e-9);
		assertEquals(0.4525, percent.fraction(), 1e-9);

		SkillGains.Gain maxed = SkillGains.parse("+11.7 Combat (12,345,678/0)");
		assertTrue(maxed.maxed());
		assertEquals(1, maxed.fraction(), 1e-9);
		assertNull(SkillGains.parse("§c98/100     §b100/100 Mana"));
	}

	@Test
	void stripsOnlyTheSkillSegment() {
		assertEquals("§c98/100     §b100/100 Mana", SkillGains.strip("§c98/100     §3+6.6 Mining (435/750)     §b100/100 Mana     "));
	}

	@Test
	void countsEachGainOnceAndSumsTheCombo() {
		SkillGains s = new SkillGains();
		assertTrue(s.read("+7.8 Mining (800/3.5k)", 0));
		assertFalse(s.read("+7.8 Mining (800/3.5k)", 400), "the action bar repeats the same gain");
		assertTrue(s.read("+7.8 Mining (808/3.5k)", 1_000));
		assertEquals(15.6, s.combo(), 1e-9);
		assertEquals(2, s.comboHits());
		assertTrue(s.read("+7.8 Mining (816/3.5k)", 10_000));
		assertEquals(7.8, s.combo(), 1e-9, "a pause starts a new combo");
		assertTrue(s.read("+11.7 Combat (3/125)", 11_000));
		assertEquals(1, s.comboHits());
		assertTrue(s.visible(16_000));
		assertFalse(s.visible(18_000));
	}
}
