package br.com.crowrvo.loki.lock.domain;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public final class ItemLocks {
	public enum Menu {OTHER, SHOP, SALVAGE, TRADE}

	public enum Click {PICKUP, QUICK_MOVE, SWAP, THROW, OUTSIDE, OTHER}

	public final Set<String> uuids = new TreeSet<>();
	public final Set<Integer> slots = new TreeSet<>();

	public boolean locked(String uuid, int inventorySlot) {
		return uuid != null ? uuids.contains(uuid) : inventorySlot >= 0 && slots.contains(inventorySlot);
	}

	public boolean toggle(String uuid, int inventorySlot) {
		if (uuid != null) return flip(uuids, uuid);
		if (inventorySlot < 0) return false;
		return flip(slots, inventorySlot);
	}

	private static <T> boolean flip(Set<T> set, T value) {
		if (set.remove(value)) return false;
		set.add(value);
		return true;
	}

	public static Menu menu(String title, List<String> itemNames, List<String> lore) {
		String t = title == null ? "" : title.strip();
		if (t.contains("Salvage")) return Menu.SALVAGE;
		if (t.startsWith("You ") && t.length() > 8 && t.substring(3, 8).isBlank()) return Menu.TRADE;
		if (itemNames.stream().anyMatch(n -> n.equals("Sell Item"))) return Menu.SHOP;
		if (lore.stream().anyMatch(l -> l.contains("Click items in your inventory to sell"))) return Menu.SHOP;
		return Menu.OTHER;
	}

	public static boolean blocks(Menu menu, Click click, boolean fromInventory, boolean lockedHere, boolean lockedCarried) {
		if (lockedCarried && (click == Click.OUTSIDE || click == Click.PICKUP && !fromInventory && menu != Menu.OTHER)) return true;
		if (!lockedHere) return false;
		if (click == Click.THROW) return true;
		return menu != Menu.OTHER && fromInventory && (click == Click.PICKUP || click == Click.QUICK_MOVE || click == Click.SWAP);
	}
}
