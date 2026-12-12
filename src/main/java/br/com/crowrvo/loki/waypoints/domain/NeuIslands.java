package br.com.crowrvo.loki.waypoints.domain;

import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class NeuIslands {
	public record Island(String name, String warp, List<String> areas) {}

	private static final Map<String, Island> ISLANDS = Map.ofEntries(
			Map.entry("hub", new Island("Hub", "hub", List.of("Hub"))),
			Map.entry("dynamic", new Island("Private Island", "home", List.of("Private Island"))),
			Map.entry("garden", new Island("Garden", "garden", List.of("Garden"))),
			Map.entry("farming_1", new Island("The Farming Islands", "barn", List.of("The Farming Islands"))),
			Map.entry("foraging_1", new Island("The Park", "park", List.of("The Park"))),
			Map.entry("foraging_2", new Island("Galatea", "galatea", List.of("Galatea", "Moonglade Marsh", "Torrhus Canyon", "Lunarise"))),
			Map.entry("foraging_3", new Island("Galatea", "galatea", List.of("Galatea", "Moonglade Marsh", "Torrhus Canyon", "Lunarise"))),
			Map.entry("lotus_atoll", new Island("Lotus Atoll", null, List.of("Lotus Atoll"))),
			Map.entry("safari", new Island("Safari", null, List.of("Safari"))),
			Map.entry("combat_1", new Island("Spider's Den", "spider", List.of("Spider's Den"))),
			Map.entry("combat_3", new Island("The End", "end", List.of("The End"))),
			Map.entry("crimson_isle", new Island("Crimson Isle", "isle", List.of("Crimson Isle"))),
			Map.entry("mining_1", new Island("Gold Mine", "gold", List.of("Gold Mine", "Golemforge", "Copper Mine", "Iron Mine"))),
			Map.entry("mining_2", new Island("Deep Caverns", "deep", List.of("Deep Caverns"))),
			Map.entry("mining_3", new Island("Dwarven Mines", "mines", List.of("Dwarven Mines"))),
			Map.entry("crystal_hollows", new Island("Crystal Hollows", "ch", List.of("Crystal Hollows"))),
			Map.entry("winter", new Island("Jerry's Workshop", null, List.of("Jerry's Workshop"))),
			Map.entry("dungeon_hub", new Island("Dungeon Hub", "dh", List.of("Dungeon Hub"))),
			Map.entry("fishing_1", new Island("Backwater Bayou", "backwater", List.of("Backwater Bayou"))),
			Map.entry("rift", new Island("The Rift", null, List.of("The Rift"))));

	public static Island of(String id) {
		Island known = ISLANDS.get(id);
		if (known != null) return known;
		String name = id == null || id.isEmpty() ? "Unknown island" : Character.toUpperCase(id.charAt(0)) + id.substring(1).replace('_', ' ');
		return new Island(name, null, List.of(name));
	}

	public static boolean on(String id, String area, boolean rift) {
		if ("rift".equals(id)) return rift;
		if (area == null) return false;
		String a = area.strip().toLowerCase(Locale.ROOT);
		return of(id).areas().stream().anyMatch(n -> a.equals(n.toLowerCase(Locale.ROOT)));
	}

	private NeuIslands() {}
}
