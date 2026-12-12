package br.com.crowrvo.loki.heart.domain;

import br.com.crowrvo.loki.heart.domain.HeartCosts.Step;
import br.com.crowrvo.loki.heart.domain.HeartPage.Perk;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HeartCostsTest {
	private static HeartCosts costs() throws Exception {
		try (var in = HeartCostsTest.class.getResourceAsStream("/heart/hotmlayout.json")) {
			return HeartCosts.parse(HeartKind.MOUNTAIN, new String(in.readAllBytes(), StandardCharsets.UTF_8));
		}
	}

	private static Perk perk(String name, int level, int max, String cost) {
		return new Perk(3, 3, "emerald", "§a" + name, List.of("§7Level " + level + "§8/" + max, "", "§7Cost", cost));
	}

	@Test
	void nextLevelComesFromTheLoreAndLaterOnesFromTheFormula() throws Exception {
		HeartCosts c = costs();
		Perk buff = perk("Powder Buff", 17, 50, "§d12,359 Gemstone Powder");
		assertEquals(new Step("Gemstone Powder", 12359, false), c.step(buff, 17));
		assertEquals(new Step("Gemstone Powder", (long) Math.floor(Math.pow(20, 3.2)), false), c.step(buff, 18));
		assertEquals(50, c.max(buff));
	}

	@Test
	void coreCostsFollowTheTableAndSwitchPowder() throws Exception {
		HeartCosts c = costs();
		Perk core = perk("Core of the Mountain", 7, 10, "§b750,000 Glacite Powder");
		assertEquals(new Step("Glacite Powder", 1_000_000, false), c.step(core, 8));
		assertEquals(new Step("Glacite Powder", 1_250_000, false), c.step(core, 9));
	}

	@Test
	void outdatedFormulaFallsBackToAnEstimateFromTheLore() throws Exception {
		Perk mole = perk("Mole", 1, 200, "§d10 Gemstone Powder");
		Step s = costs().step(mole, 2);
		assertTrue(s.estimated());
		assertEquals((long) Math.floor(Math.pow(4, Math.log(10) / Math.log(3))), s.amount());
	}

	@Test
	void unknownPerksWithoutLoreHaveNoCost() throws Exception {
		assertNull(costs().step(new Perk(1, 1, "emerald", "§aNew Perk", List.of("§7Level 3§8/10")), 4));
		assertNull(HeartCosts.NONE.step(perk("Mole", 1, 200, "§7nothing"), 2));
	}

	@Test
	void readsAndWritesAmounts() {
		assertEquals(1_234_567, HeartCosts.amount("1,234,567"));
		assertEquals(1_200_000, HeartCosts.amount("1.2M"));
		assertEquals(15_500, HeartCosts.amount("15.5k"));
		assertEquals("1.23M", HeartCosts.compact(1_234_567));
		assertEquals("9,999", HeartCosts.compact(9999));
	}

	@Test
	void totalSumsThePlanPerPowder() throws Exception {
		HeartCosts c = costs();
		HeartTree tree = new HeartTree(HeartKind.MOUNTAIN);
		Perk buff = perk("Powder Buff", 17, 50, "§d12,359 Gemstone Powder");
		HeartPage page = new HeartPage(HeartKind.MOUNTAIN, List.of(new HeartPage.Tier(3, 0, "x", "Tier 3", List.of())), List.of(buff),
				List.of(new HeartPage.Currency("Gemstone Powder", 'd', "1")), List.of(), false, false);
		tree.merge(page);
		Perk saved = tree.perks().getFirst();
		assertFalse(tree.planned(saved));
		tree.plan(saved, 19);
		assertTrue(tree.planned(saved));
		var total = c.total(tree);
		assertEquals(12359 + (long) Math.floor(Math.pow(20, 3.2)), total.need().get("Gemstone Powder"));
		assertFalse(total.estimated() || total.unknown());
		assertEquals(19, HeartTree.fromJson(HeartKind.MOUNTAIN, tree.toJson()).plan(saved));
	}

	@Test
	void describesThePerkAtAnyLevel() throws Exception {
		HeartCosts c = costs();
		assertTrue(c.effect("Mining Fortune", 20, 1).getFirst().replaceAll("§.", "").contains("+40") && c.effect("Mining Fortune", 20, 1).size() == 1);
		assertEquals(List.of(), c.effect("Mining Fortune", 0, 1));
		assertEquals(List.of(), c.effect("Nope", 3, 1));
		assertTrue(String.join("\n", c.effect("Mining Speed Boost", 1, 3)).contains("250"));
	}
}
