package br.com.crowrvo.loki.waypoints.domain;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class FairySouls {
	public record Soul(String island, int x, int y, int z) {
		public String key() {
			return island + ":" + x + "," + y + "," + z;
		}

		public double distanceSq(double px, double py, double pz) {
			double dx = x + 0.5 - px, dy = y + 0.5 - py, dz = z + 0.5 - pz;
			return dx * dx + dy * dy + dz * dz;
		}
	}

	private static final Map<String, List<String>> AREAS = Map.ofEntries(
			Map.entry("hub", List.of("hub")),
			Map.entry("spider's den", List.of("combat_1")),
			Map.entry("crimson isle", List.of("crimson_isle")),
			Map.entry("the end", List.of("combat_3")),
			Map.entry("the park", List.of("foraging_1")),
			Map.entry("galatea", List.of("foraging_2", "foraging_3")),
			Map.entry("moonglade marsh", List.of("foraging_2", "foraging_3")),
			Map.entry("torrhus canyon", List.of("foraging_2", "foraging_3")),
			Map.entry("lunarise", List.of("foraging_2", "foraging_3")),
			Map.entry("the farming islands", List.of("farming_1")),
			Map.entry("gold mine", List.of("mining_1")),
			Map.entry("deep caverns", List.of("mining_2")),
			Map.entry("dwarven mines", List.of("mining_3")),
			Map.entry("jerry's workshop", List.of("winter")),
			Map.entry("dungeon hub", List.of("dungeon_hub")),
			Map.entry("backwater bayou", List.of("fishing_1")));

	private final Map<String, List<Soul>> islands;

	private FairySouls(Map<String, List<Soul>> islands) {
		this.islands = islands;
	}

	public static FairySouls parse(String json) {
		Map<String, List<Soul>> out = new HashMap<>();
		if (json != null) {
			JsonObject root = JsonParser.parseString(json).getAsJsonObject();
			for (var e : root.entrySet()) {
				if (!e.getValue().isJsonArray()) continue;
				List<Soul> souls = new ArrayList<>();
				for (JsonElement s : e.getValue().getAsJsonArray()) {
					String[] p = s.getAsString().split(",");
					if (p.length == 3) souls.add(new Soul(e.getKey(), Integer.parseInt(p[0].strip()), Integer.parseInt(p[1].strip()), Integer.parseInt(p[2].strip())));
				}
				out.put(e.getKey(), List.copyOf(souls));
			}
		}
		return new FairySouls(out);
	}

	public List<Soul> on(String area) {
		String a = area == null ? "" : area.toLowerCase(Locale.ROOT).strip();
		List<String> keys = AREAS.get(a);
		if (keys == null) {
			String guess = a.replaceFirst("^the ", "").replace(' ', '_');
			keys = islands.containsKey(guess) ? List.of(guess) : List.of();
		}
		List<Soul> out = new ArrayList<>();
		for (String k : keys) out.addAll(islands.getOrDefault(k, List.of()));
		return out;
	}

	public static Soul nearest(List<Soul> souls, double x, double y, double z, double within) {
		Soul best = null;
		double bestSq = within * within;
		for (Soul s : souls) {
			double d = s.distanceSq(x, y, z);
			if (d <= bestSq) {
				bestSq = d;
				best = s;
			}
		}
		return best;
	}

	public static List<Soul> missing(List<Soul> souls, Set<String> found) {
		return souls.stream().filter(s -> !found.contains(s.key())).toList();
	}
}
