package br.com.crowrvo.loki.viewer.domain;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class SkyPlayerTest {
	private static SkyPlayer techno() {
		var in = SkyPlayerTest.class.getResourceAsStream("/viewer/technoblade.json");
		return SkyPlayer.parse(JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject());
	}

	@Test
	void skillLevelsFollowTheXpTable() {
		assertEquals(0, SkyLevels.skill("Combat", 49).level());
		assertEquals(1, SkyLevels.skill("Combat", 50).level());
		assertEquals(50, SkyLevels.skill("Combat", 55_172_425).level());
		assertEquals(60, SkyLevels.skill("Combat", 111_672_425).level());
		assertTrue(SkyLevels.skill("Combat", 2e9).maxed());
		assertEquals(50, SkyLevels.skill("Fishing", 2e9).level());
		assertEquals(25, SkyLevels.skill("Runecrafting", 94_450).level());
		assertEquals(0.5, SkyLevels.skill("Combat", 25).progress(), 1e-9);
	}

	@Test
	void catacombsKeepsCountingPast50() {
		assertEquals(49, SkyLevels.catacombs(569_809_639).level());
		assertEquals(50, SkyLevels.catacombs(569_809_640).level());
		assertEquals(52, SkyLevels.catacombs(569_809_640 + 450_000_000L).level());
		assertEquals(0.25, SkyLevels.catacombs(569_809_640 + 450_000_000L).progress(), 1e-9);
	}

	@Test
	void slayerLevelsUseEachBossTable() {
		assertEquals(0, SkyLevels.slayer("zombie", 4).level());
		assertEquals(4, SkyLevels.slayer("zombie", 1000).level());
		assertEquals(3, SkyLevels.slayer("wolf", 1000).level());
		assertEquals(9, SkyLevels.slayer("enderman", 1_500_000).level());
		assertEquals(5, SkyLevels.slayer("vampire", 2400).level());
	}

	@Test
	void readsTheWorkerResponse() {
		SkyPlayer p = techno();
		assertEquals("b876ec32e396476ba1158438d83c67d4", p.uuid());
		assertEquals(5, p.profiles().size());
		assertEquals("Watermelon", p.selected().name());
		SkyPlayer.Profile mango = p.profiles().get(2);
		assertEquals("Mango", mango.name());
		assertEquals(7, mango.members());
		assertTrue(mango.skillsApi());
		assertEquals(48, mango.skills().getFirst().level().level());
		assertEquals(179, mango.fairySouls());
		assertTrue(mango.ageYears(p.fetchedAt()) > 7);
		assertEquals(0.0, mango.bank());
		assertEquals(6, mango.slayers().size());
		assertFalse(mango.inventoryApi());
	}

	private static SkyPlayer active() {
		var in = SkyPlayerTest.class.getResourceAsStream("/viewer/active.json");
		return SkyPlayer.parse(JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject());
	}

	@Test
	void readsEveryPageOfAnActiveProfile() {
		SkyPlayer.Profile p = active().profiles().getFirst();
		assertEquals("Peach", p.name());
		assertEquals(57, p.pets().size());
		assertEquals("LEGENDARY", p.pets().getFirst().tier());
		assertEquals(6189, p.dungeons().secrets());
		assertEquals(314, p.dungeons().completions(false));
		assertEquals(11, p.dungeons().completions(true));
		SkyPlayer.Floor f7 = p.dungeons().normal().getLast();
		assertEquals(7, f7.tier());
		assertEquals(310, f7.bestScore());
		assertEquals(459830, f7.fastestSPlus());
		assertEquals(0, p.dungeons().normal().getFirst().tier());
		assertEquals(339, p.slayers().getFirst().kills()[3]);
		assertEquals(855, p.accessories().magicalPower());
		assertEquals("forceful", p.accessories().power());
		assertEquals(7, p.heart().mining().get("core_of_the_mountain"));
		assertEquals(2, p.heart().foraging().get("center_of_the_forest"));
		assertFalse(p.heart().mining().containsKey("toggle_mining_speed"));
		assertEquals(9, p.heart().miningTier());
		assertEquals(8_672_262L, p.heart().powders().get("Mithril Powder"));
		assertEquals("mining_speed_boost", p.heart().miningAbility());
		assertTrue(p.inventoryApi());
		assertEquals(java.util.List.of("Inventory", "Ender Chest", "Backpack 1", "Personal Vault", "Accessory Bag", "Quiver"),
				p.bags().stream().map(SkyPlayer.Bag::name).toList());
		assertFalse(p.sacks().isEmpty());
		assertTrue(p.misc().stream().anyMatch(s -> s.label().equals("Kuudra runs") && s.value() == 25));
		assertTrue(p.summary(p.firstJoin()).stream().anyMatch(s -> s.label().equals("Magical Power") && s.value() == 855));
		SkyPlayer.Profile fresh = active().profiles().getLast();
		assertFalse(fresh.inventoryApi());
		assertTrue(fresh.dungeons().normal().isEmpty());
	}
}
