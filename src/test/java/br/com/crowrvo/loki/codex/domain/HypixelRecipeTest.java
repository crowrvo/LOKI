package br.com.crowrvo.loki.codex.domain;

import br.com.crowrvo.loki.codex.domain.HypixelRecipe.Cell;
import br.com.crowrvo.loki.codex.domain.NeuData.Recipe;
import br.com.crowrvo.loki.codex.domain.NeuData.Stack;
import br.com.crowrvo.loki.codex.domain.NeuData.Type;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class HypixelRecipeTest {
	private static Map<Integer, Cell> smeltingTalisman() {
		Map<Integer, Cell> slots = new HashMap<>();
		for (int s : new int[] {10, 11, 12, 19, 21, 28, 29, 30}) slots.put(s, new Cell("COAL", 4, "§fCoal"));
		slots.put(0, new Cell(null, 1, ""));
		slots.put(23, new Cell(null, 1, "§aCrafting Table"));
		slots.put(25, new Cell("SMELTING_TALISMAN", 1, "§fSmelting Talisman"));
		slots.put(32, new Cell(null, 1, "§aSupercraft"));
		return slots;
	}

	@Test
	void readsTheCraftingGridOfARecipeMenu() {
		Recipe r = HypixelRecipe.read(smeltingTalisman());
		assertEquals(Type.CRAFTING, r.type());
		assertEquals(new Stack("SMELTING_TALISMAN", 1), r.output());
		assertEquals(new Stack("COAL", 4), r.inputs().get(0));
		assertNull(r.inputs().get(4), "the middle of the grid is empty");
		assertEquals(r, HypixelRecipe.fromJson("SMELTING_TALISMAN", HypixelRecipe.toJson(r)));
	}

	@Test
	void ignoresOtherMenus() {
		Map<Integer, Cell> slots = smeltingTalisman();
		slots.put(23, new Cell(null, 1, "§aSomething else"));
		assertNull(HypixelRecipe.read(slots));
		slots = smeltingTalisman();
		slots.remove(25);
		assertNull(HypixelRecipe.read(slots));
		Map<Integer, Cell> empty = new HashMap<>();
		empty.put(23, new Cell(null, 1, "§aCrafting Table"));
		empty.put(25, new Cell("X", 1, "X"));
		assertNull(HypixelRecipe.read(empty));
	}

	@Test
	void readsShopCostsFromTheLore() {
		Map<String, String> ids = Map.of("Reassembled Golemheart", "GOLEMHEART", "Iron Ingot", "IRON_INGOT");
		var lore = java.util.List.of("Pet", "", "Cost", "Reassembled Golemheart", "Iron Ingot x64", "1,500 Coins", "", "Click to trade!");
		assertEquals(java.util.List.of(new Stack("GOLEMHEART", 1), new Stack("IRON_INGOT", 64), new Stack(NeuData.COINS, 1500)),
				HypixelRecipe.shopCost(lore, ids::get));
		assertNull(HypixelRecipe.shopCost(java.util.List.of("Cost", "Unknown Thing"), ids::get));
		assertNull(HypixelRecipe.shopCost(java.util.List.of("Click to trade!"), ids::get));
	}
}
