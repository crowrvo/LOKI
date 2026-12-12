package br.com.crowrvo.loki.heart.domain;

import br.com.crowrvo.loki.heart.domain.HeartPage.Perk;
import br.com.crowrvo.loki.shared.skyblock.domain.MenuSlot;
import br.com.crowrvo.loki.heart.domain.HeartPage.State;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HeartPageTest {
	static List<MenuSlot> recorded(String name) {
		var in = HeartPageTest.class.getResourceAsStream("/heart/" + name + ".json");
		JsonObject menu = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		List<MenuSlot> slots = new ArrayList<>();
		for (JsonElement e : menu.getAsJsonArray("slots")) {
			JsonObject o = e.getAsJsonObject();
			List<String> lore = new ArrayList<>();
			if (o.has("lore")) o.getAsJsonArray("lore").forEach(l -> lore.add(l.getAsString()));
			slots.add(new MenuSlot(o.get("slot").getAsInt(), o.get("item").getAsString(), o.get("name").getAsString(), lore));
		}
		return slots;
	}

	static Perk perk(HeartPage page, String name) {
		return page.perks().stream().filter(p -> p.plainName().equals(name)).findFirst().orElseThrow();
	}

	@Test
	void mountainPage() {
		HeartPage page = HeartPage.parse(HeartKind.MOUNTAIN, recorded("mountain"));
		assertEquals(List.of(9, 8, 7, 6, 5), page.tiers().stream().map(HeartPage.Tier::number).toList());
		assertEquals(0, page.rowOf(9));
		assertEquals(4, page.rowOf(5));
		assertTrue(page.tiers().stream().allMatch(HeartPage.Tier::unlocked));
		assertTrue(page.scrollUp());
		assertTrue(page.scrollDown());

		Perk metalHead = perk(page, "Metal Head");
		assertEquals(State.LOCKED, metalHead.state());
		assertFalse(metalHead.affordable());
		assertEquals(9, metalHead.tier());
		assertEquals(2, metalHead.col());

		Perk rags = perk(page, "Rags to Riches");
		assertEquals(State.UPGRADABLE, rags.state());
		assertArrayEquals(new int[] {4, 50}, rags.level());
		assertTrue(rags.affordable());
		assertEquals('b', rags.costColor());

		assertEquals(State.MAXED, perk(page, "Miner's Blessing").state());
		assertEquals(State.MAXED, perk(page, "Speedy Mineman").state());
		assertEquals(State.UPGRADABLE, perk(page, "Steady Hand").state());

		Perk core = perk(page, "Core of the Mountain");
		assertTrue(core.core());
		assertEquals(State.UPGRADABLE, core.state());
		assertFalse(core.affordable());

		Perk tunnel = perk(page, "Tunnel Vision");
		assertTrue(tunnel.ability());
		assertEquals(State.LOCKED, tunnel.state());
		assertFalse(tunnel.affordable());

		assertEquals(List.of("Token of the Mountain", "Mithril Powder", "Gemstone Powder", "Glacite Powder"),
				page.currencies().stream().map(HeartPage.Currency::label).toList());
		assertEquals("153,393", page.currencies().get(1).amount());
		assertEquals('2', page.currencies().get(1).color());
		assertEquals(List.of(45, 47, 48, 50, 51, 52), page.controls().stream().map(HeartPage.Control::slot).toList());
	}

	@Test
	void forestPage() {
		HeartPage page = HeartPage.parse(HeartKind.FOREST, recorded("forest"));
		assertEquals(List.of(5, 4, 3, 2, 1), page.tiers().stream().map(HeartPage.Tier::number).toList());
		assertFalse(page.scrollDown());
		assertEquals(State.MAXED, perk(page, "Tree Whisperer").state());
		assertEquals(State.UPGRADABLE, perk(page, "Center of the Forest").state());
		assertTrue(perk(page, "Center of the Forest").core());
		assertEquals(State.LOCKED, perk(page, "Precision Cutting").state());
		assertTrue(perk(page, "Damage Boost").ability());
		assertEquals(State.UPGRADABLE, perk(page, "Sweep").state());
		assertEquals(List.of("Tokens of the Forest", "Forest Whispers", "Desert Whispers"),
				page.currencies().stream().map(HeartPage.Currency::label).toList());
	}

	@Test
	void treeMergesPagesAndPersists() {
		HeartTree tree = new HeartTree(HeartKind.MOUNTAIN);
		assertTrue(tree.merge(HeartPage.parse(HeartKind.MOUNTAIN, recorded("mountain"))));
		assertFalse(tree.merge(HeartPage.parse(HeartKind.MOUNTAIN, recorded("mountain"))));
		assertEquals(10, tree.height());
		assertFalse(tree.topKnown());
		assertEquals("Core of the Mountain", tree.perk(5, 4).plainName());
		assertTrue(tree.links().stream().anyMatch(l -> l[0].plainName().equals("Miner's Blessing") && l[1].plainName().equals("No Stone Unturned")));
		assertTrue(tree.links().stream().anyMatch(l -> l[0].plainName().equals("Speedy Mineman") && l[1].plainName().equals("No Stone Unturned")));

		HeartTree back = HeartTree.fromJson(HeartKind.MOUNTAIN, tree.toJson());
		assertEquals(tree.perks(), back.perks());
		assertEquals(tree.currencies(), back.currencies());
		assertEquals(tree.links().size(), back.links().size());
	}

	@Test
	void lowerPageWithoutArrowIsNotTheTop() {
		HeartTree tree = new HeartTree(HeartKind.MOUNTAIN);
		HeartPage upper = HeartPage.parse(HeartKind.MOUNTAIN, recorded("mountain"));
		tree.merge(upper);
		var tier1 = new HeartPage.Tier(1, 4, "lime_stained_glass_pane", "§aTier 1", List.of());
		tree.merge(new HeartPage(HeartKind.MOUNTAIN, List.of(tier1), List.of(), upper.currencies(), upper.controls(), false, true));
		assertFalse(tree.topKnown());
		assertEquals(10, tree.height());
	}

	@Test
	void nodeSizesMatchSprites() throws Exception {
		for (var e : HeartNodes.SIZES.entrySet()) {
			try (var in = getClass().getResourceAsStream("/assets/loki/textures/gui/sprites/heart/" + e.getKey() + ".png")) {
				assertNotNull(in, e.getKey());
				var img = javax.imageio.ImageIO.read(in);
				assertArrayEquals(new int[] {img.getWidth(), img.getHeight()}, e.getValue(), e.getKey());
			}
		}
	}
}
