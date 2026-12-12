package br.com.crowrvo.loki.viewer.domain;

import br.com.crowrvo.loki.viewer.domain.MissingAccessories.Candidate;
import br.com.crowrvo.loki.viewer.domain.MissingAccessories.Missing;
import br.com.crowrvo.loki.viewer.domain.MissingAccessories.Rules;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MissingAccessoriesTest {
	private static final Rules RULES = Rules.parse("""
			{"talisman_upgrades": {"FEATHER_TALISMAN": ["FEATHER_RING", "FEATHER_ARTIFACT"], "FEATHER_RING": ["FEATHER_ARTIFACT"]},
			 "ignored_talisman": ["CRUX_TALISMAN_1"]}""");
	private static final List<Candidate> ALL = List.of(
			new Candidate("FEATHER_TALISMAN", "Feather Talisman", "COMMON"),
			new Candidate("FEATHER_RING", "Feather Ring", "UNCOMMON"),
			new Candidate("FEATHER_ARTIFACT", "Feather Artifact", "RARE"),
			new Candidate("CRUX_TALISMAN_1", "Crux", "RARE"),
			new Candidate("CHEAP", "Cheap", "EPIC"),
			new Candidate("UNSOLD", "Unsold", "MYTHIC"));
	private static final Map<String, Double> PRICES = Map.of("FEATHER_TALISMAN", 100.0, "FEATHER_RING", 1000.0, "FEATHER_ARTIFACT", 10_000.0,
			"CRUX_TALISMAN_1", 1.0, "CHEAP", 120.0);

	private static List<Missing> find(Set<String> owned) {
		return MissingAccessories.find(owned, ALL, RULES, id -> PRICES.getOrDefault(id, 0.0));
	}

	@Test
	void sortsByCoinsPerMagicalPowerAndSkipsIgnoredAndUnpriced() {
		List<Missing> m = find(Set.of());
		assertEquals(List.of("CHEAP", "FEATHER_TALISMAN", "FEATHER_RING", "FEATHER_ARTIFACT"), m.stream().map(Missing::id).toList());
		assertEquals(12, m.getFirst().gain());
	}

	@Test
	void upgradesCountOnlyTheExtraPowerAndOwnedUpgradesHideLowerTiers() {
		List<Missing> m = find(Set.of("FEATHER_TALISMAN"));
		Missing ring = m.stream().filter(x -> x.id().equals("FEATHER_RING")).findFirst().orElseThrow();
		assertEquals(2, ring.gain());
		assertEquals("Feather Talisman", ring.replaces());
		assertEquals(List.of("CHEAP"), find(Set.of("FEATHER_ARTIFACT")).stream().map(Missing::id).toList());
	}
}
