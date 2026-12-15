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
		assertEquals(new LevelUp(Kind.GARDEN, "Mushroom", "28", "29"), LevelUps.read("  §r§b§lGARDEN MILESTONE §3Mushroom §828➜§329"));
		assertNull(LevelUps.read("§f §r§2 LEVEL UP! "));
		assertTrue(LevelUps.bestiaryHeader("§f                         §r§6§lBESTIARY MILESTONE"));
		LevelUp bestiary = LevelUps.bestiary("§f                                   §r§8318§r§8➡§r§e319");
		assertEquals(new LevelUp(Kind.BESTIARY, "Bestiary", "318", "319"), bestiary);
		assertFalse(bestiary.milestone());
		assertTrue(new LevelUp(Kind.BESTIARY, "Bestiary", "319", "320").milestone());
	}

	@Test
	void marksMilestones() {
		assertEquals(49, LevelUps.number("XLIX"));
		assertTrue(new LevelUp(Kind.SKILL, "Farming", "49", "50").milestone());
		assertTrue(new LevelUp(Kind.COLLECTION, "Coal", "IX", "X").milestone());
		assertFalse(new LevelUp(Kind.SKILL, "Mining", "3", "4").milestone());
	}
}
