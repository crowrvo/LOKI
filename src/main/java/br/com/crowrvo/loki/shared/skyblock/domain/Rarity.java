package br.com.crowrvo.loki.shared.skyblock.domain;

import java.util.List;

public enum Rarity {
	COMMON(0xFFFFFF), UNCOMMON(0x55FF55), RARE(0x5555FF), EPIC(0xAA00AA), LEGENDARY(0xFFAA00), MYTHIC(0xFF55FF),
	DIVINE(0x55FFFF), SPECIAL(0xFF5555), VERY_SPECIAL(0xFF5555), ULTIMATE(0xAA0000), ADMIN(0xAA0000);

	private static final List<Rarity> BY_LENGTH = List.of(VERY_SPECIAL, UNCOMMON, LEGENDARY, ULTIMATE, SPECIAL, COMMON, MYTHIC,
			DIVINE, ADMIN, EPIC, RARE);

	public final int rgb;

	Rarity(int rgb) {
		this.rgb = rgb;
	}

	public static Rarity of(List<String> lore) {
		int seen = 0;
		for (int i = lore.size() - 1; i >= 0 && seen < 3; i--) {
			String line = lore.get(i).replaceAll("§.", "").strip();
			if (line.isEmpty()) continue;
			seen++;
			if (line.startsWith("a ")) line = line.substring(2);
			line = line.replace("SHINY ", "");
			for (Rarity r : BY_LENGTH) {
				String name = r.name().replace('_', ' ');
				if (line.startsWith(name) && (line.length() == name.length() || line.charAt(name.length()) == ' ')) return r;
			}
		}
		return null;
	}
}
