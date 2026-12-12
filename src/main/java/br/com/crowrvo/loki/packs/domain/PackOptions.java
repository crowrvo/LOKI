package br.com.crowrvo.loki.packs.domain;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class PackOptions {
	public record Option(String id, String title, String tab, List<String> choices, String fallback) {
		public boolean toggle() {
			return choices.isEmpty();
		}
	}

	private final Map<String, Map<String, Option>> options = new LinkedHashMap<>();
	private final Map<String, Map<String, String>> chosen = new LinkedHashMap<>();

	public void define(String pack, JsonArray config) {
		Map<String, Option> found = new LinkedHashMap<>();
		walk(config, "", found);
		options.put(pack, found);
	}

	public void choose(String pack, String id, String value) {
		chosen.computeIfAbsent(pack, k -> new LinkedHashMap<>()).put(id, value);
	}

	public Map<String, Map<String, String>> chosen() {
		return chosen;
	}

	public Map<String, Map<String, Option>> options() {
		return options;
	}

	public String value(String pack, String id) {
		String picked = chosen.getOrDefault(pack, Map.of()).get(id);
		if (picked != null) return picked;
		Option o = options.getOrDefault(pack, Map.of()).get(id);
		return o == null ? null : o.fallback;
	}

	public boolean test(String pack, String id, String expected) {
		String v = value(pack, id);
		return expected == null ? "true".equals(v) : expected.equals(v);
	}

	private static void walk(JsonArray list, String tab, Map<String, Option> out) {
		for (JsonElement e : list) {
			if (!e.isJsonObject()) continue;
			JsonObject o = e.getAsJsonObject();
			String type = string(o, "type");
			if ("tab".equals(type) && o.has("options") && o.get("options").isJsonArray()) {
				walk(o.getAsJsonArray("options"), title(o), out);
				continue;
			}
			String id = string(o, "id");
			if (id == null) continue;
			if ("boolean".equals(type)) {
				out.put(id, new Option(id, title(o), tab, List.of(), String.valueOf(o.has("default") && o.get("default").getAsBoolean())));
			} else if ("dropdown".equals(type) && o.has("options")) {
				List<String> choices = new ArrayList<>();
				for (JsonElement c : o.getAsJsonArray("options")) {
					if (c.isJsonObject() && c.getAsJsonObject().has("value")) choices.add(c.getAsJsonObject().get("value").getAsString());
				}
				if (choices.isEmpty()) continue;
				String fallback = o.has("default") ? o.get("default").getAsString() : choices.getFirst();
				out.put(id, new Option(id, title(o), tab, List.copyOf(choices), fallback));
			}
		}
	}

	private static String title(JsonObject o) {
		JsonElement t = o.get("title");
		if (t == null) return "";
		if (t.isJsonPrimitive()) return t.getAsString();
		StringBuilder sb = new StringBuilder();
		flatten(t, sb);
		return sb.toString().strip();
	}

	private static void flatten(JsonElement e, StringBuilder sb) {
		if (e.isJsonPrimitive()) sb.append(e.getAsString());
		else if (e.isJsonArray()) e.getAsJsonArray().forEach(c -> flatten(c, sb));
		else if (e.isJsonObject()) {
			JsonObject o = e.getAsJsonObject();
			if (o.has("text") && !o.has("font")) sb.append(o.get("text").getAsString());
			if (o.has("extra")) flatten(o.get("extra"), sb);
		}
	}

	private static String string(JsonObject o, String key) {
		JsonElement e = o.get(key);
		return e != null && e.isJsonPrimitive() ? e.getAsString() : null;
	}
}
