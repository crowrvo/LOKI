package br.com.crowrvo.loki.codex.domain;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class PetLeveling {
	public static final String[] RARITIES = {"COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY", "MYTHIC"};

	private record Custom(List<Long> extra, int maxLevel, Map<String, Integer> offsets, double xpMultiplier) {}

	private static final List<Long> LEVELS = new ArrayList<>();
	private static final Map<String, Integer> OFFSETS = new HashMap<>();
	private static final Map<String, Custom> CUSTOM = new HashMap<>();
	private static final Map<String, String> SKILLS = new HashMap<>();

	public static synchronized void parse(JsonObject root) {
		LEVELS.clear();
		OFFSETS.clear();
		CUSTOM.clear();
		SKILLS.clear();
		for (JsonElement e : root.getAsJsonArray("pet_levels")) LEVELS.add(e.getAsLong());
		root.getAsJsonObject("pet_rarity_offset").entrySet().forEach(e -> OFFSETS.put(e.getKey(), e.getValue().getAsInt()));
		if (root.has("pet_types")) root.getAsJsonObject("pet_types").entrySet().forEach(e -> SKILLS.put(e.getKey(), e.getValue().getAsString()));
		if (!root.has("custom_pet_leveling")) return;
		for (var pet : root.getAsJsonObject("custom_pet_leveling").entrySet()) {
			JsonObject o = pet.getValue().getAsJsonObject();
			List<Long> extra = new ArrayList<>();
			if (o.has("pet_levels")) for (JsonElement e : o.getAsJsonArray("pet_levels")) extra.add(e.getAsLong());
			Map<String, Integer> offsets = new HashMap<>();
			if (o.has("rarity_offset")) o.getAsJsonObject("rarity_offset").entrySet().forEach(e -> offsets.put(e.getKey(), e.getValue().getAsInt()));
			CUSTOM.put(pet.getKey(), new Custom(extra, o.has("max_level") ? o.get("max_level").getAsInt() : 100, offsets,
					o.has("xp_multiplier") ? o.get("xp_multiplier").getAsDouble() : 1));
		}
	}

	public static synchronized boolean loaded() {
		return !LEVELS.isEmpty();
	}

	public static synchronized int maxLevel(String type) {
		Custom c = CUSTOM.get(type);
		return c == null ? 100 : c.maxLevel;
	}

	public static synchronized String skill(String type) {
		return SKILLS.get(type);
	}

	public static synchronized double xpMultiplier(String type) {
		Custom c = CUSTOM.get(type);
		return c == null ? 1 : c.xpMultiplier;
	}

	public static synchronized long xp(String type, int rarity, int level) {
		List<Long> costs = costs(type, rarity);
		long total = 0;
		for (int i = 0; i < Math.min(level - 1, costs.size()); i++) total += costs.get(i);
		return total;
	}

	public static synchronized int level(String type, int rarity, double xp) {
		List<Long> costs = costs(type, rarity);
		int level = 1, max = maxLevel(type);
		for (long cost : costs) {
			if (level >= max || xp < cost) break;
			xp -= cost;
			level++;
		}
		return level;
	}

	private static List<Long> costs(String type, int rarity) {
		Custom c = CUSTOM.get(type);
		String name = RARITIES[Math.clamp(rarity, 0, RARITIES.length - 1)];
		int offset = c != null && c.offsets.containsKey(name) ? c.offsets.get(name) : OFFSETS.getOrDefault(name, 0);
		List<Long> all = new ArrayList<>(LEVELS.subList(Math.min(offset, LEVELS.size()), LEVELS.size()));
		if (c != null) all.addAll(c.extra);
		return all.subList(0, Math.min(all.size(), maxLevel(type) - 1));
	}

	private PetLeveling() {}
}
