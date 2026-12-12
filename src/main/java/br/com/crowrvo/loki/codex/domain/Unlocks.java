package br.com.crowrvo.loki.codex.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Unlocks {
	public enum Kind {COLLECTION, HOTM, SLAYER, OTHER}

	public record Need(Kind kind, String name, int level, String label) {}

	private static final Pattern ROMAN = Pattern.compile("^(.+?) ([IVXL]+)$");
	private static final Pattern NUMBER = Pattern.compile("^(.+?) (\\d+)$");

	public static List<Need> parse(String crafttext) {
		if (crafttext == null) return List.of();
		String text = NeuData.strip(crafttext).strip();
		if (!text.startsWith("Requires")) return List.of();
		text = text.replaceFirst("^Requires:?\\s*", "");
		List<Need> out = new ArrayList<>();
		for (String part : text.split("\\s*&\\s*|\\s*,\\s*")) {
			if (part.isBlank()) continue;
			Matcher n = NUMBER.matcher(part);
			Matcher r = ROMAN.matcher(part);
			if (n.matches() && n.group(1).equalsIgnoreCase("HotM")) out.add(new Need(Kind.HOTM, "HotM", Integer.parseInt(n.group(2)), part));
			else if (n.matches() && n.group(1).endsWith(" Slayer")) out.add(new Need(Kind.SLAYER, n.group(1), Integer.parseInt(n.group(2)), part));
			else if (r.matches()) out.add(new Need(Kind.COLLECTION, r.group(1), roman(r.group(2)), part));
			else out.add(new Need(Kind.OTHER, part, 0, part));
		}
		return out;
	}

	public static int roman(String s) {
		int total = 0, prev = 0;
		for (int i = s.length() - 1; i >= 0; i--) {
			int v = switch (s.charAt(i)) {
				case 'I' -> 1;
				case 'V' -> 5;
				case 'X' -> 10;
				case 'L' -> 50;
				default -> 0;
			};
			total += v < prev ? -v : v;
			prev = Math.max(prev, v);
		}
		return total;
	}

	private Unlocks() {}
}
