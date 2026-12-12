package br.com.crowrvo.loki.codex.domain;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public final class PetStats {
	private static final String[] RARITIES = {"COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY", "MYTHIC"};

	private record Point(List<Double> other, Map<String, Double> stats) {}
	private record Pet(TreeMap<Integer, Point> points, int maxLevel, int curveStart) {}

	private static final Map<String, Pet> PETS = new HashMap<>();

	public static synchronized void parse(JsonObject root) {
		PETS.clear();
		for (var pet : root.entrySet()) {
			if (!pet.getValue().isJsonObject()) continue;
			for (var rar : pet.getValue().getAsJsonObject().entrySet()) {
				if (!rar.getValue().isJsonObject()) continue;
				int idx = List.of(RARITIES).indexOf(rar.getKey());
				if (idx < 0) continue;
				JsonObject r = rar.getValue().getAsJsonObject();
				TreeMap<Integer, Point> points = new TreeMap<>();
				int max = 100, start = 0;
				for (var e : r.entrySet()) {
					if (e.getKey().equals("stats_levelling_curve")) {
						String[] p = e.getValue().getAsString().split(":");
						try { start = Integer.parseInt(p[0]); max = Math.max(max, Integer.parseInt(p[1])); } catch (Exception ignored) { }
						continue;
					}
					int lvl;
					try { lvl = Integer.parseInt(e.getKey()); } catch (NumberFormatException ex) { continue; }
					JsonObject o = e.getValue().getAsJsonObject();
					List<Double> other = new ArrayList<>();
					if (o.has("otherNums")) for (JsonElement n : o.getAsJsonArray("otherNums")) other.add(n.getAsDouble());
					Map<String, Double> stats = new HashMap<>();
					if (o.has("statNums")) for (var s : o.getAsJsonObject("statNums").entrySet()) stats.put(s.getKey(), s.getValue().getAsDouble());
					points.put(lvl, new Point(other, stats));
					if (start == 0) max = Math.max(max, lvl);
				}
				if (!points.isEmpty()) PETS.put(pet.getKey() + ";" + idx, new Pet(points, max, start));
			}
		}
	}

	public static boolean isPet(String id) { return PETS.containsKey(id); }

	public static List<String> rarities(String id) {
		int sep = id.lastIndexOf(';');
		if (sep < 0) return List.of(id);
		String base = id.substring(0, sep + 1);
		List<String> out = new ArrayList<>();
		for (int i = 0; i < RARITIES.length; i++) if (PETS.containsKey(base + i)) out.add(base + i);
		return out;
	}

	public static int rarity(String id) {
		try {
			return Integer.parseInt(id.substring(id.lastIndexOf(';') + 1));
		} catch (NumberFormatException e) {
			return -1;
		}
	}

	public static int maxLevel(String id) {
		Pet p = PETS.get(id);
		return p == null ? 100 : p.maxLevel();
	}

	public static String fill(String id, int level, String text) {
		Pet pet = PETS.get(id);
		text = text.replace("{LVL}", String.valueOf(level));
		if (pet == null || !text.contains("{")) return text;
		if (pet.curveStart() > 0) return fillDragon(id, pet, level, text);
		var lo = pet.points().floorEntry(level);
		var hi = pet.points().ceilingEntry(level);
		if (lo == null) lo = pet.points().firstEntry();
		if (hi == null) hi = pet.points().lastEntry();
		double t = hi.getKey().equals(lo.getKey()) ? 0 : (level - lo.getKey()) / (double) (hi.getKey() - lo.getKey());
		Point a = lo.getValue(), b = hi.getValue();
		for (var s : a.stats().entrySet()) {
			double v = s.getValue() + (b.stats().getOrDefault(s.getKey(), s.getValue()) - s.getValue()) * t;
			text = text.replace("{" + s.getKey() + "}", num(v));
		}
		for (int i = 0; i < a.other().size(); i++) {
			double av = a.other().get(i), bv = i < b.other().size() ? b.other().get(i) : av;
			text = text.replace("{" + i + "}", num(av + (bv - av) * t));
		}
		return text;
	}

	private static final Map<String, Map<String, double[]>> WIKI_STATS = Map.of(
			"GOLDEN_DRAGON;4", Map.of("STRENGTH", new double[]{25.25, 50}, "ATTACK_SPEED", new double[]{25.25, 50}),
			"JADE_DRAGON;4", Map.of("STRENGTH", new double[]{25.25, 50}, "FORAGING_FORTUNE", new double[]{25.25, 50},
					"TIMBER", new double[]{0.01, 1}),
			"ROSE_DRAGON;4", Map.of("SPEED", new double[]{50.5, 100}, "FARMING_FORTUNE", new double[]{20.2, 40}));

	public static int minLevel(String id) {
		Pet p = PETS.get(id);
		return p != null && p.curveStart() > 0 ? p.curveStart() - 1 : 1;
	}

	private static String fillDragon(String id, Pet pet, int level, String text) {
		int from = pet.curveStart(), to = pet.maxLevel();
		double t = Math.max(0, Math.min(1, (level - from) / (double) Math.max(1, to - from)));
		Point a = pet.points().firstEntry().getValue(), b = pet.points().lastEntry().getValue();
		Map<String, double[]> wiki = WIKI_STATS.getOrDefault(id, Map.of());
		for (var s : a.stats().entrySet()) {
			double[] w = wiki.get(s.getKey());
			double av = w != null ? w[0] : s.getValue(), bv = w != null ? w[1] : b.stats().getOrDefault(s.getKey(), av);
			text = text.replace("{" + s.getKey() + "}", num(av + (bv - av) * t));
		}
		for (var w : wiki.entrySet()) text = text.replace("{" + w.getKey() + "}", num(w.getValue()[0] + (w.getValue()[1] - w.getValue()[0]) * t));
		for (int i = 0; i < a.other().size(); i++) {
			double av = a.other().get(i), bv = i < b.other().size() ? b.other().get(i) : av;
			text = text.replace("{" + i + "}", num(av + (bv - av) * t));
		}
		return text;
	}

	private static String num(double v) {
		double r = Math.round(v * 100) / 100.0;
		return r == Math.rint(r) ? String.valueOf((long) r) : String.valueOf(r);
	}

	private PetStats() {}
}
