package br.com.crowrvo.loki.party.domain;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DungeonTeamTest {
	@Test
	void readsClassesFromTheTabAndHealthFromTheSidebar() {
		DungeonTeam team = DungeonTeam.read(
				List.of("§8[§r§b65§r§8] §r§bAlice §r§7♲ §r§f(§r§dMage XL§r§f)", "§8[§r§a40§r§8] §r§a[VIP] Bob §r§f(§r§cDEAD§r§f)",
						"§8[§r§a12§r§8] §r§7Carol §r§f(§r§dEMPTY§r§f)", "§7Purse: §61,000"),
				List.of("§e[M] §bAlice §a12.5k§c❤", "§e[T] §aBob §cDEAD", "§e[H] §7Dave §e900§c❤"));
		assertEquals("§dMage XL §8· §a12.5k❤", team.of("alice").line());
		assertTrue(team.of("Bob").dead());
		assertNull(team.of("Carol"));
		DungeonTeam.Slot dave = team.of("Dave");
		assertEquals("Healer", dave.dungeonClass());
		assertEquals("§e900❤", dave.health());
	}

	@Test
	void isEmptyOutsideDungeons() {
		assertSame(DungeonTeam.EMPTY, DungeonTeam.read(List.of("§7Purse: §61,000"), List.of("§fSlayer Quest")));
	}
}
