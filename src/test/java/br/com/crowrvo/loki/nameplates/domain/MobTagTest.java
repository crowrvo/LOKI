package br.com.crowrvo.loki.nameplates.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MobTagTest {
	@Test
	void readsLevelNameColorAndHealth() {
		MobTag t = MobTag.parse("§8[§r§7Lv14§r§8] §r§2§r§f §r§cChillshot§r §r§e183§r§f/§r§a400§r§c❤");
		assertEquals(14, t.level());
		assertEquals("Chillshot", t.name());
		assertEquals('c', t.color());
		assertEquals("183", t.health());
		assertEquals("400", t.maxHealth());
		assertEquals(183 / 400.0, t.fraction(), 1e-9);
	}

	@Test
	void readsSuffixesSlayersAndDeadMobs() {
		MobTag sven = MobTag.parse("§8[§r§7Lv231§r§8] §r§a §r§fSven Packmaster IV §r§a2M§r§f/§r§a2M§r§c❤");
		assertEquals("Sven Packmaster IV", sven.name());
		assertEquals('f', sven.color());
		assertEquals(1.0, sven.fraction());
		assertEquals(471 / 500.0, MobTag.parse("§8[§r§7Lv124§r§8] §r§9§r§a §r§cManta Ray§r §r§a471k§r§f/§r§a500k§r§c❤").fraction(), 1e-9);
		assertEquals(1732 / 2000.0, MobTag.parse("§8[§r§7Lv17§r§8] §r§9§r§4 §r§cTrash Gobbler§r §r§a1,732§r§f/§r§a2,000§r§c❤").fraction(), 1e-9);
		assertTrue(MobTag.parse("§8[§r§7Lv14§r§8] §r§f §r§cSkeleton§r §r§c0§r§f/§r§a707§r§c❤").dead());
	}

	@Test
	void readsGardenPestsWithoutLevelOrMaximum() {
		MobTag pest = MobTag.parse("§2 §r§cPraying Mantis§r §r§a600§r§c❤");
		assertEquals(-1, pest.level());
		assertEquals("Praying Mantis", pest.name());
		assertEquals(1.0, pest.fraction());
	}

	@Test
	void ignoresNpcsAndHolograms() {
		assertNull(MobTag.parse("Banker"));
		assertNull(MobTag.parse("Bits Purse: §r§b29,108"));
		assertNull(MobTag.parse("§8[§r§7Lv1§r§8] §r§6Armadillo"));
	}
}
