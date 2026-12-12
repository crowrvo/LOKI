package br.com.crowrvo.loki.party.domain;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record DungeonTeam(Map<String, Slot> slots) {
	public static final DungeonTeam EMPTY = new DungeonTeam(Map.of());

	public record Slot(String dungeonClass, String level, boolean dead, String health) {
		public String line() {
			String cls = dead ? "§c" + dungeonClass + " §8DEAD" : "§d" + dungeonClass + (level.isEmpty() ? "" : " " + level);
			return health == null || dead ? cls : cls + " §8· " + health;
		}
	}

	private static final Pattern TAB = Pattern.compile("^\\[\\d+] (?:\\[[^]]+] )?(\\w{1,16})(?: \\S{1,2})? \\((\\w+)(?: ([IVXL]+|\\d+))?\\)$");
	private static final Pattern SIDEBAR = Pattern.compile("^\\[([HMBAT])] (\\w{1,16}) (.+)$");
	private static final Map<String, String> LETTERS = Map.of("H", "Healer", "M", "Mage", "B", "Berserk", "A", "Archer", "T", "Tank");

	public static DungeonTeam read(List<String> tab, List<String> sidebar) {
		Map<String, Slot> out = new HashMap<>();
		for (String line : tab) {
			Matcher m = TAB.matcher(strip(line));
			if (!m.matches() || m.group(2).equalsIgnoreCase("EMPTY")) continue;
			boolean dead = m.group(2).equalsIgnoreCase("DEAD");
			out.put(key(m.group(1)), new Slot(dead ? "" : m.group(2), m.group(3) == null ? "" : m.group(3), dead, null));
		}
		for (String line : sidebar) {
			Matcher m = SIDEBAR.matcher(strip(line));
			if (!m.matches()) continue;
			String rest = m.group(3).strip();
			boolean dead = rest.equalsIgnoreCase("DEAD");
			if (!dead && !rest.endsWith("❤")) continue;
			Slot old = out.get(key(m.group(2)));
			String cls = old != null && !old.dungeonClass().isEmpty() ? old.dungeonClass() : LETTERS.get(m.group(1));
			out.put(key(m.group(2)), new Slot(cls, old == null ? "" : old.level(), dead || old != null && old.dead(), dead ? null : healthColor(line) + rest));
		}
		return out.isEmpty() ? EMPTY : new DungeonTeam(Map.copyOf(out));
	}

	public Slot of(String name) {
		return slots.get(key(name));
	}

	private static String healthColor(String legacy) {
		char color = 'a';
		int end = legacy.lastIndexOf('❤');
		for (int i = 0; i + 2 < end; i++)
			if (legacy.charAt(i) == '§' && "0123456789abcdef".indexOf(legacy.charAt(i + 1)) >= 0 && Character.isDigit(legacy.charAt(i + 2))) color = legacy.charAt(i + 1);
		return "§" + color;
	}

	private static String key(String name) {
		return name.toLowerCase(Locale.ROOT);
	}

	private static String strip(String legacy) {
		return legacy.replaceAll("§.", "").strip();
	}
}
