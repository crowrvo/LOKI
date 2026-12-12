package br.com.crowrvo.loki.packs.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ItemTraits {
	private static final Pattern FUEL = Pattern.compile("Fuel: ([\\d,.]+[kmb]?)/");
	private static final Pattern ENABLED = Pattern.compile("Enabled: (On|Off)");
	private static final Pattern SLOT = Pattern.compile("([A-Z]+)_\\d+");
	private static final Set<String> GEMS = Set.of("RUBY", "AMETHYST", "JADE", "SAPPHIRE", "AMBER", "TOPAZ", "JASPER", "OPAL",
			"ONYX", "AQUAMARINE", "CITRINE", "PERIDOT");
	private static final Map<String, Set<String>> SLOTS = Map.of(
			"COMBAT", Set.of("RUBY", "AMETHYST", "SAPPHIRE", "JASPER", "ONYX"),
			"OFFENSIVE", Set.of("SAPPHIRE", "JASPER"),
			"DEFENSIVE", Set.of("RUBY", "AMETHYST", "OPAL"),
			"MINING", Set.of("JADE", "AMBER", "TOPAZ"),
			"CHISEL", Set.of("CITRINE", "AQUAMARINE", "PERIDOT", "ONYX"));

	public record Gem(String type, String quality) {}

	private ItemTraits() {}

	public static Long fuel(List<String> lore) {
		for (String line : lore) {
			Matcher m = FUEL.matcher(line);
			if (m.find()) return number(m.group(1));
		}
		return null;
	}

	public static Boolean accessoryActive(List<String> lore) {
		for (int i = lore.size() - 1; i > 0; i--) {
			if (!lore.get(i).contains("Right-click to toggle!")) continue;
			Matcher m = ENABLED.matcher(lore.get(i - 1));
			return m.find() ? m.group(1).equals("On") : null;
		}
		return null;
	}

	public static boolean skinFallback(String name, boolean skinned) {
		return skinned || name.strip().endsWith("✦");
	}

	public static boolean dyeFallback(String name, boolean dyed) {
		return dyed || name.strip().startsWith("✿");
	}

	public static List<Gem> gems(Map<String, String> tag) {
		List<Gem> out = new ArrayList<>();
		for (var e : tag.entrySet()) {
			String key = e.getKey();
			if (key.endsWith("_gem") || key.equals("unlocked_slots")) continue;
			Matcher m = SLOT.matcher(key);
			if (!m.matches()) continue;
			String type = GEMS.contains(m.group(1)) ? m.group(1) : tag.get(key + "_gem");
			if (type != null) out.add(new Gem(type.toUpperCase(Locale.ROOT), e.getValue()));
		}
		return out;
	}

	public static boolean hasGems(List<Gem> gems, int amount, String slot, String quality) {
		if (gems.size() < amount) return false;
		Set<String> allowed = slot == null || slot.equals("UNIVERSAL") ? null : SLOTS.getOrDefault(slot, Set.of(slot));
		int left = amount;
		for (Gem g : gems) {
			if (quality != null && !quality.equalsIgnoreCase(g.quality)) continue;
			if (allowed != null && !allowed.contains(g.type)) continue;
			if (--left <= 0) return true;
		}
		return false;
	}

	public static long number(String text) {
		String t = text.replace(",", "").toLowerCase(Locale.ROOT);
		double scale = switch (t.isEmpty() ? ' ' : t.charAt(t.length() - 1)) {
			case 'k' -> 1e3;
			case 'm' -> 1e6;
			case 'b' -> 1e9;
			default -> 1;
		};
		if (scale != 1) t = t.substring(0, t.length() - 1);
		return Math.round(Double.parseDouble(t) * scale);
	}
}
