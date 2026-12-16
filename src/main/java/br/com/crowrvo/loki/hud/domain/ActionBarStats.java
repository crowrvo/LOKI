package br.com.crowrvo.loki.hud.domain;

import java.util.EnumSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record ActionBarStats(int health, int maxHealth, int defense, int mana, int maxMana, int overflowMana,
		int vitality, int maxVitality, int pressure, int fuel, int maxFuel, int water, int maxWater, int manaCost, String rest) {

	public enum Stat {
		HEALTH("([\\d,]+)/([\\d,]+)[❤\\uE010](?:\\+[\\d,]+[▁-▆])?"),
		VITALITY("([\\d,]+)/([\\d,]+)\\uE028(?: Vitality)?"),
		MANA("([\\d,]+)/([\\d,]+)[✎\\uE003](?: ?Mana)?"),
		DEFENSE("([\\d,]+)[❈\\uE008](?: Defense)?"),
		OVERFLOW("([\\d,]+)[ʬ\\uE017]"),
		PRESSURE("Pressure:?\\s*\\D?\\s*(\\d+)%"),
		FUEL("([\\d,.]+[kKmM]?)/([\\d,.]+[kKmM]?) Drill Fuel"),
		WATER("([\\d,.]+[kKmM]?)/([\\d,.]+[kKmM]?) Water"),
		RIFT_TIME("(?:\\d+m)?\\d+s[\\uE000-\\uF8FF\\u23F3]? Left"),
		PLACE("^[\\u23E3\\u0444\\uE000-\\uF8FF] \\S.*");

		final Pattern pattern;

		Stat(String regex) {
			this.pattern = Pattern.compile(regex);
		}
	}

	private static final Pattern SPACES = Pattern.compile("\\s{2,}");
	private static final Pattern MANA_COST = Pattern.compile("-([\\d,]+) Mana \\(");

	public static final int NONE = -1;

	public boolean hasHealth() { return health != NONE; }
	public boolean hasMana() { return mana != NONE; }
	public boolean hasDefense() { return defense != NONE; }
	public boolean hasVitality() { return vitality != NONE; }
	public boolean hasPressure() { return pressure != NONE; }
	public boolean hasFuel() { return fuel != NONE; }
	public boolean hasWater() { return water != NONE; }

	public static ActionBarStats parse(String text) {
		StringBuilder rest = new StringBuilder(text);
		int[] health = take(Stat.HEALTH, rest, 2);
		int[] mana = take(Stat.MANA, rest, 2);
		int[] defense = take(Stat.DEFENSE, rest, 1);
		int[] overflow = take(Stat.OVERFLOW, rest, 1);
		int[] vitality = take(Stat.VITALITY, rest, 2);
		int[] pressure = take(Stat.PRESSURE, rest, 1);
		int[] fuel = take(Stat.FUEL, rest, 2);
		int[] water = take(Stat.WATER, rest, 2);
		if (health == null && mana == null && defense == null) return null;
		String left = SPACES.matcher(rest.toString().trim()).replaceAll("     ");
		Matcher cost = MANA_COST.matcher(left);
		return new ActionBarStats(
				first(health), second(health), first(defense), first(mana), second(mana),
				overflow != null ? overflow[0] : 0, first(vitality), second(vitality), first(pressure),
				first(fuel), second(fuel), first(water), second(water),
				cost.find() ? amount(cost.group(1)) : NONE, left);
	}

	private static int first(int[] values) {
		return values != null ? values[0] : NONE;
	}

	private static int second(int[] values) {
		return values != null ? values[1] : NONE;
	}

	public static String place(String plain) {
		for (String segment : SPACES.split(plain.trim())) {
			if (Stat.PLACE.pattern.matcher(segment).matches()) return segment.substring(1).strip();
		}
		return null;
	}

	public static String clean(String legacy, Set<Stat> stats) {
		StringBuilder out = new StringBuilder();
		for (String segment : SPACES.split(legacy.trim())) {
			String plain = segment.replaceAll("§.", "").trim();
			if (plain.isEmpty() || isStat(plain, stats)) continue;
			if (!out.isEmpty()) out.append("     ");
			out.append(segment);
		}
		return out.toString();
	}

	private static boolean isStat(String segment, Set<Stat> stats) {
		for (Stat s : stats) if (s.pattern.matcher(segment).find()) return true;
		return false;
	}

	public static Set<Stat> all() {
		return EnumSet.allOf(Stat.class);
	}

	static int amount(String text) {
		String t = text.replace(",", "");
		char suffix = Character.toLowerCase(t.charAt(t.length() - 1));
		double scale = suffix == 'k' ? 1e3 : suffix == 'm' ? 1e6 : 1;
		if (scale > 1) t = t.substring(0, t.length() - 1);
		return (int) Math.round(Double.parseDouble(t) * scale);
	}

	private static int[] take(Stat stat, StringBuilder text, int groups) {
		Matcher m = stat.pattern.matcher(text);
		if (!m.find()) return null;
		int[] out = new int[groups];
		for (int i = 0; i < groups; i++) out[i] = amount(m.group(i + 1));
		text.delete(m.start(), m.end());
		return out;
	}
}
