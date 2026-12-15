package br.com.crowrvo.loki.codex.domain;

import br.com.crowrvo.loki.codex.domain.Codex.Kind;
import br.com.crowrvo.loki.codex.domain.NeuData.Item;
import br.com.crowrvo.loki.codex.domain.NeuData.Recipe;
import br.com.crowrvo.loki.codex.domain.NeuData.Stack;
import br.com.crowrvo.loki.codex.domain.NeuData.Type;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CodexTest {
	private static final String[] FILES = {
			"""
			{"internalname":"ASPECT_OF_THE_END","displayname":"§9Aspect of the End","itemid":"minecraft:diamond_sword",
			 "lore":["§7Damage: §c+100","§6Ability: Instant Transmission","§9§lRARE SWORD"],"crafttext":"Requires: Ender Pearl VIII",
			 "recipe":{"A1":"","A2":"ENCHANTED_EYE_OF_ENDER:16","A3":"","B1":"","B2":"ENCHANTED_EYE_OF_ENDER:16","B3":"","C1":"","C2":"STICK","C3":""}}
			""",
			"""
			{"internalname":"ENCHANTED_EYE_OF_ENDER","displayname":"§aEnchanted Eye of Ender","itemid":"minecraft:ender_eye",
			 "lore":["§a§lUNCOMMON"],
			 "recipe":{"A1":"ENDER_EYE:16","A2":"ENDER_EYE:16","A3":"","B1":"","B2":"","B3":"","C1":"","C2":"","C3":"","count":1}}
			""",
			"""
			{"internalname":"ENDER_EYE","displayname":"§fEye of Ender","itemid":"minecraft:ender_eye","lore":["§f§lCOMMON"]}
			""",
			"""
			{"internalname":"DIAMOND","displayname":"§fDiamond","itemid":"minecraft:diamond","lore":["§f§lCOMMON"],
			 "recipe":{"A1":"DIAMOND_BLOCK","A2":"","A3":"","B1":"","B2":"","B3":"","C1":"","C2":"","C3":"","count":9}}
			""",
			"""
			{"internalname":"DIAMOND_BLOCK","displayname":"§fBlock of Diamond","itemid":"minecraft:diamond_block","lore":["§f§lCOMMON"],
			 "recipe":{"A1":"DIAMOND:9","A2":"","A3":"","B1":"","B2":"","B3":"","C1":"","C2":"","C3":"","count":1}}
			""",
			"""
			{"internalname":"ENCHANTED_DIAMOND","displayname":"§aEnchanted Diamond","itemid":"minecraft:diamond","lore":["§a§lUNCOMMON"],
			 "recipe":{"A1":"DIAMOND:32","A2":"DIAMOND:32","A3":"DIAMOND:32","B1":"DIAMOND:32","B2":"DIAMOND:32","B3":"","C1":"","C2":"","C3":""}}
			""",
			"""
			{"internalname":"DIVAN_HELMET","displayname":"§6Helmet of Divan","itemid":"minecraft:player_head",
			 "lore":["§6§lLEGENDARY HELMET"],
			 "recipes":[{"type":"forge","inputs":["DIVAN_FRAGMENT:5","ENCHANTED_DIAMOND:2"],"count":1,"duration":82800}]}
			""",
			"""
			{"internalname":"LAPIS_ZOMBIE_MONSTER","displayname":"§fLapis Zombie","itemid":"minecraft:zombie_head","lore":[],
			 "recipes":[{"type":"drops","name":"§fLapis Zombie","extra":["§7- Lapis Quarry"],
			  "drops":[{"id":"ENCHANTED_DIAMOND","chance":"1%"},{"id":"DIAMOND:2","chance":"50%"}]}]}
			""",
			"""
			{"internalname":"ARMADILLO;1","displayname":"§7[Lvl {LVL}] §aArmadillo","itemid":"minecraft:player_head","lore":["§a§lUNCOMMON"],
			 "recipes":[{"type":"katgrade","coins":10000,"time":10800,"input":"ARMADILLO;0","output":"ARMADILLO;1","items":[]}]}
			""",
			"""
			{"internalname":"ADVENTURER_NPC","displayname":"§fAdventurer","itemid":"minecraft:player_head","lore":[],
			 "recipes":[{"type":"npc_shop","cost":["SKYBLOCK_COIN:8"],"result":"ENDER_EYE"},
			  {"type":"npc_shop","cost":["ENCHANTED_DIAMOND:2","SKYBLOCK_COIN:5000"],"result":"DIVAN_HELMET"}]}
			"""};

	private static Codex codex() {
		Map<String, Item> items = new LinkedHashMap<>();
		List<Recipe> recipes = new ArrayList<>();
		for (String f : FILES) NeuData.read(JsonParser.parseString(f).getAsJsonObject(), items, recipes);
		return new Codex(items, recipes);
	}

	@Test
	void readsEveryRecipeType() {
		Codex c = codex();
		Recipe aote = c.recipes("ASPECT_OF_THE_END").getFirst();
		assertEquals(Type.CRAFTING, aote.type());
		assertEquals("Requires: Ender Pearl VIII", aote.extra());
		assertEquals(9, aote.inputs().size());
		assertEquals("STICK", aote.inputs().get(7).id());

		Recipe forge = c.recipes("DIVAN_HELMET").getFirst();
		assertEquals("23h", forge.extra());

		Recipe drop = c.recipes("ENCHANTED_DIAMOND").stream().filter(r -> r.type() == Type.DROPS).findFirst().orElseThrow();
		assertEquals("1%", drop.outputs().getFirst().chance());
		assertEquals("§fLapis Zombie", drop.extra());

		Recipe kat = c.recipes("ARMADILLO;1").getFirst();
		assertEquals(Type.KAT, kat.type());
		assertEquals(List.of("ARMADILLO;0", NeuData.COINS), kat.inputs().stream().map(NeuData.Stack::id).toList());
		assertEquals("3h", kat.extra());

		Recipe shop = c.recipes("ENDER_EYE").getFirst();
		assertEquals(Type.NPC_SHOP, shop.type());
		assertEquals("ADVENTURER_NPC", shop.extra());
	}

	@Test
	void recipesListCraftingFirst() {
		List<Recipe> r = codex().recipes("ENCHANTED_DIAMOND");
		assertEquals(List.of(Type.CRAFTING, Type.DROPS), r.stream().map(Recipe::type).toList());
	}

	@Test
	void usesSkipMobSources() {
		Codex c = codex();
		assertEquals(List.of("ASPECT_OF_THE_END"), c.uses("ENCHANTED_EYE_OF_ENDER").stream().map(r -> r.output().id()).toList());
		assertTrue(c.uses("LAPIS_ZOMBIE_MONSTER").isEmpty());
		assertEquals(List.of(Type.FORGE, Type.NPC_SHOP), c.uses("ENCHANTED_DIAMOND").stream().map(Recipe::type).toList());
	}

	@Test
	void searchesNamesLoreAndKinds() {
		Codex c = codex();
		assertEquals(List.of("ASPECT_OF_THE_END"), c.search("aspect end", Kind.ALL));
		assertEquals(List.of("ASPECT_OF_THE_END"), c.search("#transmission", Kind.ALL));
		assertEquals(List.of("ENCHANTED_EYE_OF_ENDER", "ENCHANTED_DIAMOND"), c.search("enchanted", Kind.ALL));
		assertEquals(List.of("DIVAN_HELMET"), c.search("", Kind.ARMOR));
		assertEquals(List.of("ASPECT_OF_THE_END"), c.search("", Kind.WEAPON));
		assertEquals(List.of("ARMADILLO;1"), c.search("", Kind.PET));
		assertTrue(c.search("zombie", Kind.ALL).isEmpty(), "mobs are sources, not listed");
		assertTrue(c.search("adventurer", Kind.ALL).isEmpty(), "NPCs are sources, not listed");
	}

	@Test
	void typeDropsRarity() {
		assertEquals("DUNGEON SWORD", Codex.typeOf("VERY SPECIAL DUNGEON SWORD"));
		assertEquals("SWORD", Codex.typeOf("SPECIAL SWORD"));
		assertEquals("CHESTPLATE", Codex.typeOf("LEGENDARY CHESTPLATE"));
		assertEquals("", Codex.typeOf("UNCOMMON"));
	}

	@Test
	void plansUseWhatYouOwnBeforeBreakingItDown() {
		Codex c = codex();
		Map<String, Long> owned = Map.of("ENCHANTED_EYE_OF_ENDER", 10L, "ENDER_EYE", 100L);
		Codex.Plan plan = c.plan(c.recipes("ASPECT_OF_THE_END").getFirst(), id -> owned.getOrDefault(id, 0L));
		assertEquals(List.of(new Codex.Need("ENCHANTED_EYE_OF_ENDER", 32, 10), new Codex.Need("STICK", 1, 0)), plan.direct());
		assertEquals(List.of(new Codex.Need("ENDER_EYE", 704, 100), new Codex.Need("STICK", 1, 0)), plan.raw());
		assertFalse(plan.complete());
	}

	@Test
	void plansDoNotFollowUnpackRecipes() {
		Codex c = codex();
		Codex.Plan plan = c.plan(c.recipes("DIVAN_HELMET").getFirst(), id -> id.equals("DIVAN_FRAGMENT") ? 5 : 0);
		assertEquals(List.of(new Codex.Need("DIVAN_FRAGMENT", 5, 5), new Codex.Need("DIAMOND", 320, 0)), plan.raw());
		assertEquals("ENCHANTED_DIAMOND", c.idByName("enchanted diamond"));
		assertTrue(c.plan(c.recipes("DIVAN_HELMET").getFirst(), id -> 1000).complete());
	}

	@Test
	void plansBreakOwnedBlocksIntoWhatIsNeeded() {
		Codex c = codex();
		Recipe helmet = c.recipes("DIVAN_HELMET").getFirst();
		Map<String, Long> owned = Map.of("DIAMOND", 5L, "DIAMOND_BLOCK", 20L);
		assertEquals(new Codex.Need("DIAMOND", 320, 185), c.plan(helmet, id -> owned.getOrDefault(id, 0L)).raw().get(1));
		Map<String, Long> plenty = Map.of("DIAMOND", 5L, "DIAMOND_BLOCK", 40L);
		assertEquals(new Codex.Need("DIAMOND", 320, 320), c.plan(helmet, id -> plenty.getOrDefault(id, 0L)).raw().get(1));
		Codex.Node diamonds = c.tree(helmet, id -> owned.getOrDefault(id, 0L)).get(1).children().getFirst();
		assertEquals(185, diamonds.have());
	}

	@Test
	void plansScaleWithTheAmountAndListSubcraftsInOrder() {
		Codex c = codex();
		Map<String, Long> owned = Map.of("ENCHANTED_EYE_OF_ENDER", 10L, "ENDER_EYE", 100L);
		Recipe aote = c.recipes("ASPECT_OF_THE_END").getFirst();
		Codex.Plan one = c.plan(aote, id -> owned.getOrDefault(id, 0L));
		assertEquals(List.of(new Codex.Step("ENCHANTED_EYE_OF_ENDER", 22, 22, List.of(new Codex.Need("ENDER_EYE", 704, 100)))), one.steps());
		Codex.Plan two = c.plan(aote, Codex.times(aote, 2), id -> owned.getOrDefault(id, 0L));
		assertEquals(new Codex.Need("ENCHANTED_EYE_OF_ENDER", 64, 10), two.direct().getFirst());
		assertEquals(new Codex.Need("ENDER_EYE", 1728, 100), two.raw().getFirst());
		assertEquals(54, two.steps().getFirst().make());
		assertEquals(2, c.tree(aote, 2, id -> 0).get(1).need());

		Recipe helmet = c.recipes("DIVAN_HELMET").getFirst();
		Codex.Step diamonds = c.plan(helmet, id -> 0).steps().getFirst();
		assertEquals(new Codex.Step("ENCHANTED_DIAMOND", 2, 2, List.of(new Codex.Need("DIAMOND", 320, 0))), diamonds);
	}

	@Test
	void findsTheShopkeeperFromWhatTheShopSells() {
		Codex c = codex();
		assertEquals("ADVENTURER_NPC", c.shopkeeper(List.of("ENDER_EYE", "DIVAN_HELMET", "STICK")));
		assertNull(c.shopkeeper(List.of("STICK")));
	}

	@Test
	void totalsAddUpResourcesSharedBetweenPins() {
		Codex c = codex();
		Recipe forge = c.recipes("DIVAN_HELMET").getFirst();
		Recipe shop = c.recipes("DIVAN_HELMET").stream().filter(r -> r.type() == Type.NPC_SHOP).findFirst().orElseThrow();
		Recipe aote = c.recipes("ASPECT_OF_THE_END").getFirst();
		List<Codex.Need> total = c.total(List.of(forge, shop, aote), List.of(1L, 1L, 1L), id -> id.equals("DIAMOND") ? 400 : 0);
		assertEquals(List.of(new Codex.Need("DIAMOND", 640, 400)), total);
	}

	@Test
	void shopRecipesPlanAndPinLikeCrafts() {
		Codex c = codex();
		Recipe shop = c.recipes("DIVAN_HELMET").stream().filter(r -> r.type() == Type.NPC_SHOP).findFirst().orElseThrow();
		Map<String, Long> owned = Map.of(NeuData.COINS, 1200L, "ENCHANTED_DIAMOND", 1L, "DIAMOND", 60L);
		Codex.Plan plan = c.plan(shop, id -> owned.getOrDefault(id, 0L));
		assertEquals(List.of(new Codex.Need("ENCHANTED_DIAMOND", 2, 1), new Codex.Need(NeuData.COINS, 5000, 1200)), plan.direct());
		assertEquals(List.of(new Codex.Need("DIAMOND", 160, 60), new Codex.Need(NeuData.COINS, 5000, 1200)), plan.raw());
		String key = c.pinKey(shop);
		assertEquals("DIVAN_HELMET|NPC_SHOP|0", key);
		assertEquals(shop, c.pinned(key));
		assertEquals(Type.FORGE, c.pinned("DIVAN_HELMET").type(), "a bare id still means the crafting or forge recipe");
	}

	@Test
	void treesBreakDownWhatIsStillToMake() {
		Codex c = codex();
		Map<String, Long> owned = Map.of("ENCHANTED_EYE_OF_ENDER", 10L, "ENDER_EYE", 100L);
		List<Codex.Node> tree = c.tree(c.recipes("ASPECT_OF_THE_END").getFirst(), id -> owned.getOrDefault(id, 0L));
		Codex.Node eyes = tree.getFirst();
		assertEquals(new Codex.Node("ENCHANTED_EYE_OF_ENDER", 32, 10, 32, 1, false,
				List.of(new Codex.Node("ENDER_EYE", 704, 100, 32, 22, false, List.of()))), eyes);
		assertEquals("STICK", tree.get(1).id());

		Codex.Node diamonds = c.tree(c.recipes("DIVAN_HELMET").getFirst(), id -> 1000).get(1);
		assertTrue(diamonds.done());
		assertEquals(new Codex.Node("DIAMOND", 320, 320, 160, 2, true, List.of()), diamonds.children().getFirst());
	}

	@Test
	void choosesTheCheaperOfBuyingOrCrafting() {
		Codex c = codex();
		Map<String, Long> owned = Map.of("ENCHANTED_EYE_OF_ENDER", 10L, "ENDER_EYE", 100L);
		List<Codex.Node> tree = c.tree(c.recipes("ASPECT_OF_THE_END").getFirst(), id -> owned.getOrDefault(id, 0L));
		Map<String, Double> prices = Map.of("ENCHANTED_EYE_OF_ENDER", 1000.0, "ENDER_EYE", 10.0, "STICK", 5.0);
		Codex.Choice eyes = Codex.choice(tree.getFirst(), id -> prices.getOrDefault(id, 0.0));
		assertEquals(new Codex.Choice(22_000, 6_040), eyes);
		assertTrue(eyes.craftCheaper());
		assertEquals(6_045, Codex.finish(tree, id -> prices.getOrDefault(id, 0.0)));

		Map<String, Double> noEyes = Map.of("ENCHANTED_EYE_OF_ENDER", 1000.0, "STICK", 5.0);
		assertEquals(22_000, Codex.choice(tree.getFirst(), id -> noEyes.getOrDefault(id, 0.0)).best());
		assertEquals(Codex.Choice.UNKNOWN, Codex.finish(tree, id -> id.equals("STICK") ? 0 : 1));
		assertEquals(new Codex.Choice(0, 0), Codex.choice(c.tree(c.recipes("DIVAN_HELMET").getFirst(), id -> 1000).get(1), id -> 1));
	}

	@Test
	void searchFiltersByRarityAndFavorites() {
		Codex c = codex();
		assertEquals(List.of("ASPECT_OF_THE_END"), c.search("@rare", Kind.ALL));
		assertTrue(c.search("@u", Kind.ALL).containsAll(List.of("ENCHANTED_EYE_OF_ENDER", "ENCHANTED_DIAMOND")));
		assertFalse(c.search("@u", Kind.ALL).contains("ENDER_EYE"));
		assertEquals(List.of("ENCHANTED_DIAMOND"), c.search("diamond @unc", Kind.ALL));
		assertEquals(List.of("DIAMOND"), c.search("", Kind.ALL, java.util.Set.of("DIAMOND")));
		assertEquals("LEGENDARY", Codex.rarity(c.item("DIVAN_HELMET")));
	}

	@Test
	void listsEachPetOnceAtItsHighestRarity() {
		Map<String, Item> items = new LinkedHashMap<>();
		for (String id : List.of("BEE;2", "BEE;4", "BEE;3", "STICK")) {
			String nbt = id.contains(";") ? "{ExtraAttributes:{petInfo:\"{}\"}}" : "";
			items.put(id, new Item(id, "minecraft:stick", 0, id, List.of(), nbt, "", "", null));
		}
		Codex codex = new Codex(items, List.of());
		assertEquals(List.of("BEE;4", "STICK"), codex.search("", Kind.ALL));
		assertTrue(codex.item("BEE;2") != null);
	}

	@Test
	void npcsHaveTheirOwnTabAndListWhatTheySell() {
		Map<String, Item> items = new LinkedHashMap<>();
		items.put("SAUL_NPC", new Item("SAUL_NPC", "minecraft:player_head", 0, "§9Saul (NPC)", List.of(), "", "", "", null));
		items.put("STICK", new Item("STICK", "minecraft:stick", 0, "Stick", List.of(), "", "", "", null));
		Recipe sale = new Recipe(Type.NPC_SHOP, List.of(new Stack(NeuData.COINS, 5)), List.of(new Stack("STICK", 1)), "SAUL_NPC", List.of());
		Codex codex = new Codex(items, List.of(sale));
		assertEquals(List.of("STICK"), codex.search("", Kind.ALL));
		assertEquals(List.of("SAUL_NPC"), codex.search("saul", Kind.NPC));
		assertEquals(List.of(sale), codex.offers("SAUL_NPC"));
		assertEquals("Saul", Codex.npcName(items.get("SAUL_NPC")));
		assertNull(codex.idByName("Saul (NPC)"));
	}

	@Test
	void readsWhereNpcsStand() {
		Map<String, Item> items = new LinkedHashMap<>();
		NeuData.read(JsonParser.parseString("{\"internalname\":\"SAUL_NPC\",\"displayname\":\"§9Saul (NPC)\",\"x\":-55,\"y\":119.5,\"z\":-4,\"island\":\"dungeon_hub\"}").getAsJsonObject(), items, new ArrayList<>());
		assertEquals(new NeuData.Location("dungeon_hub", -55, 119, -4), items.get("SAUL_NPC").location());
	}

	@Test
	void damageIdsMapBetweenHypixelAndNeu() {
		assertEquals("INK_SACK-4", NeuData.neuId("INK_SACK:4"));
		assertEquals("INK_SACK:4", NeuData.hypixelId("INK_SACK-4"));
		assertEquals("ENCHANTED_LAPIS_LAZULI", NeuData.hypixelId("ENCHANTED_LAPIS_LAZULI"));
		assertEquals("PET_SKIN_RAT_RAT-STRONAUT", NeuData.hypixelId("PET_SKIN_RAT_RAT-STRONAUT"));
	}
}
