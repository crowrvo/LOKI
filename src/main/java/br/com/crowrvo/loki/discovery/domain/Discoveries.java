package br.com.crowrvo.loki.discovery.domain;

import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Discoveries {
	private static final String BANNER = "NEW AREA DISCOVERED!";
	private static final Pattern LEADING_CODES = Pattern.compile("^((?:§.)*)");
	private static final String BULLET = "■";

	public record Area(String colors, String name) {}

	public static boolean banner(String legacy) {
		return legacy != null && TabWidgets.strip(legacy).strip().equals(BANNER);
	}

	public static Area area(String legacy) {
		if (legacy == null) return null;
		String name = TabWidgets.strip(legacy).strip();
		if (name.isEmpty()) return null;
		Matcher m = LEADING_CODES.matcher(legacy.strip());
		String colors = m.find() ? m.group(1).replace("§r", "") : "";
		return new Area(colors.isEmpty() ? "§f" : colors, name);
	}

	public static final class Notes {
		private enum State {IDLE, HEADER, TIPS}

		private State state = State.IDLE;
		private int blanks;

		public String feed(String legacy) {
			String plain = TabWidgets.strip(legacy).strip();
			if (plain.equals(BANNER)) {
				state = State.HEADER;
				blanks = 0;
				return null;
			}
			if (state == State.IDLE) return null;
			int at = legacy.indexOf(BULLET);
			if (at >= 0 && plain.startsWith(BULLET)) {
				state = State.TIPS;
				return legacy.substring(at + 1).replaceFirst("^ ?(§r)?", "").strip();
			}
			if (plain.isEmpty()) {
				if (state == State.TIPS || ++blanks > 1) state = State.IDLE;
			} else if (state == State.TIPS || blanks > 0) state = State.IDLE;
			return null;
		}
	}

	private Discoveries() {}
}
