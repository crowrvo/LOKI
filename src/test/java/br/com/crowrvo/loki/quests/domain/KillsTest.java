package br.com.crowrvo.loki.quests.domain;

import br.com.crowrvo.loki.nameplates.domain.MobTag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class KillsTest {
	private static final MobTag ALIVE = MobTag.parse("§8[§7Lv1§8] §cZombie §a80§f/§a100§c❤"),
			DEAD = MobTag.parse("§8[§7Lv1§8] §cZombie §e0§f/§a100§c❤");

	@Test
	void countsTheMobYouHitWhenItDies() {
		Kills k = new Kills();
		k.hit(7, ALIVE, 0);
		assertNull(k.seen(7, ALIVE, false, 500));
		assertNull(k.seen(8, DEAD, false, 500));
		assertEquals("Zombie", k.seen(7, DEAD, false, 1_000));
		assertNull(k.seen(7, DEAD, false, 1_050));
		k.hit(9, ALIVE, 2_000);
		assertEquals("Zombie", k.seen(9, null, true, 2_100));
	}

	@Test
	void forgetsOldHitsAndLateRemovals() {
		Kills k = new Kills();
		k.hit(1, ALIVE, 0);
		assertNull(k.seen(1, ALIVE, false, 7_000));
		assertTrue(k.watched().isEmpty());
		k.hit(2, ALIVE, 0);
		assertEquals("Zombie", k.gone(2, 1_000));
		k.hit(3, ALIVE, 0);
		assertNull(k.gone(3, 3_000));
		k.hit(4, DEAD, 0);
		assertTrue(k.watched().isEmpty());
	}
}
