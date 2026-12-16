package br.com.crowrvo.loki.hud.domain;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class RiftClock {
	private static final Pattern TIME = Pattern.compile("§([0-9a-fk-or])(?:(\\d+)m)?(\\d+)s[\\uE000-\\uF8FF\\u23F3]? Left");
	private static final long STALE_MS = 4000;

	private int left = -1, max;
	private boolean paused;
	private long seenAt;

	public static int seconds(String legacy) {
		Matcher m = TIME.matcher(legacy);
		if (!m.find()) return -1;
		return (m.group(2) != null ? Integer.parseInt(m.group(2)) * 60 : 0) + Integer.parseInt(m.group(3));
	}

	public void read(String legacy, long now) {
		Matcher m = TIME.matcher(legacy);
		if (!m.find()) return;
		left = (m.group(2) != null ? Integer.parseInt(m.group(2)) * 60 : 0) + Integer.parseInt(m.group(3));
		paused = m.group(1).equals("7");
		max = Math.max(max, left);
		seenAt = now;
	}

	public boolean active(long now) {
		return left >= 0 && now - seenAt < STALE_MS;
	}

	public float fraction() {
		return max > 0 ? left / (float) max : 0;
	}

	public String text() {
		return left / 60 + ":" + String.format("%02d", left % 60);
	}

	public int left() { return left; }
	public boolean paused() { return paused; }

	public void reset() {
		left = -1;
		max = 0;
	}
}
