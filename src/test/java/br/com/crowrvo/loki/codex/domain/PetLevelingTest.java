package br.com.crowrvo.loki.codex.domain;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PetLevelingTest {
	@BeforeAll
	static void load() throws Exception {
		try (var in = PetLevelingTest.class.getResourceAsStream("/neu/pets.json")) {
			PetLeveling.parse(JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject());
		}
	}

	@Test
	void totalsMatchTheWiki() {
		assertEquals(5_624_785, PetLeveling.xp("BEE", 0, 100));
		assertEquals(25_353_230, PetLeveling.xp("BEE", 4, 100));
		assertEquals(0, PetLeveling.xp("BEE", 4, 1));
		assertEquals(660, PetLeveling.xp("BEE", 4, 2));
	}

	@Test
	void keptExperienceIsALowerLevelAtAHigherRarity() {
		long rareMax = PetLeveling.xp("BEE", 2, 100);
		assertEquals(100, PetLeveling.level("BEE", 2, rareMax));
		int asEpic = PetLeveling.level("BEE", 3, rareMax);
		assertEquals(true, asEpic < 100 && asEpic > 80, "epic level " + asEpic);
		assertEquals(100, PetLeveling.level("BEE", 4, 1e12));
	}

	@Test
	void dragonsGoToTwoHundred() {
		assertEquals(200, PetLeveling.maxLevel("GOLDEN_DRAGON"));
		assertEquals(25_353_230 + 100 * 1_886_700L, PetLeveling.xp("GOLDEN_DRAGON", 4, 200));
		assertEquals(200, PetLeveling.level("GOLDEN_DRAGON", 4, 1e12));
	}
}
