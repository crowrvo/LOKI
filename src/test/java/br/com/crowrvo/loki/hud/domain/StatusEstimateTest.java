package br.com.crowrvo.loki.hud.domain;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class StatusEstimateTest {
	private static ActionBarStats stats(int mana, int max, int overflow, int vitality) {
		return new ActionBarStats(1000, 1000, 100, mana, max, overflow, vitality, 100, N, N, N, N, N, N, "");
	}

	private static final int N = ActionBarStats.NONE;

	private static ActionBarStats drill(int cost) {
		return new ActionBarStats(1000, 1000, 100, N, N, 0, N, N, N, 113, 3000, N, N, cost, "");
	}

	@Test
	void keepsLastKnownAndRegenerates() {
		var e = new StatusEstimate();
		assertNull(e.current(0));
		e.update(stats(100, 500, 0, 50), 0);
		assertEquals(100, e.current(0).mana());
		assertEquals(110, e.current(1000).mana());
		assertEquals(55, e.current(1000).vitality());
		assertEquals(500, e.current(60_000).mana());
	}

	@Test
	void hiddenStatsStayCached() {
		var e = new StatusEstimate();
		e.update(stats(100, 500, 0, 50), 0);
		e.update(drill(N), 500);
		var now = e.current(1000);
		assertEquals(110, now.mana());
		assertEquals(55, now.vitality());
		assertEquals(113, now.fuel());
		e.update(stats(300, 500, 0, 50), 2000);
		assertEquals(N, e.current(2000).fuel());
	}

	@Test
	void confirmedCostComesOffOnce() {
		var e = new StatusEstimate();
		e.update(stats(500, 500, 0, 100), 0);
		e.update(drill(50), 0);
		e.update(drill(50), 0);
		assertEquals(450, e.current(0).mana());
	}

	@Test
	void predictionSettledByConfirmation() {
		var e = new StatusEstimate();
		e.update(stats(500, 500, 0, 100), 0);
		e.update(drill(N), 0);
		e.spend(new AbilityCost(45, 0), 0);
		assertEquals(455, e.current(0).mana());
		e.update(drill(50), 0);
		assertEquals(450, e.current(0).mana());
	}

	@Test
	void unconfirmedPredictionIsKept() {
		var e = new StatusEstimate();
		e.update(stats(500, 500, 0, 100), 0);
		e.update(drill(N), 0);
		e.spend(new AbilityCost(45, 0), 0);
		assertEquals(475, e.current(2000).mana());
	}

	@Test
	void rejectedPredictionIsGivenBack() {
		var e = new StatusEstimate();
		e.update(stats(500, 500, 0, 100), 0);
		e.update(drill(N), 0);
		e.spend(new AbilityCost(45, 10), 0);
		e.reject(400);
		assertEquals(500, e.current(400).mana());
		assertEquals(100, e.current(400).vitality());
	}

	@Test
	void smallServerDifferenceKeepsTheGuess() {
		var e = new StatusEstimate();
		e.update(stats(500, 500, 0, 100), 0);
		e.spend(new AbilityCost(45, 0), 0);
		e.update(stats(462, 500, 0, 100), 0);
		assertEquals(455, e.current(0).mana());
	}

	@Test
	void spendsManaFirstThenOverflow() {
		var e = new StatusEstimate();
		e.update(stats(500, 500, 100, 100), 0);
		e.spend(new AbilityCost(150, 0), 0);
		var now = e.current(0);
		assertEquals(100, now.overflowMana());
		assertEquals(350, now.mana());
		e.spend(new AbilityCost(400, 0), 0);
		now = e.current(0);
		assertEquals(0, now.mana());
		assertEquals(50, now.overflowMana());
	}

	@Test
	void realUpdateReplacesTheGuess() {
		var e = new StatusEstimate();
		e.update(stats(500, 500, 0, 100), 0);
		e.spend(new AbilityCost(45, 20), 0);
		e.update(stats(470, 500, 0, 60), 300);
		assertEquals(470, e.current(300).mana());
		assertEquals(60, e.current(300).vitality());
	}

	@Test
	void abilityCostFromLore() {
		List<String> aotv = List.of(
				"Damage: +100",
				"Ability: Instant Transmission RIGHT CLICK",
				"Teleport 12 blocks ahead of you.",
				"Mana Cost: 45",
				"Ability: Ether Transmission SNEAK RIGHT CLICK",
				"Teleport to your targeted block.",
				"Mana Cost: 180",
				"MYTHIC SWORD");
		assertEquals(new AbilityCost(45, 0), AbilityCost.of(aotv, true, false));
		assertEquals(new AbilityCost(180, 0), AbilityCost.of(aotv, true, true));
		assertEquals(AbilityCost.NONE, AbilityCost.of(aotv, false, false));

		List<String> wand = List.of("Ability: Heal RIGHT CLICK", "Heals nearby players.", "Vitality Cost: 30");
		assertEquals(new AbilityCost(0, 30), AbilityCost.of(wand, true, false));
	}
}
