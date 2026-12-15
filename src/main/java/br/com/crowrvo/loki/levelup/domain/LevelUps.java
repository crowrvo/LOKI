package br.com.crowrvo.loki.levelup.domain;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class LevelUps {
	public enum Kind {SKILL, COLLECTION, GARDEN, BESTIARY}

	public record LevelUp(Kind kind, String name, String from, String to) {
		public boolean milestone() {
			int n = number(to);
			return kind != Kind.BESTIARY && n >= 50 || n > 0 && n % 10 == 0;
		}
	}

	private static final Pattern BESTIARY = Pattern.compile("^(\\d+)➡(\\d+)$");

	public static boolean bestiaryHeader(String legacy) {
		return plain(legacy).equals("BESTIARY MILESTONE");
	}

	public static LevelUp bestiary(String legacy) {
		Matcher m = BESTIARY.matcher(plain(legacy));
		return m.matches() ? new LevelUp(Kind.BESTIARY, "Bestiary", m.group(1), m.group(2)) : null;
	}

	private static String plain(String legacy) {
		return legacy.replaceAll("§x(§[0-9a-fA-F]){6}", "").replaceAll("§.", "").strip();
	}

	private static final Pattern SKILL = Pattern.compile("^SKILL LEVEL UP (.+?) (?:(\\w+)➜)?(\\w+)$");
	private static final Pattern COLLECTION = Pattern.compile("^COLLECTION LEVEL UP (.+?) (?:(\\w+)➜)?(\\w+)$");
	private static final Pattern GARDEN = Pattern.compile("^GARDEN MILESTONE (.+?) (?:(\\w+)➜)?(\\w+)$");

	public static LevelUp read(String legacy) {
		String plain = plain(legacy);
		Matcher m = SKILL.matcher(plain);
		if (m.matches()) return new LevelUp(Kind.SKILL, m.group(1), m.group(2), m.group(3));
		m = COLLECTION.matcher(plain);
		if (m.matches()) return new LevelUp(Kind.COLLECTION, m.group(1), m.group(2), m.group(3));
		m = GARDEN.matcher(plain);
		if (m.matches()) return new LevelUp(Kind.GARDEN, m.group(1), m.group(2), m.group(3));
		return null;
	}

	public static int number(String level) {
		if (level == null) return 0;
		if (level.matches("\\d+")) return Integer.parseInt(level);
		int total = 0, previous = 0;
		for (int i = level.length() - 1; i >= 0; i--) {
			int v = switch (level.charAt(i)) {
				case 'I' -> 1;
				case 'V' -> 5;
				case 'X' -> 10;
				case 'L' -> 50;
				case 'C' -> 100;
				default -> -1;
			};
			if (v < 0) return 0;
			total += v < previous ? -v : v;
			previous = Math.max(previous, v);
		}
		return total;
	}

	private LevelUps() {}
}
