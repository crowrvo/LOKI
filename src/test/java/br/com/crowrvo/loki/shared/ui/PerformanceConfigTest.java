package br.com.crowrvo.loki.shared.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PerformanceConfigTest {
	@Test
	void presetSetsToggles() {
		PerformanceConfig c = new PerformanceConfig();
		c.preset = PerformanceConfig.Preset.LIGHT;
		c.changed("preset");
		assertFalse(c.hudAnimations);
		assertFalse(c.menuAnimations);
		c.apply(PerformanceConfig.Preset.QUALITY);
		assertTrue(c.hudAnimations);
		assertTrue(c.menuAnimations);
	}

	@Test
	void editingAToggleMakesItCustom() {
		PerformanceConfig c = new PerformanceConfig();
		c.hudAnimations = true;
		c.changed("hudAnimations");
		assertEquals(PerformanceConfig.Preset.CUSTOM, c.preset);
		c.apply(PerformanceConfig.Preset.CUSTOM);
		assertTrue(c.hudAnimations);
		assertTrue(c.menuAnimations);
	}

	@Test
	void defaultsMatchBalanced() {
		PerformanceConfig c = new PerformanceConfig(), b = new PerformanceConfig();
		b.apply(PerformanceConfig.Preset.BALANCED);
		assertEquals(b.hudAnimations, c.hudAnimations);
		assertEquals(b.menuAnimations, c.menuAnimations);
	}
}
