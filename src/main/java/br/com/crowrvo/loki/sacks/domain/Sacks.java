package br.com.crowrvo.loki.sacks.domain;

import br.com.crowrvo.loki.shared.skyblock.domain.MenuSlot;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Sacks {
	private static final Pattern STORED = Pattern.compile("^Stored: ([\\d,]+)(?:/([\\d,.]+[kKmMbB]?))?");
	private static final Pattern GEM_TIER = Pattern.compile("^(Rough|Flawed|Fine|Flawless|Perfect): ([\\d,]+)");
	private static final Pattern CAPACITY = Pattern.compile("^Capacity: ([\\d,]+)");
	private static final Pattern SIZE = Pattern.compile("^(small|medium|large) ");

	public enum Group {
		COMBAT("Combat", "combat", "slayer", "dragon", "nether"),
		FARMING("Farming", "agronomy", "garden", "husbandry", "mutation", "vinyl"),
		MINING("Mining", "mining", "gemstone", "dwarven", "crystal hollows", "glacite"),
		FORAGING("Foraging", "foraging"),
		FISHING("Fishing", "fishing", "trophy", "bait"),
		OTHER("Other");

		public final String label;
		private final String[] words;

		Group(String label, String... words) {
			this.label = label;
			this.words = words;
		}

		public static Group of(String name) {
			String n = name.toLowerCase(Locale.ROOT);
			for (Group g : values())
				for (String w : g.words) if (n.contains(w)) return g;
			return OTHER;
		}
	}

	public record Nav(Integer previous, Integer next, Integer back, Integer close, Integer pickupAll, Integer insert) {}

	public record Tier(String name, long count) {}

	public record Filter(int slot, List<String> options, int current) {
		public int step(int target) {
			int n = options.size();
			if (n == 0 || target == current) return 0;
			int forward = Math.floorMod(target - current, n);
			return forward <= n - forward ? 1 : -1;
		}
	}

	public record Entry(int slot, String name, long stored, long capacity, List<Tier> tiers) {
		public boolean empty() {
			return stored == 0;
		}

		public float fill() {
			return capacity <= 0 ? 0 : Math.min(1f, (float) stored / capacity);
		}
	}

	public record Sack(String title, List<Entry> entries, Nav nav, Filter filter) {
		public long total() {
			return entries.stream().mapToLong(Entry::stored).sum();
		}

		public long filled() {
			return entries.stream().filter(e -> !e.empty()).count();
		}
	}

	public record Owned(List<Integer> slots, String name, Group group, long capacity) {
		public int count() {
			return slots.size();
		}
	}

	public record Rack(List<Owned> sacks, Nav nav) {
		public Map<Group, List<Owned>> groups() {
			Map<Group, List<Owned>> out = new LinkedHashMap<>();
			for (Group g : Group.values()) {
				List<Owned> list = sacks.stream().filter(s -> s.group() == g).toList();
				if (!list.isEmpty()) out.put(g, list);
			}
			return out;
		}
	}

	public enum Sort {
		AMOUNT, VALUE, NAME;

		public Comparator<Entry> order(Map<Integer, Double> value) {
			return switch (this) {
				case AMOUNT -> Comparator.comparingLong(Entry::stored).reversed();
				case VALUE -> Comparator.comparingDouble((Entry e) -> value.getOrDefault(e.slot(), 0.0)).reversed();
				case NAME -> Comparator.comparing(e -> TabWidgets.strip(e.name()));
			};
		}
	}

	public static Sack sack(String title, List<MenuSlot> slots) {
		if (!title.endsWith("Sack") || title.equals("Sack of Sacks")) return null;
		List<Entry> entries = new ArrayList<>();
		for (MenuSlot s : slots) {
			Entry e = entry(s);
			if (e != null) entries.add(e);
		}
		return entries.isEmpty() ? null : new Sack(title, entries, nav(slots), filter(slots));
	}

	static Entry entry(MenuSlot s) {
		long stored = -1, capacity = 0;
		List<Tier> tiers = new ArrayList<>();
		for (String line : s.lore()) {
			String plain = TabWidgets.strip(line).strip();
			Matcher m = STORED.matcher(plain);
			if (m.find()) {
				stored = number(m.group(1));
				if (m.group(2) != null) capacity = abbreviated(m.group(2));
			}
			Matcher g = GEM_TIER.matcher(plain);
			if (g.find()) tiers.add(new Tier(g.group(1), number(g.group(2))));
		}
		if (!tiers.isEmpty() && stored < 0) stored = tiers.stream().mapToLong(Tier::count).sum();
		return stored < 0 ? null : new Entry(s.slot(), s.name(), stored, capacity, List.copyOf(tiers));
	}

	public static Rack rack(String title, List<MenuSlot> slots) {
		if (!title.equals("Sack of Sacks")) return null;
		Map<String, Owned> byName = new LinkedHashMap<>();
		for (MenuSlot s : slots) {
			if (s.lore().stream().noneMatch(l -> TabWidgets.strip(l).contains("Right Click to open"))) continue;
			String name = TabWidgets.strip(s.name()).strip();
			long capacity = 0;
			for (String line : s.lore()) {
				Matcher m = CAPACITY.matcher(TabWidgets.strip(line).strip());
				if (m.find()) capacity = number(m.group(1));
			}
			Owned before = byName.get(name);
			List<Integer> at = new ArrayList<>(before == null ? List.of() : before.slots());
			at.add(s.slot());
			byName.put(name, new Owned(List.copyOf(at), s.name(), Group.of(name), capacity + (before == null ? 0 : before.capacity())));
		}
		return byName.isEmpty() ? null : new Rack(List.copyOf(byName.values()), nav(slots));
	}

	static Filter filter(List<MenuSlot> slots) {
		for (MenuSlot s : slots) {
			if (!TabWidgets.strip(s.name()).strip().equals("Filter")) continue;
			List<String> options = new ArrayList<>();
			int current = 0;
			for (String line : s.lore()) {
				String plain = TabWidgets.strip(line).strip();
				if (plain.isEmpty() || plain.contains("Click")) continue;
				if (plain.startsWith("▶")) {
					current = options.size();
					plain = plain.substring(1).strip();
				}
				options.add(plain);
			}
			return options.isEmpty() ? null : new Filter(s.slot(), List.copyOf(options), current);
		}
		return null;
	}

	public static String tierColor(String tier) {
		return switch (tier) {
			case "Rough" -> "§f";
			case "Flawed" -> "§a";
			case "Fine" -> "§9";
			case "Flawless" -> "§5";
			case "Perfect" -> "§6";
			default -> "§7";
		};
	}

	public static String key(String name) {
		String n = SIZE.matcher(TabWidgets.strip(name).strip().toLowerCase(Locale.ROOT)).replaceFirst("");
		return n.replace("'s ", " ").replaceAll("[^a-z]", "").replaceAll("s?sack$", "");
	}

	private static Nav nav(List<MenuSlot> slots) {
		Integer previous = null, next = null, back = null, close = null, pickup = null, insert = null;
		for (MenuSlot s : slots) {
			switch (TabWidgets.strip(s.name()).strip()) {
				case "Previous Page" -> previous = s.slot();
				case "Next Page" -> next = s.slot();
				case "Go Back" -> back = s.slot();
				case "Close" -> close = s.slot();
				case "Pickup All" -> pickup = s.slot();
				case "Insert inventory", "Insert Inventory" -> insert = s.slot();
				default -> {}
			}
		}
		return new Nav(previous, next, back, close, pickup, insert);
	}

	static long abbreviated(String text) {
		String t = text.replace(",", "").toLowerCase(Locale.ROOT);
		long mult = t.endsWith("k") ? 1_000 : t.endsWith("m") ? 1_000_000 : t.endsWith("b") ? 1_000_000_000 : 1;
		if (mult > 1) t = t.substring(0, t.length() - 1);
		try {
			return Math.round(Double.parseDouble(t) * mult);
		} catch (NumberFormatException e) {
			return 0;
		}
	}

	private static long number(String s) {
		return Long.parseLong(s.replace(",", ""));
	}

	private Sacks() {}
}
