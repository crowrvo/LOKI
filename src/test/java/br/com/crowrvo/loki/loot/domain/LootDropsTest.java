package br.com.crowrvo.loki.loot.domain;

import br.com.crowrvo.loki.loot.domain.LootDrops.Drop;
import br.com.crowrvo.loki.loot.domain.LootDrops.Kind;
import br.com.crowrvo.loki.loot.domain.LootDrops.Tier;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class LootDropsTest {
	@Test
	void readsTheRareDropFromTheLog() {
		Drop d = LootDrops.parse("§6§lRARE DROP! §aSlow and Groovy Vinyl §e(§e+92.25)");
		assertEquals(Kind.RARE, d.kind());
		assertEquals("Slow and Groovy Vinyl", d.name());
		assertEquals('a', d.color());
		assertEquals(1, d.count());
	}

	@Test
	void readsMagicFindCountsAndSlayerParentheses() {
		Drop d = LootDrops.parse("§d§lCRAZY RARE DROP!  §7(§r§6Warden Heart§7) §b(+312% ✯ Magic Find)");
		assertEquals(Kind.CRAZY_RARE, d.kind());
		assertEquals("Warden Heart", d.name());
		assertEquals('6', d.color());
		assertEquals(312, d.magicFind());
		Drop two = LootDrops.parse("§9§lVERY RARE DROP! §r§a2x §r§9Enchanted Book §b(+50% ✯ Magic Find)");
		assertEquals(2, two.count());
		assertEquals("Enchanted Book", two.name());
		assertEquals(Kind.PET, LootDrops.parse("§5§lPET DROP! §r§5Baby Yeti §b(+80% ✯ Magic Find)").kind());
	}

	@Test
	void readsCatchesAndPestDrops() {
		Drop c = LootDrops.parse("§6§lGREAT CATCH! §r§bYou found a §r§5Fish Affinity Talisman§r§b.");
		assertEquals(Kind.CATCH, c.kind());
		assertEquals("Fish Affinity Talisman", c.name());
		assertEquals('5', c.color());
		Drop p = LootDrops.parse("§eYou received §a66x Enchanted Brown Mushroom §efor killing a §2Slug§e!");
		assertEquals(Kind.PEST, p.kind());
		assertEquals(66, p.count());
		assertEquals("Enchanted Brown Mushroom", p.name());
		assertEquals('a', p.color());
	}

	@Test
	void readsDyeAnnouncementsWithTheFinder() {
		Drop d = LootDrops.parse("§6§lWOW! §r§b[MVP§r§d+§r§b] Crowrvo §r§6found §r§5Carmine Dye §r§8#432§r§6!");
		assertEquals(Kind.DYE, d.kind());
		assertEquals("Carmine Dye", d.name());
		assertEquals("Crowrvo", d.finder());
		assertEquals('5', d.color());
	}

	@Test
	void ranksEveryDropOnTheCelebrationLadder() {
		Set<String> life = Set.of("OVERFLUX_CAPACITOR");
		assertEquals(Tier.TOAST, tier("§6§lRARE DROP! §aSlow and Groovy Vinyl", null, 0, life));
		assertEquals(Tier.NOTABLE, tier("§9§lVERY RARE DROP! §r§9Summoning Eye", "SUMMONING_EYE", 900_000, life));
		assertEquals(Tier.CRAZY, tier("§9§lVERY RARE DROP! §r§9Summoning Eye", "SUMMONING_EYE", 2_000_000, life));
		assertEquals(Tier.CRAZY, tier("§d§lCRAZY RARE DROP! §r§6Warden Heart", "WARDEN_HEART", 0, life));
		assertEquals(Tier.INSANE, tier("§c§lINSANE DROP! §r§6Judgement Core", "JUDGEMENT_CORE", 0, life));
		assertEquals(Tier.RNGESUS, tier("§5§lPRAY TO RNGESUS DROP! §r§5Shard", "SHARD", 0, life));
		assertEquals(Tier.LIFETIME, tier("§5§lPRAY TO RNGESUS DROP! §r§5Overflux Capacitor", "OVERFLUX_CAPACITOR", 0, life));
		assertEquals(Tier.LIFETIME, tier("§6§lRARE DROP! §5Carmine Dye", "DYE_CARMINE", 0, life));
		assertEquals(Tier.LIFETIME, tier("§6§lRARE DROP! §6Something", "X", 150_000_000, life));
	}

	private static Tier tier(String line, String id, double value, Set<String> life) {
		return LootDrops.tier(LootDrops.parse(line), id, value, life, 100_000_000, 1_000_000);
	}

	@Test
	void ignoresEverythingElse() {
		assertNull(LootDrops.parse("§b§lCOMPACT! §r§fYou found an §r§aEnchanted Cobblestone§r§f!"));
		assertNull(LootDrops.parse("§aYou picked up 3 items"));
	}
}
