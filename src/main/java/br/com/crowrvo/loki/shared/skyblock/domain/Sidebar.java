package br.com.crowrvo.loki.shared.skyblock.domain;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record Sidebar(String location, String date, String time, Map<String, String> currencies, List<List<String>> groups,
		int cold, int heat) {
	public static final int NONE = -1;
	public static final Sidebar EMPTY = new Sidebar("", "", "", Map.of(), List.of(), NONE, NONE);

	private static final Pattern SERVER = Pattern.compile("^\\d{2}/\\d{2}/\\d{2} .*");
	private static final Pattern SEASON = Pattern.compile("^(?:Early |Late )?(?:Spring|Summer|Autumn|Winter) \\d+(?:st|nd|rd|th)$");
	private static final Pattern TIME = Pattern.compile("^\\d{1,2}:\\d{2}(?:am|pm).*");
	private static final Pattern CURRENCY = Pattern.compile("^(Purse|Piggy|Bits|Motes|Brass|Copper|Sowdust|North Stars|Gems): .+");
	private static final Pattern TEMPERATURE = Pattern.compile("^(Cold|Heat): ?[^\\d\\s-]? ?(-?\\d+)\\D*$");
		private static final Pattern WEBSITE = Pattern.compile("^[a-z.]*hypixel\\.net$");

	public static Sidebar parse(List<String> lines) {
		String location = "", date = "", time = "";
		int cold = NONE, heat = NONE;
		Map<String, String> currencies = new LinkedHashMap<>();
		List<List<String>> groups = new ArrayList<>();
		List<String> group = new ArrayList<>();
		for (String line : lines) {
			String plain = TabWidgets.strip(line).strip();
			if (plain.isEmpty()) {
				if (!group.isEmpty()) groups.add(List.copyOf(group));
				group = new ArrayList<>();
			} else if (SERVER.matcher(plain).matches() || WEBSITE.matcher(plain).matches()) {
				continue;
			} else if (location.isEmpty() && isPlace(plain)) {
				location = plain.substring(1).strip();
			} else if (date.isEmpty() && SEASON.matcher(plain).matches()) {
				date = plain;
			} else if (time.isEmpty() && TIME.matcher(plain).matches()) {
				time = plain;
			} else if (TEMPERATURE.matcher(plain).matches()) {
				Matcher m = TEMPERATURE.matcher(plain);
				m.matches();
				int value = Math.abs(Integer.parseInt(m.group(2)));
				if (m.group(1).equals("Cold")) cold = value;
				else heat = value;
			} else if (CURRENCY.matcher(plain).matches()) {
				int colon = line.indexOf(':');
				currencies.put(plain.substring(0, plain.indexOf(':')), line.substring(colon + 1).strip());
			} else {
				group.add(line.strip());
			}
		}
		if (!group.isEmpty()) groups.add(List.copyOf(group));
		return new Sidebar(location, date, time, currencies, groups, cold, heat);
	}

	private static boolean isPlace(String plain) {
		if (plain.length() < 2) return false;
		char c = plain.charAt(0);
		return c == '⏣' || c == 'ф' || c >= '' && c <= '' && plain.charAt(1) == ' ';
	}
}
