package br.com.crowrvo.loki.hud.domain;

public enum HudElement {
	HEALTH("Vitality, Defense & Health", 360, 24),
	DEFENSE("Defense & Speed", 90, 9),
	MANA("Mana, Fuel & Water", 316, 24),
	GAUGES("Air & Pressure", 154, 19),
	RIFT_TIME("Rift Time", 180, 9),
	TEMPERATURE("Cold / Heat", 11, 64),
	EXPERIENCE("Experience", 182, 22),
	CHARACTER("Character", 100, 34),
	QUESTS("Quests", 110, 80),
	PINS("Pinned crafts", 130, 70),
	PARTY("Party", 128, 80),
	SLAYER("Slayer", 150, 70),
	GARDEN("Garden", 160, 90),
	RIFT("Rift", 150, 70),
	TARGET("Target", 180, 31),
	DIALOGUE("NPC Dialogue", 280, 66),
	SKILL_XP("Skill XP", 180, 41),
	DUNGEON_MAP("Dungeon Map", 120, 128);

	public final String label;
	public final int width, height;

	HudElement(String label, int width, int height) {
		this.label = label;
		this.width = width;
		this.height = height;
	}

	@Override
	public String toString() {
		return label;
	}
}
