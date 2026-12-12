package br.com.crowrvo.loki.packs.domain;

import br.com.crowrvo.loki.shared.skyblock.domain.Islands;

import java.util.Locale;
import java.util.Map;

public final class SkyIsland {
	private static final Map<String, String> IDS = Map.ofEntries(
			Map.entry("private island", "private_island"), Map.entry("garden", "garden"), Map.entry("hub", "hub"),
			Map.entry("dark auction", "dark_auction"), Map.entry("the farming islands", "the_barn"), Map.entry("the park", "the_park"),
			Map.entry("gold mine", "gold_mine"), Map.entry("deep caverns", "deep_caverns"), Map.entry("dwarven mines", "dwarven_mines"),
			Map.entry("crystal hollows", "crystal_hollows"), Map.entry("mineshaft", "mineshaft"), Map.entry("spider's den", "spiders_den"),
			Map.entry("the end", "the_end"), Map.entry("crimson isle", "crimson_isle"), Map.entry("kuudra", "kuudras_hollow"),
			Map.entry("jerry's workshop", "jerrys_workshop"), Map.entry("dungeon hub", "dungeon_hub"),
			Map.entry("backwater bayou", "backwater_bayou"), Map.entry("galatea", "galatea"));

	private SkyIsland() {}

	public static String of(String area) {
		if (area == null || area.isBlank()) return null;
		String a = area.strip().toLowerCase(Locale.ROOT);
		if (a.contains("catacombs") || a.equals("dungeon")) return "dungeon";
		if (Islands.in(Islands.RIFT, area)) return "the_rift";
		if (Islands.foraging(area) && !a.equals("the park")) return "galatea";
		return IDS.get(a);
	}
}
