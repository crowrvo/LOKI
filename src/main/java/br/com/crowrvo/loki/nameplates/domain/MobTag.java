package br.com.crowrvo.loki.nameplates.domain;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record MobTag(int level, String name, char color, String health, String maxHealth, double fraction) {
	private static final Pattern TAG = Pattern.compile("^(?:\\[Lv(\\d+)] )?[^\\p{L}]*(\\p{L}.*?) ([\\d.,]+[kMB]?)(?:/([\\d.,]+[kMB]?))?❤$");

	public boolean dead() {
		return fraction <= 0;
	}

	public static MobTag parse(String legacy) {
		String plain = strip(legacy).strip();
		if (!plain.endsWith("❤")) return null;
		Matcher m = TAG.matcher(plain);
		if (!m.find()) return null;
		String name = m.group(2).strip();
		String health = m.group(3), max = m.group(4);
		double hp = amount(health), full = max == null ? hp : amount(max);
		if (hp < 0 || full <= 0) return null;
		int level = m.group(1) == null ? -1 : Integer.parseInt(m.group(1));
		return new MobTag(level, name, color(legacy, name), health, max, Math.clamp(hp / full, 0, 1));
	}

	public static double amount(String text) {
		String t = text.replace(",", "");
		double mult = 1;
		char last = t.isEmpty() ? ' ' : t.charAt(t.length() - 1);
		switch (last) {
			case 'k' -> mult = 1e3;
			case 'M' -> mult = 1e6;
			case 'B' -> mult = 1e9;
			default -> {}
		}
		if (mult > 1) t = t.substring(0, t.length() - 1);
		try {
			return Double.parseDouble(t.toLowerCase(Locale.ROOT)) * mult;
		} catch (NumberFormatException e) {
			return -1;
		}
	}

	private static char color(String legacy, String name) {
		int at = legacy.indexOf(name);
		char color = 'f';
		for (int i = 0; i + 1 < legacy.length() && (at < 0 || i < at); i++) {
			if (legacy.charAt(i) != '§') continue;
			char c = Character.toLowerCase(legacy.charAt(i + 1));
			if ("0123456789abcdef".indexOf(c) >= 0) color = c;
		}
		return color;
	}

	private static String strip(String legacy) {
		return legacy.replaceAll("§x(§[0-9a-fA-F]){6}", "").replaceAll("§.", "");
	}
}
