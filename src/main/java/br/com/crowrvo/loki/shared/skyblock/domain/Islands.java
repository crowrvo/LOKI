package br.com.crowrvo.loki.shared.skyblock.domain;

import java.util.Set;

public final class Islands {
	public static final Set<String> MINING = Set.of("Dwarven Mines", "Crystal Hollows", "Gold Mine", "Deep Caverns", "Mineshaft",
			"Golemforge", "Copper Mine", "Iron Mine");
	public static final Set<String> GOLEMFORGE = Set.of("Golemforge", "Copper Mine", "Iron Mine");
	public static final Set<String> FORAGING = Set.of("Galatea", "Moonglade Marsh", "Torrhus Canyon", "Lunarise", "The Park");
	public static final Set<String> GARDEN = Set.of("Garden");
	public static final Set<String> RIFT = Set.of("The Rift", "Rift", "Wyld Woods", "Black Lagoon", "West Village", "Dreadfarm", "Village Plaza",
			"Living Cave", "Living Stillness", "Colosseum", "Stillgore", "Mountaintop", "The Mountaintop", "Enigma's Crib", "The Bastion", "Broken Cage",
			"Lagoon", "Leeches Lair", "Infested House", "Cake House", "Great Beanstalk", "Lonely Terrace", "Half-Eaten Cave", "Rose's End",
			"Time-Torn Isles", "Continuum", "Walk of Fame", "Fairylosophy Tower", "Photon Pathway", "Deja Vu Alley", "Rift Gallery", "Pumpgrotto",
			"Dolphin Trainer", "Shifted Tavern", "Murder House", "Book in a Book", "Barry Center", "Barrier Street", "Taylor's", "Otherside", "Mirrorverse");

	private Islands() {}

	public static boolean mining(String area) {
		return in(MINING, area);
	}

	public static boolean foraging(String area) {
		return in(FORAGING, area);
	}

	public static boolean dungeon(String area, String location) {
		return area != null && (area.startsWith("Catacombs") || area.equals("Dungeon"))
				|| location != null && location.contains("The Catacombs");
	}

	public static boolean in(Set<String> islands, String area) {
		return area != null && islands.stream().anyMatch(a -> area.regionMatches(true, 0, a, 0, a.length()));
	}
}
