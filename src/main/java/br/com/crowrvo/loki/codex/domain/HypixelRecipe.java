package br.com.crowrvo.loki.codex.domain;

import br.com.crowrvo.loki.codex.domain.NeuData.Recipe;
import br.com.crowrvo.loki.codex.domain.NeuData.Stack;
import br.com.crowrvo.loki.codex.domain.NeuData.Type;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class HypixelRecipe {
	private static final int[] GRID = {10, 11, 12, 19, 20, 21, 28, 29, 30};
	private static final String[] CELLS = {"A1", "A2", "A3", "B1", "B2", "B3", "C1", "C2", "C3"};
	private static final int STATION = 23, RESULT = 25;
	public static final String SOURCE = "Seen on Hypixel";

	private static final Pattern COST = Pattern.compile("^(?:(\\d[\\d,]*)x )?(.+?)(?: x(\\d[\\d,]*))?$");
	private static final Pattern COINS = Pattern.compile("^(\\d[\\d,]*) Coins?$");

	public record Cell(String id, int count, String name) {}

	public static Recipe read(Map<Integer, Cell> slots) {
		Cell station = slots.get(STATION), result = slots.get(RESULT);
		if (station == null || !NeuData.strip(station.name()).equals("Crafting Table") || result == null || result.id() == null) return null;
		List<Stack> grid = new ArrayList<>(9);
		boolean any = false;
		for (int slot : GRID) {
			Cell c = slots.get(slot);
			if (c == null || c.id() == null) {
				grid.add(null);
				continue;
			}
			grid.add(new Stack(c.id(), c.count()));
			any = true;
		}
		return any ? new Recipe(Type.CRAFTING, grid, List.of(new Stack(result.id(), Math.max(1, result.count()))), SOURCE, List.of()) : null;
	}

	public static List<Stack> shopCost(List<String> lore, Function<String, String> idByName) {
		int at = lore.indexOf("Cost");
		if (at < 0) return null;
		List<Stack> out = new ArrayList<>();
		for (int i = at + 1; i < lore.size() && !lore.get(i).isBlank(); i++) {
			String line = lore.get(i).strip();
			Matcher coins = COINS.matcher(line);
			if (coins.matches()) {
				out.add(new Stack(NeuData.COINS, number(coins.group(1))));
				continue;
			}
			Matcher m = COST.matcher(line);
			String id = m.matches() ? idByName.apply(m.group(2)) : null;
			if (id == null) return null;
			out.add(new Stack(id, m.group(1) != null ? number(m.group(1)) : m.group(3) != null ? number(m.group(3)) : 1));
		}
		return out.isEmpty() ? null : out;
	}

	private static long number(String s) {
		return Long.parseLong(s.replace(",", ""));
	}

	public static JsonObject shopJson(Recipe r) {
		JsonObject o = new JsonObject();
		o.addProperty("type", "npc_shop");
		o.addProperty("npc", r.extra());
		o.addProperty("count", (int) r.output().amount());
		var cost = new com.google.gson.JsonArray();
		for (Stack s : r.inputs()) cost.add(s.id() + ":" + (long) s.amount());
		o.add("cost", cost);
		return o;
	}

	public static JsonObject toJson(Recipe r) {
		JsonObject o = new JsonObject();
		for (int i = 0; i < 9; i++) {
			Stack s = r.inputs().get(i);
			o.addProperty(CELLS[i], s == null ? "" : s.id() + ":" + (long) s.amount());
		}
		o.addProperty("count", (int) r.output().amount());
		return o;
	}

	public static Recipe fromJson(String id, JsonObject o) {
		if (o.has("type") && o.get("type").getAsString().equals("npc_shop")) {
			List<Stack> cost = new ArrayList<>();
			o.getAsJsonArray("cost").forEach(e -> cost.add(NeuData.stack(e.getAsString())));
			return new Recipe(Type.NPC_SHOP, cost, List.of(new Stack(id, o.has("count") ? o.get("count").getAsInt() : 1)), o.get("npc").getAsString(), List.of(SOURCE));
		}
		List<Stack> grid = new ArrayList<>(9);
		for (String cell : CELLS) grid.add(o.has(cell) ? NeuData.stack(o.get(cell).getAsString()) : null);
		int count = o.has("count") ? o.get("count").getAsInt() : 1;
		return new Recipe(Type.CRAFTING, grid, List.of(new Stack(id, count)), SOURCE, List.of());
	}

	private HypixelRecipe() {}
}
