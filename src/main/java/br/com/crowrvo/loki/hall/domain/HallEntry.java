package br.com.crowrvo.loki.hall.domain;

import java.util.Locale;

public enum HallEntry {
	STATS("Stats & Equipment", Group.SAGA, 0, "menu_character"),
	SKILLS("Your Skills", Group.SAGA, 'S', "menu_skills"),
	COLLECTIONS("Collections", Group.SAGA, 'C', "menu_collections"),
	RECIPES("Recipe Book", Group.SAGA, 'R', "hall/icon_recipe_book"),
	LEVELING("SkyBlock Leveling", Group.SAGA, 'L', "hall/icon_leveling"),
	QUESTS("Quests & Chapters", Group.SAGA, 'Q', "hall/icon_quests"),
	BESTIARY(null, Group.SAGA, 0, "menu_bestiary", "bestiary"),
	STORAGE("Storage", Group.VAULT, 'B', "menu_storage"),
	BAGS("Your Bags", Group.VAULT, 'G', "hall/icon_bags"),
	PETS("Pets", Group.VAULT, 'P', "menu_pets"),
	LOADOUTS("Loadouts", Group.VAULT, 'W', "hall/icon_loadouts"),
	CRAFTING("Crafting Table", Group.VAULT, 'V', "hall/icon_crafting_table"),
	BANK("Personal Bank", Group.VAULT, 0, "hall/icon_bank"),
	FAST_TRAVEL("Fast Travel", Group.WORLD, 'T', "menu_fast_travel"),
	CALENDAR("Calendar and Events", Group.WORLD, 'D', "menu_calendar"),
	PROFILES("Profile Management", Group.WORLD, 'O', "hall/icon_profile"),
	SETTINGS("Settings", Group.WORLD, 0, "menu_settings"),
	COOKIE("Booster Cookie", Group.WORLD, 0, "hall/icon_cookie"),
	ADVENT("Advent Calendar", Group.WORLD, 0, "hall/icon_advent"),
	HEART(null, Group.WORLD, 'K', "menu_heart_of_the_mountain", "hotm"),
	CODEX(null, Group.LOKI, 'X', "hall/icon_codex"),
	CRAFTS(null, Group.LOKI, 0, "hall/icon_crafts"),
	CHRONICLE(null, Group.LOKI, 0, "hall/icon_chronicle"),
	HUD(null, Group.LOKI, 0, "hall/icon_hud"),
	CONFIG(null, Group.LOKI, 0, "hall/icon_config"),
	MIRROR(null, Group.LOKI, 'M', "hall/icon_mirror"),
	CLOSE("Close", Group.WORLD, 0, "hall/icon_close");

	public enum Group {
		SAGA("Saga"), VAULT("Vault"), WORLD("World"), LOKI("Forge of Loki");

		public final String label;

		Group(String label) {
			this.label = label;
		}
	}

	public final String menuName;
	public final Group group;
	public final char key;
	public final String icon;
	public final String command;

	HallEntry(String menuName, Group group, int key, String icon) {
		this(menuName, group, key, icon, null);
	}

	HallEntry(String menuName, Group group, int key, String icon, String command) {
		this.menuName = menuName;
		this.group = group;
		this.key = (char) key;
		this.icon = icon;
		this.command = command;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public String label() {
		return switch (this) {
			case STATS -> "Hero";
			case SKILLS -> "Skills";
			case RECIPES -> "Recipes";
			case LEVELING -> "Level";
			case QUESTS -> "Quests";
			case BAGS -> "Bags";
			case CRAFTING -> "Craft";
			case BANK -> "Bank";
			case FAST_TRAVEL -> "Fast Travel";
			case CALENDAR -> "Calendar";
			case PROFILES -> "Profiles";
			case COOKIE -> "Cookie";
			case ADVENT -> "Advent";
			case HEART -> "Heart";
			default -> name().charAt(0) + name().substring(1).toLowerCase(Locale.ROOT).replace('_', ' ');
		};
	}

	public boolean inMenu() {
		return menuName != null;
	}

	public boolean matches(String plainName) {
		return menuName != null && (this == ADVENT ? plainName.startsWith(menuName) : plainName.equals(menuName) || plainName.equals(riftName()));
	}

	public String riftName() {
		return switch (this) {
			case STORAGE -> "Rift Storage";
			case QUESTS -> "Rift Guide";
			case FAST_TRAVEL -> "Back to Hub";
			default -> null;
		};
	}

	public static HallEntry of(String plainName) {
		for (HallEntry e : values()) if (e.matches(plainName)) return e;
		return null;
	}

	public static HallEntry byKey(char key) {
		char k = Character.toUpperCase(key);
		for (HallEntry e : values()) if (e.key == k) return e;
		return null;
	}
}
