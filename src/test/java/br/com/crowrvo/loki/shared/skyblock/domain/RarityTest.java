package br.com.crowrvo.loki.shared.skyblock.domain;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RarityTest {
	@Test
	void readsTheRarityLine() {
		assertEquals(Rarity.LEGENDARY, Rarity.of(List.of("§7Damage: §c+100", "", "§6§lLEGENDARY SWORD")));
		assertEquals(Rarity.UNCOMMON, Rarity.of(List.of("§a§lUNCOMMON", "", "§7Cost")));
		assertEquals(Rarity.VERY_SPECIAL, Rarity.of(List.of("§c§lVERY SPECIAL")));
		assertEquals(Rarity.MYTHIC, Rarity.of(List.of("§d§l§ka§r §d§lMYTHIC DUNGEON CHESTPLATE §d§l§ka")));
		assertEquals(Rarity.COMMON, Rarity.of(List.of("§f§lCOMMON DEPLOYABLE")));
	}

	@Test
	void ignoresOtherText() {
		assertNull(Rarity.of(List.of("§7Click to equip!")));
		assertNull(Rarity.of(List.of()));
		assertNull(Rarity.of(List.of("§7Rarely seen")));
	}
}
