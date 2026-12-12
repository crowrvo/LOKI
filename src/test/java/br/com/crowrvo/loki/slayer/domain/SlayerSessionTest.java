package br.com.crowrvo.loki.slayer.domain;

import br.com.crowrvo.loki.slayer.domain.SlayerSession.Quest;
import br.com.crowrvo.loki.slayer.domain.SlayerSession.State;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SlayerSessionTest {
	private static final List<String> GRINDING = List.of("§fSlayer Quest§r§f§p", "§4§4Tarantula Broo§r§4§j§r§4§4dfather IV",
			"§c §7(§e523§7/§c1.4k§r§c§i§r§c§7) Combat XP");

	private static List<List<String>> sidebar(String... quest) {
		return List.of(List.of("§7Purse: §61,000"), List.of(quest));
	}

	@Test
	void readsTheQuestFromTheLoggedSidebar() {
		Quest q = SlayerSession.read(List.of(GRINDING));
		assertEquals("Tarantula Broodfather IV", q.boss());
		assertEquals(4, q.tier());
		assertEquals(State.GRINDING, q.state());
		assertEquals(523, q.progress());
		assertEquals(1400, q.needed());
		assertEquals("Combat XP", q.unit());
		assertEquals("Spider", q.type());
		assertEquals(State.BOSS, SlayerSession.read(sidebar("Slayer Quest", "Sven Packmaster V", "Slay the boss!")).state());
		assertEquals(State.NONE, SlayerSession.read(sidebar("Some Event")).state());
	}

	@Test
	void timesBossesAndComputesRates() {
		long t = 1_000_000;
		SlayerSession s = new SlayerSession();
		s.update(SlayerSession.read(List.of(GRINDING)), t + 0);
		s.update(SlayerSession.read(sidebar("Slayer Quest", "Tarantula Broodfather IV", "Slay the boss!")), t + 60_000);
		assertEquals(15_000, s.bossTime(t + 75_000));
		s.update(SlayerSession.read(sidebar("Slayer Quest", "Tarantula Broodfather IV", "Boss slain!")), t + 90_000);
		s.update(SlayerSession.read(List.of(GRINDING)), t + 100_000);
		s.update(SlayerSession.read(sidebar("Slayer Quest", "Tarantula Broodfather IV", "Slay the boss!")), t + 150_000);
		s.chat("§5§l  NICE! SLAYER BOSS SLAIN!", t + 170_000);
		assertEquals(2, s.bosses());
		assertEquals(25_000, s.averageKill());
		assertEquals(20_000, s.bestKill());
		assertEquals(80_000, s.averageQuest());
		assertEquals(1000, s.xp());
		assertEquals(2 * 3_600_000.0 / 170_000, s.perHour(t + 170_000), 1e-9);
		assertEquals(s.perHour(t + 170_000) * 500, s.xpPerHour(t + 170_000), 1e-9);
	}

	@Test
	void readsTheLevelLine() {
		SlayerSession s = new SlayerSession();
		s.chat("   §5§l» §7Spider Slayer LVL 7 - §r§7Next LVL in §r§d12,345 XP§r§7!", 0);
		assertEquals(7, s.level().level());
		assertEquals(12_345, s.level().toNext());
		s.chat("   » Wolf Slayer LVL 9 - LVL MAXED OUT!", 0);
		assertEquals(0, s.level().toNext());
	}

	@Test
	void talliesDropsOnlyAroundTheBoss() {
		SlayerSession s = new SlayerSession();
		s.update(SlayerSession.read(List.of(GRINDING)), 0);
		assertEquals(false, s.drop("Foul Flesh", '9', 1, 1_000));
		s.update(SlayerSession.read(sidebar("Slayer Quest", "Tarantula Broodfather IV", "Slay the boss!")), 2_000);
		s.chat("NICE! SLAYER BOSS SLAIN!", 30_000);
		assertEquals(true, s.drop("Toxic Arrow Poison", '5', 1, 31_000));
		s.drop("Foul Flesh", '9', 2, 32_000);
		s.drop("Foul Flesh", '9', 1, 33_000);
		assertEquals(false, s.drop("Foul Flesh", '9', 1, 60_000));
		assertEquals(List.of(new SlayerSession.Loot("Foul Flesh", '9', 3), new SlayerSession.Loot("Toxic Arrow Poison", '5', 1)), s.loot());
		s.reset();
		assertEquals(List.of(), s.loot());
	}
}
