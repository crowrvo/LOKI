package br.com.crowrvo.loki.fishing.domain;

import java.util.List;

public final class SeaCreatures {
	public enum Rarity {LEGENDARY, MYTHIC}

	public record Creature(String name, Rarity rarity, boolean doubleHook) {}

	private record Cue(String phrase, String name, Rarity rarity) {}

	private static final List<Cue> CUES = List.of(
			new Cue("Thunder emerges", "Thunder", Rarity.MYTHIC),
			new Cue("Lord Jawbus has arrived", "Lord Jawbus", Rarity.MYTHIC),
			new Cue("Ragnarok is here", "Ragnarok", Rarity.MYTHIC),
			new Cue("Titanoboa surfaces", "Titanoboa", Rarity.MYTHIC),
			new Cue("Wiki Tiki", "Wiki Tiki", Rarity.MYTHIC),
			new Cue("The Sea Emperor arises", "Sea Emperor", Rarity.LEGENDARY),
			new Cue("Water Hydra has come to test your strength", "Water Hydra", Rarity.LEGENDARY),
			new Cue("Phantom Fisher has come to haunt you", "Phantom Fisher", Rarity.LEGENDARY),
			new Cue("manifestation of death himself", "Grim Reaper", Rarity.LEGENDARY),
			new Cue("Great White Shark has tracked your scent", "Great White Shark", Rarity.LEGENDARY),
			new Cue("What is this creature!?", "Yeti", Rarity.LEGENDARY),
			new Cue("A Reindrake forms from the depths", "Reindrake", Rarity.LEGENDARY),
			new Cue("A Plhlegblast appeared", "Plhlegblast", Rarity.LEGENDARY),
			new Cue("Abyssal Miner breaks out of the water", "Abyssal Miner", Rarity.LEGENDARY),
			new Cue("It's a Blue Ringed Octopus", "Blue Ringed Octopus", Rarity.LEGENDARY),
			new Cue("Fiery Scuttler inconspicuously waddles", "Fiery Scuttler", Rarity.LEGENDARY));

	private boolean doubleHook;
	private long doubleHookAt;

	public Creature read(String legacy, long now) {
		String plain = legacy.replaceAll("§x(§[0-9a-fA-F]){6}", "").replaceAll("§.", "").strip();
		if (plain.startsWith("It's a Double Hook!") || plain.startsWith("Double Hook!")) {
			doubleHook = true;
			doubleHookAt = now;
			return null;
		}
		for (Cue cue : CUES) {
			if (!plain.contains(cue.phrase)) continue;
			boolean hooked = doubleHook && now - doubleHookAt < 3000;
			doubleHook = false;
			return new Creature(cue.name, cue.rarity, hooked);
		}
		return null;
	}
}
