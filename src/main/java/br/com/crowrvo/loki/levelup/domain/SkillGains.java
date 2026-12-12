package br.com.crowrvo.loki.levelup.domain;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class SkillGains {
	public record Gain(String skill, double amount, double current, double next, double percent) {
		public boolean maxed() {
			return percent < 0 && next == 0;
		}

		public double fraction() {
			if (percent >= 0) return Math.min(1, percent / 100);
			return next <= 0 ? 1 : Math.min(1, current / next);
		}
	}

	private record Hit(long at, double amount) {}

	private static final Pattern GAIN = Pattern.compile("\\+([\\d,]+(?:\\.\\d+)?) ([A-Z][a-z]+(?: [A-Z][a-z]+)?) \\((?:([\\d,.]+[kKmMbB]?)/([\\d,.]+[kKmMbB]?)|([\\d.]+)%)\\)");
	private static final Pattern SEGMENT = Pattern.compile("(?:§.)*\\+[\\d,]+(?:\\.\\d+)? [A-Z][a-z]+(?: [A-Z][a-z]+)? \\((?:[\\d,.]+[kKmMbB]?/[\\d,.]+[kKmMbB]?|[\\d.]+%)\\)");
	private static final long COMBO_MS = 4_000, RATE_MS = 10 * 60_000, SHOW_MS = 6_000;

	private final Deque<Hit> recent = new ArrayDeque<>();
	private Gain last;
	private long lastAt, comboFrom;
	private double combo;
	private int comboHits;

	public static Gain parse(String plain) {
		Matcher m = GAIN.matcher(plain);
		if (!m.find()) return null;
		double amount = number(m.group(1));
		if (m.group(5) != null) return new Gain(m.group(2), amount, 0, 0, Double.parseDouble(m.group(5)));
		return new Gain(m.group(2), amount, number(m.group(3)), number(m.group(4)), -1);
	}

	public static String strip(String legacy) {
		return SEGMENT.matcher(legacy).replaceAll("").replaceAll("(\\s){6,}", "     ").strip();
	}

	public boolean read(String plain, long now) {
		Gain g = parse(plain);
		if (g == null) return false;
		if (last != null && g.skill().equals(last.skill()) && g.current() == last.current() && g.percent() == last.percent() && g.amount() == last.amount()) {
			return false;
		}
		if (last == null || !g.skill().equals(last.skill())) {
			recent.clear();
			combo = 0;
			comboHits = 0;
		}
		if (now - lastAt > COMBO_MS) {
			combo = 0;
			comboHits = 0;
			comboFrom = now;
		}
		combo += g.amount();
		comboHits++;
		recent.addLast(new Hit(now, g.amount()));
		while (!recent.isEmpty() && now - recent.getFirst().at() > RATE_MS) recent.removeFirst();
		last = g;
		lastAt = now;
		return true;
	}

	public Gain last() {
		return last;
	}

	public long lastAt() {
		return lastAt;
	}

	public boolean visible(long now) {
		return last != null && now - lastAt < SHOW_MS;
	}

	public double combo() {
		return combo;
	}

	public int comboHits() {
		return comboHits;
	}

	public long comboFrom() {
		return comboFrom;
	}

	public double perHour(long now) {
		if (recent.size() < 2) return 0;
		double sum = 0;
		for (Hit h : recent) sum += h.amount();
		long span = Math.max(30_000, now - recent.getFirst().at());
		return sum * 3_600_000 / span;
	}

	static double number(String s) {
		String t = s.replace(",", "");
		char c = Character.toLowerCase(t.charAt(t.length() - 1));
		double scale = c == 'k' ? 1e3 : c == 'm' ? 1e6 : c == 'b' ? 1e9 : 1;
		if (scale > 1) t = t.substring(0, t.length() - 1);
		return Double.parseDouble(t) * scale;
	}
}
