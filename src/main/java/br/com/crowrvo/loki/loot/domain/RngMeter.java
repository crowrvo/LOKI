package br.com.crowrvo.loki.loot.domain;

import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets.Section;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record RngMeter(String item, String color, long xp, long goal) {
	private static final Pattern PROGRESS = Pattern.compile("^([\\d,]+)/([\\d,]+)$");
	private static final Pattern LAST_COLOR = Pattern.compile("§([0-9a-f])(?!.*§[0-9a-f])");

	public double fraction() {
		return goal <= 0 ? 0 : Math.min(1, xp / (double) goal);
	}

	public long left() {
		return Math.max(0, goal - xp);
	}

	public static RngMeter read(List<Section> tab) {
		for (Section s : tab) {
			if (!s.is("RNG Meter")) continue;
			String item = null, color = "f";
			for (String line : s.lines()) {
				String plain = TabWidgets.strip(line).strip();
				Matcher m = PROGRESS.matcher(plain);
				if (m.matches() && item != null) return new RngMeter(item, color, number(m.group(1)), number(m.group(2)));
				if (!plain.isEmpty() && item == null) {
					item = plain;
					Matcher c = LAST_COLOR.matcher(line.substring(0, line.indexOf(plain.charAt(0))));
					if (c.find()) color = c.group(1);
				}
			}
		}
		return null;
	}

	private static long number(String text) {
		return Long.parseLong(text.replace(",", ""));
	}
}
