package br.com.crowrvo.loki.chronicle.domain;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Durations {
	private static final Pattern PART = Pattern.compile("(\\d+)\\s*(d|days?|h|hours?|m|mins?|minutes?|s|secs?|seconds?)\\b", Pattern.CASE_INSENSITIVE);

	public record Duration(long seconds, long precision) {}

	public static Duration parse(String text) {
		Matcher m = PART.matcher(text);
		long total = 0, precision = 0;
		int end = -1;
		while (m.find()) {
			if (end >= 0 && !text.substring(end, m.start()).isBlank()) break;
			long unit = switch (Character.toLowerCase(m.group(2).charAt(0))) {
				case 'd' -> 86400;
				case 'h' -> 3600;
				case 'm' -> 60;
				default -> 1;
			};
			total += Long.parseLong(m.group(1)) * unit;
			precision = precision == 0 ? unit : Math.min(precision, unit);
			end = m.end();
		}
		return end < 0 ? null : new Duration(total, precision);
	}

	public static String format(long seconds) {
		if (seconds <= 0) return "now";
		long d = seconds / 86400, h = seconds % 86400 / 3600, m = seconds % 3600 / 60, s = seconds % 60;
		if (d > 0) return d + "d " + h + "h";
		if (h > 0) return h + "h " + m + "m";
		return m + "m " + String.format("%02ds", s);
	}

	private Durations() {}
}
