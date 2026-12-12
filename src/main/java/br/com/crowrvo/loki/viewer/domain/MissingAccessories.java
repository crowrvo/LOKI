package br.com.crowrvo.loki.viewer.domain;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.ToDoubleFunction;

public final class MissingAccessories {
	public record Rules(Map<String, List<String>> upgrades, Set<String> ignored) {
		public static final Rules NONE = new Rules(Map.of(), Set.of());

		public static Rules parse(String miscJson) {
			if (miscJson == null) return NONE;
			JsonObject root = JsonParser.parseString(miscJson).getAsJsonObject();
			Map<String, List<String>> upgrades = new HashMap<>();
			if (root.has("talisman_upgrades")) for (var e : root.getAsJsonObject("talisman_upgrades").entrySet()) {
				List<String> list = new ArrayList<>();
				e.getValue().getAsJsonArray().forEach(v -> list.add(v.getAsString()));
				upgrades.put(e.getKey(), List.copyOf(list));
			}
			Set<String> ignored = new HashSet<>();
			if (root.has("ignored_talisman")) root.getAsJsonArray("ignored_talisman").forEach(v -> ignored.add(v.getAsString()));
			return new Rules(upgrades, ignored);
		}
	}

	public record Candidate(String id, String name, String rarity) {}

	public record Missing(String id, String name, String rarity, int gain, double price, String replaces) {
		public double perPower() {
			return price / gain;
		}
	}

	public static int power(String rarity) {
		return switch (rarity) {
			case "COMMON", "SPECIAL" -> 3;
			case "UNCOMMON", "VERY SPECIAL" -> 5;
			case "RARE" -> 8;
			case "EPIC" -> 12;
			case "LEGENDARY" -> 16;
			case "MYTHIC" -> 22;
			default -> 0;
		};
	}

	public static List<Missing> find(Set<String> owned, List<Candidate> all, Rules rules, ToDoubleFunction<String> price) {
		Map<String, Candidate> byId = new HashMap<>();
		for (Candidate c : all) byId.put(c.id, c);
		List<Missing> out = new ArrayList<>();
		for (Candidate c : all) {
			if (owned.contains(c.id) || rules.ignored.contains(c.id)) continue;
			if (rules.upgrades.getOrDefault(c.id, List.of()).stream().anyMatch(owned::contains)) continue;
			int gain = power(c.rarity);
			String replaces = null;
			for (String o : owned) {
				if (!rules.upgrades.getOrDefault(o, List.of()).contains(c.id)) continue;
				Candidate lower = byId.get(o);
				int g = power(c.rarity) - (lower == null ? 0 : power(lower.rarity));
				if (replaces == null || g < gain) {
					gain = g;
					replaces = lower == null ? o : lower.name;
				}
			}
			double p = price.applyAsDouble(c.id);
			if (gain <= 0 || p <= 0) continue;
			out.add(new Missing(c.id, c.name, c.rarity, gain, p, replaces));
		}
		out.sort(Comparator.comparingDouble(Missing::perPower));
		return out;
	}

	private MissingAccessories() {}
}
