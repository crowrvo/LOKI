package br.com.crowrvo.loki.codex.domain;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

public final class NeuData {
	public static final String COINS = "SKYBLOCK_COIN";

	public record Location(String island, int x, int y, int z) {}

	public record Item(String id, String itemId, int damage, String name, List<String> lore, String nbt, String crafttext, String wiki, Location location) {
		public String plainName() {
			return strip(name.isEmpty() ? id : name);
		}
	}

	public record Stack(String id, double amount, String chance) {
		public Stack(String id, double amount) {
			this(id, amount, "");
		}
	}

	public enum Type { CRAFTING, FORGE, NPC_SHOP, TRADE, KAT, DROPS }

	public record Recipe(Type type, List<Stack> inputs, List<Stack> outputs, String extra, List<String> notes) {
		public Stack output() {
			return outputs.getFirst();
		}
	}

	public static void read(JsonObject o, Map<String, Item> items, List<Recipe> recipes) {
		String id = str(o, "internalname");
		if (id.isEmpty()) return;
		List<String> lore = new ArrayList<>();
		if (o.has("lore")) for (JsonElement l : o.getAsJsonArray("lore")) lore.add(l.getAsString());
		String crafttext = str(o, "crafttext");
		items.put(id, new Item(id, str(o, "itemid"), o.has("damage") ? o.get("damage").getAsInt() : 0,
				str(o, "displayname"), lore, str(o, "nbttag"), crafttext, wiki(o), location(o)));

		if (o.has("recipe") && o.get("recipe").isJsonObject()) recipes.add(crafting(o.getAsJsonObject("recipe"), id, crafttext));
		if (!o.has("recipes")) return;
		for (JsonElement el : o.getAsJsonArray("recipes")) {
			if (!el.isJsonObject()) continue;
			JsonObject r = el.getAsJsonObject();
			switch (str(r, "type")) {
				case "crafting" -> recipes.add(crafting(r, id, crafttext));
				case "forge" -> recipes.add(new Recipe(Type.FORGE, stacks(r.getAsJsonArray("inputs")),
						List.of(new Stack(r.has("overrideOutputId") ? str(r, "overrideOutputId") : id, count(r))),
						duration(r.has("duration") ? r.get("duration").getAsLong() : 0), List.of()));
				case "npc_shop" -> {
					Stack result = stack(str(r, "result"));
					if (result != null) recipes.add(new Recipe(Type.NPC_SHOP, stacks(r.getAsJsonArray("cost")), List.of(result), id, List.of()));
				}
				case "trade" -> {
					Stack cost = stack(str(r, "cost")), result = stack(str(r, "result"));
					if (cost != null && result != null) recipes.add(new Recipe(Type.TRADE, List.of(cost), List.of(result), "", List.of()));
				}
				case "katgrade" -> {
					List<Stack> in = new ArrayList<>();
					Stack pet = stack(str(r, "input")), out = stack(str(r, "output"));
					if (pet == null || out == null) continue;
					in.add(pet);
					in.addAll(stacks(r.getAsJsonArray("items")));
					if (r.has("coins")) in.add(new Stack(COINS, r.get("coins").getAsDouble()));
					recipes.add(new Recipe(Type.KAT, in, List.of(out), duration(r.has("time") ? r.get("time").getAsLong() : 0), List.of()));
				}
				case "drops" -> {
					List<Stack> drops = new ArrayList<>();
					for (JsonElement d : r.getAsJsonArray("drops")) {
						if (!d.isJsonObject()) continue;
						Stack s = stack(str(d.getAsJsonObject(), "id"));
						if (s != null) drops.add(new Stack(s.id(), s.amount(), str(d.getAsJsonObject(), "chance")));
					}
					List<String> notes = new ArrayList<>();
					if (r.has("extra")) for (JsonElement e : r.getAsJsonArray("extra")) notes.add(e.getAsString());
					if (!drops.isEmpty()) recipes.add(new Recipe(Type.DROPS, List.of(new Stack(id, 1)), drops, str(r, "name"), notes));
				}
				default -> { }
			}
		}
	}

	private static Recipe crafting(JsonObject r, String id, String crafttext) {
		List<Stack> grid = new ArrayList<>(9);
		for (String row : new String[] {"A", "B", "C"}) {
			for (int c = 1; c <= 3; c++) grid.add(stack(str(r, row + c)));
		}
		String out = r.has("overrideOutputId") ? str(r, "overrideOutputId") : id;
		return new Recipe(Type.CRAFTING, grid, List.of(new Stack(out, count(r))), crafttext, List.of());
	}

	private static int count(JsonObject r) {
		return r.has("count") ? r.get("count").getAsInt() : 1;
	}

	private static List<Stack> stacks(JsonArray arr) {
		List<Stack> out = new ArrayList<>();
		if (arr == null) return out;
		for (JsonElement e : arr) {
			Stack s = stack(e.getAsString());
			if (s != null) out.add(s);
		}
		return out;
	}

	static Stack stack(String raw) {
		if (raw == null || raw.isBlank()) return null;
		int i = raw.lastIndexOf(':');
		if (i > 0) {
			try {
				return new Stack(raw.substring(0, i), Double.parseDouble(raw.substring(i + 1)));
			} catch (NumberFormatException ignored) { }
		}
		return new Stack(raw, 1);
	}

	static String duration(long s) {
		if (s <= 0) return "";
		long d = s / 86400, h = s % 86400 / 3600, m = s % 3600 / 60;
		StringBuilder b = new StringBuilder();
		if (d > 0) b.append(d).append("d ");
		if (h > 0) b.append(h).append("h ");
		if (m > 0 || b.isEmpty()) b.append(m).append("m");
		return b.toString().trim();
	}

	private static final Pattern NEU_DAMAGE = Pattern.compile("^([A-Z_]+)-(\\d+)$");

	public static String neuId(String hypixelId) {
		return hypixelId.replace(':', '-');
	}

	public static String hypixelId(String neuId) {
		return NEU_DAMAGE.matcher(neuId).replaceFirst("$1:$2");
	}

	public static String strip(String legacy) {
		return legacy.replaceAll("§.", "");
	}

	private static final String WIKI = "hypixelskyblock.minecraft.wiki/w/";

	private static Location location(JsonObject o) {
		if (!o.has("island") || !o.has("x") || !o.has("y") || !o.has("z")) return null;
		return new Location(str(o, "island"), (int) Math.floor(o.get("x").getAsDouble()), (int) Math.floor(o.get("y").getAsDouble()), (int) Math.floor(o.get("z").getAsDouble()));
	}

	private static String wiki(JsonObject o) {
		if (!o.has("info") || !o.get("info").isJsonArray()) return "";
		for (JsonElement e : o.getAsJsonArray("info")) {
			String url = e.isJsonPrimitive() ? e.getAsString() : "";
			int at = url.indexOf(WIKI);
			if (at >= 0) return URLDecoder.decode(url.substring(at + WIKI.length()), StandardCharsets.UTF_8).replace('_', ' ');
		}
		return "";
	}

	private static String str(JsonObject o, String k) {
		JsonElement e = o.get(k);
		return e != null && e.isJsonPrimitive() ? e.getAsString() : "";
	}

	private NeuData() {}
}
