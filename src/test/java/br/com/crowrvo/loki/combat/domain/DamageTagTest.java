package br.com.crowrvo.loki.combat.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DamageTagTest {
	@Test
	void readsHitsSeenInTheDataLog() {
		DamageTag hit = DamageTag.parse("§71,320");
		assertEquals(1320, hit.amount());
		assertFalse(hit.crit());
		assertEquals('7', hit.color());
		DamageTag star = DamageTag.parse("§747✷");
		assertEquals(47, star.amount());
		assertEquals("✷", star.suffix());
		assertEquals('3', DamageTag.parse("§3250").color());
	}

	@Test
	void readsCrits() {
		DamageTag crit = DamageTag.parse("§f✧§r§f1§r§e2§r§6,§r§63§r§c4§r§d5✧");
		assertEquals(12345, crit.amount());
		assertTrue(crit.crit());
	}

	@Test
	void ignoresEverythingElse() {
		assertNull(DamageTag.parse("§8[§r§7Lv17§r§8] §r§cTrash Gobbler§r §r§e587§r§f/§r§a2,000§r§c❤"));
		assertNull(DamageTag.parse("Bits Purse: §r§b29,108"));
		assertNull(DamageTag.parse("§62024 Halloween Event Level: §r§5100"));
		assertNull(DamageTag.parse("12,34"));
		assertNull(DamageTag.parse(""));
	}

	@Test
	void abbreviates() {
		assertEquals("9,999", DamageTag.abbreviate(9_999));
		assertEquals("12.3k", DamageTag.abbreviate(12_345));
		assertEquals("1.5M", DamageTag.abbreviate(1_500_000));
		assertEquals("250M", DamageTag.abbreviate(250_000_000));
	}
}
