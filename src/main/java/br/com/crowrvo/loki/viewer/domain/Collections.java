package br.com.crowrvo.loki.viewer.domain;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Collections {
	private static final Pattern GENERATOR = Pattern.compile("^(.+)_GENERATOR_(\\d+)$");
	private static final Pattern CRAFTED = Pattern.compile("^(.+)_(\\d+)$");

	public record Item(String id, String name, long[] tiers) {
		public int maxTier() {
			return tiers.length;
		}

		public String icon() {
			return id.replace(':', '-');
		}
	}

	public record Category(String name, List<Item> items) {}

	public record Row(Item item, long amount, int tier) {
		public boolean maxed() {
			return tier >= item.maxTier();
		}

		public long next() {
			return maxed() ? 0 : item.tiers()[tier];
		}

		public double progress() {
			if (maxed()) return 1;
			long from = tier == 0 ? 0 : item.tiers()[tier - 1];
			return Math.clamp((double) (amount - from) / Math.max(1, next() - from), 0, 1);
		}
	}

	public record Minion(String type, int max, boolean[] crafted) {
		public int count() {
			int n = 0;
			for (boolean c : crafted) if (c) n++;
			return n;
		}

		public String icon() {
			return type + "_GENERATOR_" + Math.max(1, highest());
		}

		public int highest() {
			for (int t = crafted.length; t > 0; t--) if (crafted[t - 1]) return t;
			return 0;
		}
	}

	public static List<Category> parse(JsonObject resources) {
		List<Category> out = new ArrayList<>();
		JsonObject all = resources.has("collections") ? resources.getAsJsonObject("collections") : resources;
		for (var c : all.entrySet()) {
			if (!c.getValue().isJsonObject()) continue;
			JsonObject cat = c.getValue().getAsJsonObject();
			if (!cat.has("items")) continue;
			List<Item> items = new ArrayList<>();
			for (var i : cat.getAsJsonObject("items").entrySet()) {
				JsonObject item = i.getValue().getAsJsonObject();
				List<Long> tiers = new ArrayList<>();
				for (JsonElement t : item.getAsJsonArray("tiers")) tiers.add(t.getAsJsonObject().get("amountRequired").getAsLong());
				items.add(new Item(i.getKey(), item.get("name").getAsString(), tiers.stream().mapToLong(Long::longValue).toArray()));
			}
			out.add(new Category(cat.has("name") ? cat.get("name").getAsString() : c.getKey(), List.copyOf(items)));
		}
		return List.copyOf(out);
	}

	public static Map<String, Integer> unlocked(Collection<String> tiers) {
		Map<String, Integer> out = new HashMap<>();
		for (String s : tiers) {
			Matcher m = CRAFTED.matcher(s);
			if (m.matches()) out.merge(m.group(1), Integer.parseInt(m.group(2)), Math::max);
		}
		return out;
	}

	public static List<Row> rows(Category category, Map<String, Long> amounts, Map<String, Integer> unlocked) {
		List<Row> out = new ArrayList<>();
		for (Item item : category.items()) {
			long amount = amounts.getOrDefault(item.id(), 0L);
			int tier = unlocked.getOrDefault(item.id(), 0);
			while (tier < item.maxTier() && amount >= item.tiers()[tier]) tier++;
			out.add(new Row(item, amount, Math.min(tier, item.maxTier())));
		}
		return out;
	}

	public static List<Minion> minions(Collection<String> crafted, Collection<String> codexIds) {
		Map<String, Integer> max = new TreeMap<>();
		for (String id : codexIds) {
			Matcher m = GENERATOR.matcher(id);
			if (m.matches()) max.merge(m.group(1), Integer.parseInt(m.group(2)), Math::max);
		}
		Map<String, boolean[]> done = new HashMap<>();
		for (String s : crafted) {
			Matcher m = CRAFTED.matcher(s);
			if (!m.matches()) continue;
			int tier = Integer.parseInt(m.group(2));
			int top = Math.max(max.getOrDefault(m.group(1), 0), tier);
			max.put(m.group(1), top);
			boolean[] b = done.computeIfAbsent(m.group(1), k -> new boolean[0]);
			if (b.length < top) b = java.util.Arrays.copyOf(b, top);
			if (tier >= 1) b[tier - 1] = true;
			done.put(m.group(1), b);
		}
		List<Minion> out = new ArrayList<>();
		for (var e : max.entrySet()) {
			boolean[] b = java.util.Arrays.copyOf(done.getOrDefault(e.getKey(), new boolean[0]), e.getValue());
			out.add(new Minion(e.getKey(), e.getValue(), b));
		}
		return out;
	}

	public static int uniqueCrafts(Collection<String> crafted) {
		return (int) crafted.stream().filter(s -> CRAFTED.matcher(s).matches()).distinct().count();
	}

	private Collections() {}
}
