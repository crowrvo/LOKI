package br.com.crowrvo.loki.viewer.domain;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class Bestiary {
	public record Family(String name, long cap, List<String> mobs, long[] tiers) {
		public int maxTier() {
			int n = 0;
			while (n < tiers.length && tiers[n] <= cap) n++;
			return n;
		}
	}

	public record Island(String name, List<Family> families) {}

	public record Row(Family family, long kills, int tier) {
		public boolean maxed() {
			return tier >= family.maxTier();
		}

		public long next() {
			return maxed() ? 0 : family.tiers()[tier];
		}

		public double progress() {
			if (maxed()) return 1;
			long from = tier == 0 ? 0 : family.tiers()[tier - 1];
			return Math.clamp((double) (kills - from) / Math.max(1, next() - from), 0, 1);
		}
	}

	public static List<Island> parse(JsonObject constants) {
		Map<String, long[]> brackets = new HashMap<>();
		if (constants.has("brackets"))
			for (var b : constants.getAsJsonObject("brackets").entrySet()) brackets.put(b.getKey(), longs(b.getValue()));
		List<Island> out = new ArrayList<>();
		for (var e : constants.entrySet()) {
			if (!e.getValue().isJsonObject() || !e.getValue().getAsJsonObject().has("mobs")) continue;
			JsonObject island = e.getValue().getAsJsonObject();
			List<Family> families = new ArrayList<>();
			for (JsonElement m : island.getAsJsonArray("mobs")) {
				JsonObject mob = m.getAsJsonObject();
				long[] tiers = brackets.get(mob.has("bracket") ? mob.get("bracket").getAsString() : "");
				if (tiers == null || !mob.has("mobs")) continue;
				List<String> ids = new ArrayList<>();
				for (JsonElement id : mob.getAsJsonArray("mobs")) ids.add(id.getAsString());
				long cap = mob.has("cap") ? mob.get("cap").getAsLong() : tiers[tiers.length - 1];
				families.add(new Family(mob.get("name").getAsString().replaceAll("§.", ""), cap, List.copyOf(ids), tiers));
			}
			if (!families.isEmpty()) out.add(new Island(island.has("name") ? island.get("name").getAsString() : e.getKey(), List.copyOf(families)));
		}
		return List.copyOf(out);
	}

	public static List<Row> rows(Island island, Map<String, Long> kills) {
		List<Row> out = new ArrayList<>();
		for (Family f : island.families()) {
			long n = 0;
			for (String id : f.mobs()) n += kills.getOrDefault(id, 0L);
			int tier = 0;
			while (tier < f.maxTier() && n >= f.tiers()[tier]) tier++;
			out.add(new Row(f, n, tier));
		}
		return out;
	}

	public static int tiers(List<Island> islands, Map<String, Long> kills) {
		int n = 0;
		for (Island i : islands) for (Row r : rows(i, kills)) n += r.tier();
		return n;
	}

	public static double milestone(int tiers) {
		return tiers / 10.0;
	}

	private static long[] longs(JsonElement array) {
		List<Long> out = new ArrayList<>();
		for (JsonElement e : array.getAsJsonArray()) out.add(e.getAsLong());
		return out.stream().mapToLong(Long::longValue).toArray();
	}

	private Bestiary() {}
}
