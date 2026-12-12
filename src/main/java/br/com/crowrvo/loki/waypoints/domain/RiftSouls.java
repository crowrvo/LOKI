package br.com.crowrvo.loki.waypoints.domain;

import br.com.crowrvo.loki.waypoints.domain.FairySouls.Soul;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public record RiftSouls(List<Spot> enigma, List<Spot> montezuma) {
	public static final RiftSouls EMPTY = new RiftSouls(List.of(), List.of());

	public enum Kind {ENIGMA, MONTEZUMA}

	public record Spot(Kind kind, String name, Soul soul) {}

	public static RiftSouls parse(String json) {
		JsonObject root = JsonParser.parseString(json).getAsJsonObject();
		return new RiftSouls(spots(root, "enigma", Kind.ENIGMA), spots(root, "montezuma", Kind.MONTEZUMA));
	}

	private static List<Spot> spots(JsonObject root, String key, Kind kind) {
		List<Spot> out = new ArrayList<>();
		if (!root.has(key)) return out;
		for (JsonElement e : root.getAsJsonArray(key)) {
			JsonArray a = e.getAsJsonArray();
			Soul soul = new Soul("RIFT_" + kind, (int) Math.floor(a.get(1).getAsDouble()), (int) Math.floor(a.get(2).getAsDouble()),
					(int) Math.floor(a.get(3).getAsDouble()));
			out.add(new Spot(kind, a.get(0).getAsString(), soul));
		}
		return List.copyOf(out);
	}

	public List<Spot> of(Kind kind) {
		return kind == Kind.ENIGMA ? enigma : montezuma;
	}

	public static Kind found(String plain) {
		String p = plain.toLowerCase(Locale.ROOT);
		if (p.contains("enigma soul") && (p.contains("found") || p.contains("unlocked") || p.startsWith("soul!"))) return Kind.ENIGMA;
		if (p.contains("montezuma") && (p.contains("found") || p.contains("piece") || p.contains("fragment"))) return Kind.MONTEZUMA;
		return null;
	}
}
