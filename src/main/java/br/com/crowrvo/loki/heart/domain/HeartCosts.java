package br.com.crowrvo.loki.heart.domain;

import br.com.crowrvo.loki.heart.domain.HeartPage.Perk;
import br.com.crowrvo.loki.heart.domain.HeartPage.State;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class HeartCosts {
	public static final HeartCosts NONE = new HeartCosts(Map.of(), Map.of());
	private static final Pattern AMOUNT = Pattern.compile("^([\\d,]+) (.+)$");
	private static final Pattern PLACEHOLDER = Pattern.compile("\\{(stat\\w*)}");

	public record Formula(String name, int maxLevel, Object powder, Object cost, List<String> lore, Map<String, Object> stats) {}

	public record Step(String powder, long amount, boolean estimated) {}

	private final Map<String, Formula> perks;
	private final Map<String, String> powders;

	private HeartCosts(Map<String, Formula> perks, Map<String, String> powders) {
		this.perks = perks;
		this.powders = powders;
	}

	public static HeartCosts parse(HeartKind kind, String json) {
		if (json == null) return NONE;
		JsonObject root = JsonParser.parseString(json).getAsJsonObject().getAsJsonObject(kind == HeartKind.MOUNTAIN ? "hotm" : "hotf");
		if (root == null) return NONE;
		Map<String, String> powders = new HashMap<>();
		for (var e : root.getAsJsonObject("powders").entrySet()) {
			String line = TabWidgets.strip(e.getValue().getAsJsonObject().get("costLine").getAsString());
			int at = line.indexOf("{cost} ");
			powders.put(e.getKey(), at >= 0 ? line.substring(at + 7).strip() : e.getKey());
		}
		Map<String, Formula> perks = new LinkedHashMap<>();
		for (var e : root.getAsJsonObject("perks").entrySet()) {
			JsonObject p = e.getValue().getAsJsonObject();
			String name = p.get("name").getAsString();
			String cost = p.has("cost") ? p.get("cost").getAsString().strip() : "";
			List<String> lore = new ArrayList<>();
			if (p.has("lore")) for (var l : p.getAsJsonArray("lore")) if (l.isJsonPrimitive()) lore.add(l.getAsString());
			Map<String, Object> stats = new HashMap<>();
			for (var s : p.entrySet())
				if (s.getKey().startsWith("stat") && s.getValue().isJsonPrimitive()) stats.put(s.getKey(), read(s.getValue().getAsString()));
			perks.put(name, new Formula(name, p.get("maxLevel").getAsInt(), read(p.get("powder").getAsString()), cost.isEmpty() ? null : read(cost), List.copyOf(lore), stats));
		}
		return new HeartCosts(perks, powders);
	}

	public Formula formula(String name) {
		return perks.get(name);
	}

	public int current(Perk p) {
		return p.state() == State.LOCKED ? 0 : p.level()[0];
	}

	public int max(Perk p) {
		Formula f = perks.get(p.plainName());
		int lv = p.level()[1];
		return Math.max(f != null ? f.maxLevel : lv, lv);
	}

	public Step step(Perk p, int level) {
		Formula f = perks.get(p.plainName());
		Step seen = seen(p);
		int now = current(p);
		if (level == now && seen != null) return seen;
		if (level == 0) return null;
		String powder = seen != null && now > 0 ? seen.powder : null;
		if (f != null && eval(f.powder, level + 1, f.maxLevel) instanceof String s && powders.containsKey(s)) powder = powders.get(s);
		if (powder == null) return null;
		Double formula = f != null && eval(f.cost, level, f.maxLevel) instanceof Double d ? d : null;
		boolean calibrated = seen != null && now > 0;
		if (formula != null && (!calibrated || eval(f.cost, now, f.maxLevel) instanceof Double d && d - seen.amount >= 0 && d - seen.amount < 1))
			return new Step(powder, (long) Math.floor(formula), false);
		if (!calibrated || now + 2 <= 1) return null;
		double e = Math.log(seen.amount) / Math.log(now + 2);
		return new Step(powder, (long) Math.floor(Math.pow(level + 2, e)), true);
	}

	public record Total(Map<String, Long> need, boolean estimated, boolean unknown) {}

	public Total total(HeartTree tree) {
		Map<String, Long> need = new LinkedHashMap<>();
		boolean estimated = false, unknown = false;
		for (Perk p : tree.perks()) {
			int target = Math.min(tree.plan(p), max(p));
			for (int lv = current(p); lv < target; lv++) {
				Step s = step(p, lv);
				if (s == null) {
					unknown = true;
					break;
				}
				estimated |= s.estimated;
				need.merge(s.powder, s.amount, Long::sum);
			}
		}
		return new Total(need, estimated, unknown);
	}

	public List<String> effect(String perk, int level, int core) {
		Formula f = perks.get(perk);
		if (f == null || level < 1 || f.lore.isEmpty()) return List.of();
		Map<String, Double> vars = Map.of("level", (double) level, "maxLevel", (double) f.maxLevel, "potm", (double) core, "hotm", (double) core);
		List<String> out = new ArrayList<>();
		for (String line : f.lore) {
			Matcher m = PLACEHOLDER.matcher(line);
			StringBuilder sb = new StringBuilder();
			while (m.find()) {
				Object v = f.stats.containsKey(m.group(1)) ? eval(f.stats.get(m.group(1)), vars) : null;
				if (v == null) return List.of();
				m.appendReplacement(sb, Matcher.quoteReplacement(number(v)));
			}
			m.appendTail(sb);
			if (!sb.isEmpty() || !out.isEmpty()) out.add(sb.toString());
		}
		while (!out.isEmpty() && TabWidgets.strip(out.getLast()).isBlank()) out.removeLast();
		return out;
	}

	private static String number(Object v) {
		if (!(v instanceof Double d)) return String.valueOf(v).replace("\"", "");
		if (d == Math.rint(d)) return String.format(Locale.ROOT, "%,d", d.longValue());
		return java.math.BigDecimal.valueOf(d).setScale(2, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
	}

	public static long amount(String text) {
		String s = text.replace(",", "").strip().toLowerCase(Locale.ROOT);
		double k = s.endsWith("k") ? 1e3 : s.endsWith("m") ? 1e6 : s.endsWith("b") ? 1e9 : 1;
		if (k > 1) s = s.substring(0, s.length() - 1);
		try {
			return (long) (Double.parseDouble(s) * k);
		} catch (NumberFormatException e) {
			return 0;
		}
	}

	public static String compact(long n) {
		if (n >= 1_000_000) return String.format(Locale.ROOT, "%.2fM", n / 1e6);
		if (n >= 10_000) return String.format(Locale.ROOT, "%.1fk", n / 1e3);
		return String.format(Locale.ROOT, "%,d", n);
	}

	public static Step seen(Perk p) {
		List<String> lore = p.lore();
		for (int i = 0; i < lore.size() - 1; i++) {
			if (!TabWidgets.strip(lore.get(i)).strip().equals("Cost")) continue;
			Matcher m = AMOUNT.matcher(TabWidgets.strip(lore.get(i + 1)).strip());
			if (m.find()) return new Step(m.group(2), Long.parseLong(m.group(1).replace(",", "")), false);
		}
		return null;
	}

	static Object read(String src) {
		List<String> tokens = new ArrayList<>();
		Matcher m = Pattern.compile("\\(|\\)|\"[^\"]*\"|[^\\s()]+").matcher(src);
		while (m.find()) tokens.add(m.group());
		if (tokens.isEmpty()) return null;
		int[] at = {0};
		return node(tokens, at);
	}

	private static Object node(List<String> tokens, int[] at) {
		String t = tokens.get(at[0]++);
		if (!t.equals("(")) return t;
		List<Object> list = new ArrayList<>();
		while (at[0] < tokens.size() && !tokens.get(at[0]).equals(")")) list.add(node(tokens, at));
		at[0]++;
		return list;
	}

	static Object eval(Object node, int level, int maxLevel) {
		return eval(node, Map.of("level", (double) level, "maxLevel", (double) maxLevel));
	}

	static Object eval(Object node, Map<String, Double> vars) {
		if (node == null) return null;
		if (node instanceof String s) {
			if (vars.containsKey(s)) return vars.get(s);
			if (s.equals("true")) return true;
			if (s.equals("false")) return false;
			try {
				return Double.parseDouble(s);
			} catch (NumberFormatException e) {
				return s.startsWith(":") ? s.substring(1) : s;
			}
		}
		List<?> list = (List<?>) node;
		if (list.isEmpty()) return null;
		String op = String.valueOf(list.getFirst()).toLowerCase(Locale.ROOT);
		if (op.equals("if")) {
			Object c = eval(list.get(1), vars);
			if (Boolean.TRUE.equals(c)) return eval(list.get(2), vars);
			return list.size() > 3 ? eval(list.get(3), vars) : null;
		}
		List<Object> args = new ArrayList<>();
		for (int i = 1; i < list.size(); i++) args.add(eval(list.get(i), vars));
		if (op.equals("list.new")) return args;
		if (op.equals("list.at")) {
			if (!(args.get(0) instanceof List<?> l) || !(args.get(1) instanceof Double i) || i < 0 || i >= l.size()) return null;
			return l.get(i.intValue());
		}
		double[] n = new double[args.size()];
		for (int i = 0; i < n.length; i++) {
			if (!(args.get(i) instanceof Double d)) return op.equals("=") ? (Object) String.valueOf(args.get(0)).equals(String.valueOf(args.get(1))) : null;
			n[i] = d;
		}
		return switch (op) {
			case "+" -> {
				double s = 0;
				for (double v : n) s += v;
				yield s;
			}
			case "*" -> {
				double s = 1;
				for (double v : n) s *= v;
				yield s;
			}
			case "-" -> n.length == 1 ? -n[0] : n[0] - n[1];
			case "/" -> n[0] / n[1];
			case "pow" -> Math.pow(n[0], n[1]);
			case "lt" -> n[0] < n[1];
			case "gt" -> n[0] > n[1];
			case "=" -> n[0] == n[1];
			case "min" -> Math.min(n[0], n[1]);
			case "max" -> Math.max(n[0], n[1]);
			case "round" -> (double) Math.round(n[0]);
			case "floor" -> Math.floor(n[0]);
			case "id" -> n[0];
			case "round-decimals" -> Math.round(n[0] * Math.pow(10, n[1])) / Math.pow(10, n[1]);
			default -> null;
		};
	}
}
