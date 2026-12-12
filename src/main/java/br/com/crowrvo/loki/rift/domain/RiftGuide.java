package br.com.crowrvo.loki.rift.domain;

import br.com.crowrvo.loki.shared.skyblock.domain.MenuSlot;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public record RiftGuide(List<Zone> zones) {
	public static final RiftGuide EMPTY = new RiftGuide(List.of());

	private static final Map<String, String> NAMES = Map.of("wyld_woods", "Wyld Woods", "black_lagoon", "Black Lagoon",
			"west_village", "West Village", "dreadfarm", "Dreadfarm", "village_plaza", "Village Plaza", "living_cave", "Living Cave",
			"colosseum", "Colosseum", "stillgore_chateau", "Stillgore Château", "mountaintop", "The Mountaintop");

	private static final Map<String, String> PLACES = places();

	public record Task(String id, String name, String description) {}

	public record Zone(String key, String name, List<Task> tasks) {
		public long done(Set<String> done) {
			return tasks.stream().filter(t -> done.contains(t.id())).count();
		}
	}

	private static Map<String, String> places() {
		Map<String, String> m = new LinkedHashMap<>();
		for (String p : List.of("Wyld Woods", "Enigma's Crib", "Broken Cage", "Shifted Tavern", "Pumpgrotto", "The Bastion", "Otherside",
				"Wizard Tower", "Rift Gallery Entrance", "Rift Gallery")) m.put(p, "wyld_woods");
		for (String p : List.of("Black Lagoon", "Lagoon Cave", "Lagoon Hut", "Leeches Lair")) m.put(p, "black_lagoon");
		for (String p : List.of("West Village", "Dolphin Trainer", "Cake House", "Infested House", "Mirrorverse")) m.put(p, "west_village");
		m.put("Dreadfarm", "dreadfarm");
		for (String p : List.of("Village Plaza", "Taylor's", "Half-Eaten Cave", "Murder House", "Book in a Book", "Barry Center", "Barry HQ",
				"Barrier Street", "Photon Pathway", "Lonely Terrace")) m.put(p, "village_plaza");
		for (String p : List.of("Living Cave", "Living Stillness")) m.put(p, "living_cave");
		m.put("Colosseum", "colosseum");
		for (String p : List.of("Stillgore", "Oubliette")) m.put(p, "stillgore_chateau");
		for (String p : List.of("Mountaintop", "Continuum", "Time-Torn Isles", "Wizardman Bureau", "Walk of Fame", "Trial Grounds"))
			m.put(p, "mountaintop");
		return m;
	}

	public static RiftGuide parse(String json) {
		JsonObject root = JsonParser.parseString(json).getAsJsonObject();
		List<Zone> zones = new ArrayList<>();
		for (var e : root.entrySet()) {
			List<Task> tasks = new ArrayList<>(), nested = new ArrayList<>();
			for (JsonElement t : e.getValue().getAsJsonArray()) {
				JsonObject o = t.getAsJsonObject();
				if (o.has("tasks")) o.getAsJsonArray("tasks").forEach(s -> add(nested, s.getAsJsonObject()));
				else add(tasks, o);
			}
			tasks.addAll(nested);
			zones.add(new Zone(e.getKey(), NAMES.getOrDefault(e.getKey(), e.getKey()), List.copyOf(tasks)));
		}
		return new RiftGuide(List.copyOf(zones));
	}

	private static void add(List<Task> out, JsonObject o) {
		if (!o.has("id") || !o.has("name")) return;
		out.add(new Task(o.get("id").getAsString(), o.get("name").getAsString(), o.has("description") ? o.get("description").getAsString() : ""));
	}

	public static String zoneAt(Collection<String> places) {
		for (String line : places) {
			String plain = TabWidgets.strip(line).toLowerCase(Locale.ROOT);
			for (var e : PLACES.entrySet()) if (plain.contains(e.getKey().toLowerCase(Locale.ROOT))) return e.getValue();
		}
		return null;
	}

	public Zone zone(String key) {
		return zones.stream().filter(z -> z.key().equals(key)).findFirst().orElse(null);
	}

	public Task byName(String name) {
		String n = name.strip().toLowerCase(Locale.ROOT);
		for (Zone z : zones) for (Task t : z.tasks()) if (t.name().toLowerCase(Locale.ROOT).equals(n)) return t;
		return null;
	}

	public List<Task> pending(Zone zone, Set<String> done) {
		return zone.tasks().stream().filter(t -> !done.contains(t.id())).toList();
	}

	public Map<String, Boolean> read(String title, List<MenuSlot> slots) {
		Map<String, Boolean> out = new LinkedHashMap<>();
		if (!title.contains("Rift Guide")) return out;
		for (MenuSlot s : slots) {
			Task t = byName(TabWidgets.strip(s.name()));
			if (t == null) continue;
			String lore = TabWidgets.strip(String.join("\n", s.lore())).toUpperCase(Locale.ROOT);
			boolean not = lore.contains("INCOMPLETE") || lore.contains("NOT COMPLETE") || lore.contains("✖");
			out.put(t.id(), !not && (lore.contains("COMPLETE") || lore.contains("✔")));
		}
		return out;
	}

	public List<String> lines(Zone zone, Set<String> done, int max) {
		List<String> out = new ArrayList<>();
		out.add("§dRift Guide §7· §f" + zone.name() + " §7(" + zone.done(done) + "/" + zone.tasks().size() + ")");
		List<Task> left = pending(zone, done);
		if (left.isEmpty()) out.add("§a✔ §fEverything here is done");
		for (int i = 0; i < Math.min(max, left.size()); i++) out.add("§e• §f" + left.get(i).name());
		return out;
	}
}
