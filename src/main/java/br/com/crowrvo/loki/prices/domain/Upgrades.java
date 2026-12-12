package br.com.crowrvo.loki.prices.domain;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class Upgrades {
	public static final Upgrades NONE = new Upgrades(Map.of(), Map.of());
	private static final List<String> MASTER_STARS = List.of("FIRST_MASTER_STAR", "SECOND_MASTER_STAR", "THIRD_MASTER_STAR",
			"FOURTH_MASTER_STAR", "FIFTH_MASTER_STAR");

	public record Cost(String essence, int amount, Map<String, Integer> items) {}

	private final Map<String, String> stones;
	private final Map<String, Map<Integer, Cost>> stars;

	private Upgrades(Map<String, String> stones, Map<String, Map<Integer, Cost>> stars) {
		this.stones = stones;
		this.stars = stars;
	}

	public static Upgrades parse(String reforgeStones, String essenceCosts) {
		Map<String, String> stones = new HashMap<>();
		if (reforgeStones != null) {
			for (var e : JsonParser.parseString(reforgeStones).getAsJsonObject().entrySet()) {
				JsonObject o = e.getValue().getAsJsonObject();
				if (o.has("reforgeName")) stones.put(o.get("reforgeName").getAsString().toLowerCase(Locale.ROOT), e.getKey());
			}
		}
		Map<String, Map<Integer, Cost>> stars = new HashMap<>();
		if (essenceCosts != null) {
			for (var e : JsonParser.parseString(essenceCosts).getAsJsonObject().entrySet()) {
				JsonObject o = e.getValue().getAsJsonObject();
				String type = o.has("type") ? o.get("type").getAsString().toUpperCase(Locale.ROOT) : null;
				JsonObject items = o.has("items") ? o.getAsJsonObject("items") : new JsonObject();
				Map<Integer, Cost> levels = new HashMap<>();
				for (int star = 1; star <= 15; star++) {
					String key = String.valueOf(star);
					if (!o.has(key) && !items.has(key)) continue;
					Map<String, Integer> extra = new HashMap<>();
					if (items.has(key)) for (JsonElement item : items.getAsJsonArray(key)) {
						String[] parts = item.getAsString().split(":");
						extra.merge(parts[0], parts.length > 1 ? Integer.parseInt(parts[1]) : 1, Integer::sum);
					}
					levels.put(star, new Cost(type, o.has(key) ? o.get(key).getAsInt() : 0, extra));
				}
				stars.put(e.getKey(), levels);
			}
		}
		return new Upgrades(stones, stars);
	}

	public String stone(String reforge) {
		return reforge == null ? null : stones.get(reforge.toLowerCase(Locale.ROOT));
	}

	public Map<String, Integer> starItems(String id, int stars) {
		Map<String, Integer> out = new HashMap<>();
		Map<Integer, Cost> levels = this.stars.getOrDefault(id, Map.of());
		for (int star = 1; star <= stars; star++) {
			Cost c = levels.get(star);
			if (c != null) {
				if (c.essence() != null && c.amount() > 0) out.merge("ESSENCE_" + c.essence(), c.amount(), Integer::sum);
				c.items().forEach((item, n) -> out.merge(item, n, Integer::sum));
			} else if (star > 5 && star - 6 < MASTER_STARS.size()) {
				out.merge(MASTER_STARS.get(star - 6), 1, Integer::sum);
			}
		}
		return out;
	}
}
