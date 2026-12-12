package br.com.crowrvo.loki.heart.domain;

import br.com.crowrvo.loki.shared.skyblock.domain.MenuSlot;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record HeartPage(HeartKind kind, List<Tier> tiers, List<Perk> perks, List<Currency> currencies,
		List<Control> controls, boolean scrollUp, boolean scrollDown) {
	public static final int COLUMNS = 7, ROWS = 5;

	public record Tier(int number, int row, String item, String name, List<String> lore) {
		public boolean unlocked() {
			return item.startsWith("lime") || lore.stream().anyMatch(l -> TabWidgets.strip(l).equals("UNLOCKED"));
		}
	}

	public enum State { LOCKED, UPGRADABLE, MAXED }

	public record Perk(int tier, int col, String item, String name, List<String> lore) {
		private static final Pattern LEVEL = Pattern.compile("^Level (\\d+)(?:/(\\d+))?");

		public String plainName() {
			return TabWidgets.strip(name).strip();
		}

		private boolean has(String plain) {
			return lore.stream().anyMatch(l -> TabWidgets.strip(l).strip().equals(plain));
		}

		private boolean contains(String text) {
			return lore.stream().anyMatch(l -> TabWidgets.strip(l).contains(text));
		}

		public boolean upgradeShown() {
			return contains("=====[");
		}

		public boolean toggleable() {
			return has("ENABLED") || has("DISABLED");
		}

		public boolean disabled() {
			return has("DISABLED");
		}

		public boolean ability() {
			return lore.stream().anyMatch(l -> TabWidgets.strip(l).matches("^\\w+ Ability: .*"));
		}

		public boolean selected() {
			return has("SELECTED");
		}

		public boolean core() {
			String n = plainName();
			return n.equals("Core of the Mountain") || n.equals("Center of the Forest");
		}

		public boolean unlocked() {
			if (upgradeShown() || toggleable() || selected()) return true;
			return switch (item) {
				case "emerald", "diamond", "emerald_block", "oak_log" -> true;
				case "coal", "coal_block" -> false;
				default -> !name.startsWith("§c") && (name.startsWith("§a") || name.startsWith("§e"));
			};
		}

		public int[] level() {
			for (String l : lore) {
				Matcher m = LEVEL.matcher(TabWidgets.strip(l));
				if (m.find()) {
					int level = Integer.parseInt(m.group(1));
					return new int[] {level, m.group(2) != null ? Integer.parseInt(m.group(2)) : level};
				}
			}
			return unlocked() ? new int[] {1, 1} : new int[] {0, 1};
		}

		public State state() {
			if (!unlocked()) return State.LOCKED;
			int[] lv = level();
			return upgradeShown() || lv[0] < lv[1] ? State.UPGRADABLE : State.MAXED;
		}

		public boolean affordable() {
			if (contains("don't have enough") || contains("Requires ")) return false;
			return state() == State.LOCKED ? contains("Cost") : upgradeShown();
		}

		public char costColor() {
			for (int i = 0; i < lore.size() - 1; i++) {
				if (TabWidgets.strip(lore.get(i)).strip().equals("Cost")) {
					String next = lore.get(i + 1);
					return next.length() > 1 && next.charAt(0) == '§' ? next.charAt(1) : '7';
				}
			}
			return '7';
		}
	}

	public record Currency(String label, char color, String amount) {}

	public record Control(int slot, String item, String name, List<String> lore) {}

	private static final Pattern TIER = Pattern.compile("Tier (\\d+)");
	private static final Pattern BALANCE = Pattern.compile("^§7([A-Z][A-Za-z ]+): (?:§r)?§(.)([\\d,.]+[kKmM]?)$");

	public static HeartPage parse(HeartKind kind, List<MenuSlot> slots) {
		MenuSlot[] grid = new MenuSlot[54];
		for (MenuSlot s : slots) if (s.slot() >= 0 && s.slot() < 54) grid[s.slot()] = s;
		List<Tier> tiers = new ArrayList<>();
		List<Perk> perks = new ArrayList<>();
		for (int row = 0; row < ROWS; row++) {
			MenuSlot pane = grid[row * 9];
			if (pane == null) continue;
			Matcher m = TIER.matcher(TabWidgets.strip(pane.name()));
			if (!m.find()) continue;
			int tier = Integer.parseInt(m.group(1));
			tiers.add(new Tier(tier, row, pane.item(), pane.name(), pane.lore()));
			for (int col = 1; col <= COLUMNS; col++) {
				MenuSlot s = grid[row * 9 + col];
				if (s == null || s.item().endsWith("stained_glass_pane") || TabWidgets.strip(s.name()).isBlank()) continue;
				perks.add(new Perk(tier, col, s.item(), s.name(), s.lore()));
			}
		}
		List<Currency> currencies = new ArrayList<>();
		List<Control> controls = new ArrayList<>();
		for (int slot = 45; slot < 53; slot++) {
			MenuSlot s = grid[slot];
			if (s == null || s.item().endsWith("stained_glass_pane")) continue;
			if (s.item().equals("player_head") && TabWidgets.strip(s.name()).strip().equals(kind.title())) {
				for (String l : s.lore()) {
					Matcher b = BALANCE.matcher(l);
					if (b.find()) currencies.add(new Currency(b.group(1), b.group(2).charAt(0), b.group(3)));
				}
			} else controls.add(new Control(s.slot(), s.item(), s.name(), s.lore()));
		}
		return new HeartPage(kind, tiers, perks, currencies, controls, isArrow(grid[8]), isArrow(grid[53]));
	}

	private static boolean isArrow(MenuSlot s) {
		return s != null && s.item().equals("arrow");
	}

	public int rowOf(int tier) {
		for (Tier t : tiers) if (t.number == tier) return t.row;
		return -1;
	}
}
