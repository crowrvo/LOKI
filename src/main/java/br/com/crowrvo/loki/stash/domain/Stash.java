package br.com.crowrvo.loki.stash.domain;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Stash {
	public static final String INVENTORY = "inventory", ARMOR = "armor", EQUIPMENT = "equipment", SACKS = "sacks",
			STORAGE = "storage:", WARDROBE = "wardrobe:";

	private static final Pattern SACK_LINE = Pattern.compile("^\\s*([+-][\\d,]+) (.+?) \\(.+\\)\\s*$");
	private static final Pattern STORED = Pattern.compile("Stored: ([\\d,]+)");
	private static final Pattern GEM_TIER = Pattern.compile("^\\s*(Rough|Flawed|Fine|Flawless|Perfect): ([\\d,]+)");

	public Map<String, Map<String, Long>> sources = new LinkedHashMap<>();
	public boolean sacksSynced;

	public void set(String source, Map<String, Long> items) {
		sources.put(source, new HashMap<>(items));
	}

	public void put(String source, String id, long amount) {
		sources.computeIfAbsent(source, k -> new HashMap<>()).put(id, Math.max(0, amount));
	}

	public void add(String source, String id, long delta) {
		Map<String, Long> m = sources.computeIfAbsent(source, k -> new HashMap<>());
		m.put(id, Math.max(0, m.getOrDefault(id, 0L) + delta));
	}

	public long count(String id) {
		long n = 0;
		for (Map<String, Long> m : sources.values()) n += m.getOrDefault(id, 0L);
		return n;
	}

	public record Spot(String source, String label, long count, String command) {}

	private static final Pattern ENDER_PAGE = Pattern.compile("^Ender Chest \\((\\d+)/\\d+\\)$");
	private static final Pattern BACKPACK_SLOT = Pattern.compile("^.*Backpack.*?\\(Slot #(\\d+)\\)$");

	public List<Spot> spots(String id) {
		List<Spot> out = new ArrayList<>();
		sources.forEach((source, m) -> {
			long n = m.getOrDefault(id, 0L);
			if (n > 0) out.add(spot(source, n));
		});
		out.sort(Comparator.comparingLong(Spot::count).reversed());
		return out;
	}

	static Spot spot(String source, long count) {
		if (source.startsWith(STORAGE)) {
			String title = source.substring(STORAGE.length());
			Matcher e = ENDER_PAGE.matcher(title), b = BACKPACK_SLOT.matcher(title);
			if (e.matches()) return new Spot(source, "Ender Chest " + e.group(1), count, "/ec " + e.group(1));
			if (b.matches()) return new Spot(source, title, count, "/bp " + b.group(1));
			return new Spot(source, title, count, "/storage");
		}
		if (source.startsWith(WARDROBE)) return new Spot(source, "Wardrobe", count, "/wardrobe");
		return switch (source) {
			case SACKS -> new Spot(source, "Sacks", count, "/sacks");
			case INVENTORY -> new Spot(source, "Inventory", count, null);
			case ARMOR -> new Spot(source, "Armor", count, null);
			case EQUIPMENT -> new Spot(source, "Equipment", count, "/equipment");
			default -> new Spot(source, source, count, null);
		};
	}

	public Map<String, Long> where(String id) {
		Map<String, Long> out = new LinkedHashMap<>();
		sources.forEach((source, m) -> {
			long n = m.getOrDefault(id, 0L);
			int page = source.indexOf(':');
			if (n > 0) out.merge(page < 0 ? source : source.substring(0, page), n, Long::sum);
		});
		return out;
	}

	public static Map<String, Long> sackChanges(String hover, Function<String, String> idOf) {
		Map<String, Long> out = new LinkedHashMap<>();
		for (String line : hover.split("\n")) {
			Matcher m = SACK_LINE.matcher(line);
			if (!m.matches()) continue;
			String id = idOf.apply(m.group(2).trim());
			if (id != null) out.merge(id, Long.parseLong(m.group(1).replace(",", "").replace("+", "")), Long::sum);
		}
		return out;
	}

	public static Map<String, Long> sackItem(String name, List<String> lore) {
		Map<String, Long> out = new LinkedHashMap<>();
		String gem = name.endsWith(" Gemstones") ? name.substring(0, name.length() - " Gemstones".length()) : null;
		for (String line : lore) {
			Matcher g = GEM_TIER.matcher(line);
			if (gem != null && g.find()) {
				out.put(g.group(1) + " " + gem + " Gemstone", Long.parseLong(g.group(2).replace(",", "")));
				continue;
			}
			Matcher m = STORED.matcher(line);
			if (gem == null && m.find()) out.put(name, Long.parseLong(m.group(1).replace(",", "")));
		}
		return out;
	}
}
