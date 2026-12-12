package br.com.crowrvo.loki.prices.domain;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class Networth {
	public record Piece(String id, int count, String petInfo, Map<String, Integer> enchantments, Map<String, Integer> runes,
						int recombobulated, int hotPotato, int artOfWar, Map<String, String> gems, String reforge, int stars) {
		public static Piece of(String id, int count) {
			return new Piece(id, count, null, Map.of(), Map.of(), 0, 0, 0, Map.of(), null, 0);
		}
	}

	public record Valued(double total, Map<String, Double> parts) {
		public static final Valued ZERO = new Valued(0, Map.of());
	}

	private static final double ENCHANT = 0.85, RECOMB = 0.8, FUMING = 0.6, ART_OF_WAR = 0.6, ESSENCE = 0.75;
	private static final Set<String> SLOT_TYPES = Set.of("COMBAT", "OFFENSIVE", "DEFENSIVE", "UNIVERSAL", "MINING", "CHISEL");

	public static Valued value(Prices prices, Piece p) {
		return value(prices, p, Upgrades.NONE);
	}

	public static Valued value(Prices prices, Piece p, Upgrades upgrades) {
		if (p == null || p.id == null || p.id.isEmpty()) return Valued.ZERO;
		Map<String, Double> parts = new LinkedHashMap<>();
		Prices.Quote base = prices.quote(Prices.keys(p.id, p.petInfo, p.enchantments, p.runes));
		add(parts, "Base", base == null ? 0 : base.value());
		boolean book = p.id.equals("ENCHANTED_BOOK");
		if (!book) for (var e : p.enchantments.entrySet())
			add(parts, "Enchantments", ENCHANT * book(prices, e.getKey(), e.getValue()));
		if (p.recombobulated > 0) add(parts, "Recombobulator", RECOMB * prices.value("RECOMBOBULATOR_3000"));
		if (p.hotPotato > 0) {
			add(parts, "Potato books", Math.min(10, p.hotPotato) * prices.value("HOT_POTATO_BOOK"));
			add(parts, "Potato books", Math.max(0, p.hotPotato - 10) * FUMING * prices.value("FUMING_POTATO_BOOK"));
		}
		if (p.artOfWar > 0) add(parts, "Art of War", ART_OF_WAR * prices.value("THE_ART_OF_WAR"));
		for (String gem : gems(p.gems)) add(parts, "Gemstones", prices.value(gem));
		String stone = upgrades.stone(p.reforge);
		if (stone != null) add(parts, "Reforge", prices.value(stone));
		for (var e : upgrades.starItems(p.id, p.stars).entrySet())
			add(parts, "Stars", e.getValue() * (e.getKey().startsWith("ESSENCE_") ? ESSENCE : 1) * (e.getKey().equals("SKYBLOCK_COIN") ? 1 : prices.value(e.getKey())));
		double unit = parts.values().stream().mapToDouble(Double::doubleValue).sum();
		int count = Math.max(1, p.count);
		if (count > 1) parts.replaceAll((k, v) -> v * count);
		return new Valued(unit * count, parts);
	}

	public static double pet(Prices prices, String type, String tier, String heldItem) {
		String info = "{\"type\":\"" + type + "\",\"tier\":\"" + tier + "\"}";
		double v = value(prices, new Piece("PET", 1, info, Map.of(), Map.of(), 0, 0, 0, Map.of(), null, 0)).total();
		return heldItem == null ? v : v + prices.value(heldItem);
	}

	private static double book(Prices prices, String name, int level) {
		String n = name.toUpperCase(Locale.ROOT);
		Prices.Quote q = prices.quote(List.of("ENCHANTMENT_" + n + "_" + level, n + ";" + level));
		return q == null ? 0 : q.value();
	}

	static List<String> gems(Map<String, String> gems) {
		List<String> out = new java.util.ArrayList<>();
		for (var e : gems.entrySet()) {
			String key = e.getKey();
			if (key.endsWith("_gem") || key.equals("unlocked_slots") || e.getValue() == null) continue;
			String slot = key.contains("_") ? key.substring(0, key.lastIndexOf('_')) : key;
			String type = SLOT_TYPES.contains(slot) ? gems.get(key + "_gem") : slot;
			if (type == null) continue;
			out.add(e.getValue().toUpperCase(Locale.ROOT) + "_" + type.toUpperCase(Locale.ROOT) + "_GEM");
		}
		return out;
	}

	private static void add(Map<String, Double> parts, String part, double v) {
		if (v > 0) parts.merge(part, v, Double::sum);
	}

	private Networth() {}
}
