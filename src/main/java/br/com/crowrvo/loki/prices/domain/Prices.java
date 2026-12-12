package br.com.crowrvo.loki.prices.domain;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public record Prices(Map<String, Bazaar> bazaar, Map<String, Double> lowestBin, long bazaarAt, long binAt) {
	public static final Prices EMPTY = new Prices(Map.of(), Map.of(), 0, 0);
	private static final List<String> RARITIES = List.of("COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY", "MYTHIC");

	public record Bazaar(double buy, double sell) {}

	public enum Source {BAZAAR, AUCTION}

	public record Quote(Source source, double buy, double sell) {
		public double value() {
			return source == Source.BAZAAR && sell > 0 ? sell : buy;
		}
	}

	public static Map<String, Bazaar> parseBazaar(String json) {
		JsonObject root = JsonParser.parseString(json).getAsJsonObject();
		if (!root.has("success") || !root.get("success").getAsBoolean()) throw new IllegalArgumentException("bazaar: not successful");
		Map<String, Bazaar> out = new HashMap<>();
		for (var e : root.getAsJsonObject("products").entrySet()) {
			JsonObject q = e.getValue().getAsJsonObject().getAsJsonObject("quick_status");
			if (q == null) continue;
			double buy = number(q, "buyPrice"), sell = number(q, "sellPrice");
			if (buy > 0 || sell > 0) out.put(e.getKey().replace(':', '-'), new Bazaar(buy, sell));
		}
		return out;
	}

	public static Map<String, Double> parseLowestBin(String json) {
		Map<String, Double> out = new HashMap<>();
		for (var e : JsonParser.parseString(json).getAsJsonObject().entrySet()) {
			if (e.getValue().isJsonPrimitive() && e.getValue().getAsDouble() > 0) out.put(e.getKey(), e.getValue().getAsDouble());
		}
		return out;
	}

	public Prices withBazaar(Map<String, Bazaar> map, long at) {
		return new Prices(Map.copyOf(map), lowestBin, at, binAt);
	}

	public Prices withLowestBin(Map<String, Double> map, long at) {
		return new Prices(bazaar, Map.copyOf(map), bazaarAt, at);
	}

	public Quote quote(String key) {
		return key == null ? null : quote(List.of(key));
	}

	public Quote quote(List<String> keys) {
		for (String k : keys) {
			Bazaar b = bazaar.get(k);
			if (b != null) return new Quote(Source.BAZAAR, b.buy, b.sell);
		}
		for (String k : keys) {
			Double bin = lowestBin.get(k);
			if (bin != null) return new Quote(Source.AUCTION, bin, 0);
		}
		return null;
	}

	public double value(String key) {
		Quote q = quote(key);
		return q == null ? 0 : q.value();
	}

	public double cost(String key) {
		Quote q = quote(key);
		return q == null ? 0 : q.buy();
	}

	public static List<String> keys(String id, String petInfo, Map<String, Integer> enchantments, Map<String, Integer> runes) {
		if (id == null) return List.of();
		if (id.equals("PET") && petInfo != null) {
			try {
				JsonObject pet = JsonParser.parseString(petInfo).getAsJsonObject();
				int tier = RARITIES.indexOf(string(pet, "tier"));
				String type = string(pet, "type");
				return tier < 0 || type.isEmpty() ? List.of() : List.of(type + ";" + tier);
			} catch (RuntimeException e) {
				return List.of();
			}
		}
		if (id.equals("ENCHANTED_BOOK") && enchantments != null && enchantments.size() == 1) {
			var e = enchantments.entrySet().iterator().next();
			String name = e.getKey().toUpperCase(Locale.ROOT);
			return List.of("ENCHANTMENT_" + name + "_" + e.getValue(), name + ";" + e.getValue());
		}
		if (id.equals("RUNE") && runes != null && runes.size() == 1) {
			var e = runes.entrySet().iterator().next();
			String type = e.getKey().toUpperCase(Locale.ROOT);
			return List.of("RUNE_" + type + "_" + e.getValue(), type + "_RUNE;" + e.getValue(), type + "_RUNE_" + e.getValue());
		}
		return List.of(id);
	}

	public static String coins(double value) {
		if (value >= 1e9) return String.format(Locale.ROOT, "%.2fB", value / 1e9);
		if (value >= 1e6) return String.format(Locale.ROOT, "%.2fM", value / 1e6);
		if (value >= 1e4) return String.format(Locale.ROOT, "%.1fk", value / 1e3);
		return String.format(Locale.ROOT, value >= 100 ? "%,.0f" : "%,.1f", value);
	}

	private static double number(JsonObject o, String key) {
		JsonElement e = o.get(key);
		return e == null || e.isJsonNull() ? 0 : e.getAsDouble();
	}

	private static String string(JsonObject o, String key) {
		JsonElement e = o.get(key);
		return e == null || e.isJsonNull() ? "" : e.getAsString();
	}
}
