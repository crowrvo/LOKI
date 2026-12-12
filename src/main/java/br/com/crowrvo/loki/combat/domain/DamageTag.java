package br.com.crowrvo.loki.combat.domain;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record DamageTag(long amount, boolean crit, char color, String suffix) {
	private static final Pattern DAMAGE = Pattern.compile("^✧?([\\d,]{1,15})([^\\d\\p{L}✧]{0,3})✧?$");
	private static final Pattern GROUPS = Pattern.compile("^\\d{1,3}(,\\d{3})*$");

	public static DamageTag parse(String legacy) {
		if (legacy == null) return null;
		String plain = legacy.replaceAll("§.", "").strip();
		Matcher m = DAMAGE.matcher(plain);
		if (!m.matches() || !GROUPS.matcher(m.group(1)).matches()) return null;
		long amount = Long.parseLong(m.group(1).replace(",", ""));
		return new DamageTag(amount, plain.indexOf('✧') >= 0, color(legacy), m.group(2).strip());
	}

	private static char color(String legacy) {
		for (int i = 0; i + 1 < legacy.length(); i++) {
			char c = Character.toLowerCase(legacy.charAt(i + 1));
			if (legacy.charAt(i) == '§' && (c >= '0' && c <= '9' || c >= 'a' && c <= 'f')) return c;
		}
		return '7';
	}

	public String text(boolean abbreviate) {
		String n = abbreviate ? abbreviate(amount) : String.format(Locale.ROOT, "%,d", amount);
		return suffix.isEmpty() ? n : n + suffix;
	}

	public static String abbreviate(long n) {
		if (n < 10_000) return String.format(Locale.ROOT, "%,d", n);
		if (n < 1_000_000) return trim(n / 1e3) + "k";
		if (n < 1_000_000_000) return trim(n / 1e6) + "M";
		return trim(n / 1e9) + "B";
	}

	private static String trim(double v) {
		return v >= 100 ? String.valueOf(Math.round(v)) : String.format(Locale.ROOT, "%.1f", v).replace(".0", "");
	}
}
