package br.com.crowrvo.loki.lock.domain;

import br.com.crowrvo.loki.lock.domain.ItemLocks.Click;
import br.com.crowrvo.loki.lock.domain.ItemLocks.Menu;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemLocksTest {
	@Test
	void locksByUuidOrBySlotWhenTheItemHasNone() {
		ItemLocks l = new ItemLocks();
		assertTrue(l.toggle("abc", 3));
		assertTrue(l.locked("abc", 7));
		assertFalse(l.locked(null, 3));
		assertTrue(l.toggle(null, 3));
		assertTrue(l.locked(null, 3));
		assertFalse(l.toggle("abc", 0));
		assertFalse(l.locked("abc", 0));
		assertFalse(l.toggle(null, -1));
	}

	@Test
	void recognisesShopsSalvageAndTrades() {
		assertEquals(Menu.SHOP, ItemLocks.menu("Adventurer", List.of("Sell Item", "Arrow"), List.of()));
		assertEquals(Menu.SHOP, ItemLocks.menu("Farm Merchant", List.of(), List.of("Click items in your inventory to sell them to this Shop!")));
		assertEquals(Menu.SALVAGE, ItemLocks.menu("Salvage Items", List.of(), List.of()));
		assertEquals(Menu.TRADE, ItemLocks.menu("You                  Technoblade", List.of(), List.of()));
		assertEquals(Menu.OTHER, ItemLocks.menu("Ender Chest (1/9)", List.of("Next Page"), List.of()));
	}

	@Test
	void blocksOnlyWhatWouldLoseTheItem() {
		assertTrue(ItemLocks.blocks(Menu.OTHER, Click.THROW, true, true, false));
		assertTrue(ItemLocks.blocks(Menu.OTHER, Click.OUTSIDE, false, false, true));
		assertFalse(ItemLocks.blocks(Menu.OTHER, Click.PICKUP, true, true, false));
		assertFalse(ItemLocks.blocks(Menu.OTHER, Click.QUICK_MOVE, true, true, false));
		assertTrue(ItemLocks.blocks(Menu.SHOP, Click.PICKUP, true, true, false));
		assertTrue(ItemLocks.blocks(Menu.SALVAGE, Click.QUICK_MOVE, true, true, false));
		assertTrue(ItemLocks.blocks(Menu.TRADE, Click.PICKUP, false, false, true));
		assertFalse(ItemLocks.blocks(Menu.SHOP, Click.PICKUP, false, false, false));
		assertFalse(ItemLocks.blocks(Menu.SHOP, Click.PICKUP, true, false, false));
	}
}
