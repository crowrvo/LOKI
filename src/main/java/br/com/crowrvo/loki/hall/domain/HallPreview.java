package br.com.crowrvo.loki.hall.domain;

import br.com.crowrvo.loki.chronicle.domain.Durations;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record HallPreview(String value, double progress, List<Timer> timers, String locked, List<Stat> stats, String subject) {
	public record Timer(String label, long seconds) {}

	public record Stat(String name, String value, char color) {}

	public static final HallPreview NONE = new HallPreview("", -1, List.of(), null, List.of(), "");

	private static final Pattern STAT = Pattern.compile("^ (?:§r)?§([0-9a-f])[\uE000-\uF8FF]? ?(.+?) (?:§r)?§f(.+)$");
	private static final Pattern AVERAGE = Pattern.compile("([\\d.]+) Skill Avg");
	private static final Pattern PERCENT = Pattern.compile("Unlocked: ([\\d.]+)%");
	private static final Pattern COUNT = Pattern.compile("^\\s*([\\d,.]+[kKmM]?)/([\\d,.]+[kKmM]?)(?: XP)?$");
	private static final Pattern LEVEL = Pattern.compile("Level: \\[(\\d+)]");
	private static final Pattern PET_PROGRESS = Pattern.compile("Progress to Level (\\d+): ([\\d.]+)%");
	private static final Pattern BAR = Pattern.compile("^(?:§.)*§m.*?§r (.+)$");

	public boolean has() {
		return !value.isEmpty() || progress >= 0 || !timers.isEmpty() || locked != null || !stats.isEmpty();
	}

	public static HallPreview of(HallEntry entry, List<String> lore) {
		String value = "", locked = null, subject = "";
		double progress = -1;
		List<Timer> timers = new ArrayList<>();
		List<Stat> stats = new ArrayList<>();
		List<String> plain = lore.stream().map(l -> TabWidgets.strip(l).strip()).toList();
		for (String line : lore) if (TabWidgets.strip(line).strip().startsWith("Requires ")) locked = line.strip();
		switch (entry) {
			case STATS -> {
				for (String line : lore) {
					Matcher m = STAT.matcher(line);
					if (m.matches()) stats.add(new Stat(TabWidgets.strip(m.group(2)).strip(), TabWidgets.strip(m.group(3)), m.group(1).charAt(0)));
				}
			}
			case SKILLS -> {
				Matcher m = find(AVERAGE, plain);
				if (m != null) value = "§6" + m.group(1) + " §7avg";
			}
			case COLLECTIONS, RECIPES -> {
				Matcher m = find(PERCENT, plain);
				if (m != null) {
					progress = Double.parseDouble(m.group(1)) / 100;
					value = "§e" + m.group(1) + "%";
				}
				Matcher c = find(COUNT, plain);
				if (c != null) value += " §8" + c.group(1) + "/" + c.group(2);
			}
			case LEVELING -> {
				Matcher m = find(LEVEL, plain);
				if (m != null) subject = m.group(1);
				Matcher c = count(lore);
				if (c != null) {
					value = "§b" + c.group(1) + "§3/§b" + c.group(2);
					progress = ratio(c.group(1), c.group(2));
				}
			}
			case CALENDAR -> {
				subject = field(lore, "Date");
				String active = field(lore, "Active Event"), next = field(lore, "Next Event");
				timer(timers, active, field(lore, "Ends in"));
				timer(timers, next, field(lore, "Starting in"));
				value = !active.isEmpty() ? active : subject;
			}
			case PETS -> {
				subject = field(lore, "Selected pet");
				Matcher m = find(PET_PROGRESS, plain);
				if (m != null) {
					progress = Double.parseDouble(m.group(2)) / 100;
					value = "§7Lv" + (Integer.parseInt(m.group(1)) - 1) + " §e" + m.group(2) + "%";
				}
			}
			case PROFILES -> {
				subject = field(lore, "Playing on");
				String profiles = TabWidgets.strip(field(lore, "Profiles"));
				if (!profiles.isEmpty()) value = "§e" + profiles;
			}
			case COOKIE -> {
				value = field(lore, "Status");
				subject = field(lore, "Bits Available");
			}
			case ADVENT -> {
				String days = field(lore, "Days until Christmas");
				if (!days.isEmpty()) value = days + " §7days";
			}
			default -> {}
		}
		return new HallPreview(value, progress, List.copyOf(timers), locked, List.copyOf(stats), subject);
	}

	public boolean cookieActive() {
		return !value.isEmpty() && !TabWidgets.strip(value).startsWith("Not active");
	}

	public static String field(List<String> lore, String label) {
		for (String line : lore) {
			String plain = TabWidgets.strip(line).strip();
			if (!plain.startsWith(label + ":")) continue;
			int colon = line.indexOf(':');
			String rest = line.substring(colon + 1).strip();
			while (rest.startsWith("§r")) rest = rest.substring(2);
			return rest;
		}
		return "";
	}

	private static void timer(List<Timer> timers, String label, String text) {
		if (label.isEmpty() || text.isEmpty()) return;
		Durations.Duration d = Durations.parse(TabWidgets.strip(text));
		if (d != null) timers.add(new Timer(label, d.seconds()));
	}

	private static Matcher find(Pattern p, List<String> plain) {
		for (String line : plain) {
			Matcher m = p.matcher(line);
			if (m.find()) return m;
		}
		return null;
	}

	private static Matcher count(List<String> lore) {
		for (String line : lore) {
			Matcher bar = BAR.matcher(line);
			if (!bar.matches()) continue;
			Matcher m = COUNT.matcher(TabWidgets.strip(bar.group(1)).strip());
			if (m.matches()) return m;
		}
		return null;
	}

	static double ratio(String have, String need) {
		double n = amount(need);
		return n <= 0 ? -1 : Math.clamp(amount(have) / n, 0, 1);
	}

	static double amount(String text) {
		String t = text.replace(",", "").strip();
		double k = switch (Character.toLowerCase(t.charAt(t.length() - 1))) {
			case 'k' -> 1e3;
			case 'm' -> 1e6;
			case 'b' -> 1e9;
			default -> 1;
		};
		if (k > 1) t = t.substring(0, t.length() - 1);
		return Double.parseDouble(t) * k;
	}
}
