package br.com.crowrvo.loki.shared.skyblock.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TabWidgets {
	public record Section(String title, String value, List<String> lines) {
		public boolean is(String name) {
			return title.equalsIgnoreCase(name);
		}
	}

	private static final Pattern LEADING_CODES = Pattern.compile("^(?:§.)*");
	private static final Pattern CODE = Pattern.compile("§.");
	private static final Pattern COUNT = Pattern.compile("^(.+?) \\((\\d+)\\)$");

	public static List<Section> parse(List<String> lines) {
		List<Section> sections = new ArrayList<>();
		String title = null, value = "";
		List<String> body = new ArrayList<>();
		for (String line : lines) {
			String plain = strip(line).strip();
			if (plain.isEmpty()) continue;
			if (bold(line)) {
				add(sections, title, value, body);
				body = new ArrayList<>();
				int colon = plain.indexOf(':');
				Matcher count = COUNT.matcher(plain);
				if (colon > 0) {
					title = plain.substring(0, colon).strip();
					value = plain.substring(colon + 1).strip();
					String rest = line.substring(line.indexOf(':') + 1).strip();
					if (!value.isEmpty()) body.add(rest);
				} else if (count.matches()) {
					title = count.group(1);
					value = count.group(2);
				} else {
					title = plain;
					value = "";
				}
			} else if (title != null) {
				body.add(line.strip());
			}
		}
		add(sections, title, value, body);
		return sections;
	}

	private static void add(List<Section> sections, String title, String value, List<String> body) {
		if (title == null || body.isEmpty() && value.isEmpty()) return;
		sections.add(new Section(title, value, List.copyOf(body)));
	}

	static boolean bold(String line) {
		Matcher m = LEADING_CODES.matcher(line);
		return m.find() && m.group().contains("§l");
	}

	public static String area(List<Section> sections) {
		for (Section s : sections) {
			if (s.is("Area") || s.is("Dungeon")) return s.value();
		}
		return "";
	}

	public static String field(List<Section> sections, String widget, String label) {
		for (Section s : sections) {
			if (widget != null && !s.is(widget)) continue;
			for (String line : s.lines()) {
				String plain = strip(line).strip();
				int colon = plain.indexOf(':');
				if (colon > 0 && plain.substring(0, colon).equals(label)) return plain.substring(colon + 1).strip();
			}
		}
		return null;
	}

	public static String strip(String legacy) {
		return CODE.matcher(legacy).replaceAll("");
	}

	private TabWidgets() {}
}
