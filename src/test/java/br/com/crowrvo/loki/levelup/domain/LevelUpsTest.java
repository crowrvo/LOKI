package br.com.crowrvo.loki.levelup.domain;

import br.com.crowrvo.loki.levelup.domain.LevelUps.Kind;
import br.com.crowrvo.loki.levelup.domain.LevelUps.LevelUp;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LevelUpsTest {
	@Test
	void readsSkillAndCollectionLevelUps() {
		assertEquals(new LevelUp(Kind.SKILL, "Mining", "3", "4"), LevelUps.read("  §r§b§lSKILL LEVEL UP §3Mining §83➜§34"));
		assertEquals(new LevelUp(Kind.SKILL, "Taming", null, "1"), LevelUps.read("  §r§b§lSKILL LEVEL UP §3Taming §31"));
		assertEquals(new LevelUp(Kind.COLLECTION, "Coal", null, "I"), LevelUps.read("  §r§6§lCOLLECTION LEVEL UP §eCoal §eI"));
		assertNull(LevelUps.read("§f §r§2 LEVEL UP! "));
	}

	@Test
	void marksMilestones() {
		assertEquals(49, LevelUps.number("XLIX"));
		assertTrue(new LevelUp(Kind.SKILL, "Farming", "49", "50").milestone());
		assertTrue(new LevelUp(Kind.COLLECTION, "Coal", "IX", "X").milestone());
		assertFalse(new LevelUp(Kind.SKILL, "Mining", "3", "4").milestone());
	}
}
