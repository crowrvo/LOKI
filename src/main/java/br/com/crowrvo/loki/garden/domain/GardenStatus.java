package br.com.crowrvo.loki.garden.domain;

import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets.Section;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record GardenStatus(int pests, List<String> pestPlots, String spray, String repellent, String bonus, String cooldown,
		List<Visitor> visitors, String nextVisitor, String contest, List<String> contestLines) {
	public record Visitor(String name, char color) {}

	public record Offer(List<Stack> required, List<Stack> items, int brass, double gardenXp, double farmingXp) {}

	public record Stack(String name, int count) {}

	public static final GardenStatus EMPTY = new GardenStatus(-1, List.of(), "", "", "", "", List.of(), "", "", List.of());

	private static final Pattern COUNT_AFTER = Pattern.compile("^(.+?) x([\\d,]+)$"), COUNT_BEFORE = Pattern.compile("^([\\d,]+)x (.+)$");
	private static final Pattern REWARD = Pattern.compile("^\\+([\\d.,]+[kM]?) (Brass|Copper|Garden Experience|Farming XP|.+)$");

	public boolean queueFull() {
		return nextVisitor.contains("Queue Full");
	}

	public static GardenStatus read(List<Section> tab, List<List<String>> sidebar) {
		int pests = -1;
		List<String> plots = List.of();
		String spray = "", repellent = "", bonus = "", cooldown = "", next = "", contest = "";
		List<Visitor> visitors = new ArrayList<>();
		for (Section s : tab) {
			if (s.is("Pests")) {
				for (String line : s.lines()) {
					String plain = TabWidgets.strip(line).strip();
					String value = plain.contains(":") ? plain.substring(plain.indexOf(':') + 1).strip() : "";
					if (plain.startsWith("Alive:")) pests = parseInt(value);
					else if (plain.startsWith("Plots:")) plots = List.of(value.split(",\\s*"));
					else if (plain.startsWith("Spray:")) spray = value;
					else if (plain.startsWith("Repellent:")) repellent = value;
					else if (plain.startsWith("Bonus:")) bonus = value;
					else if (plain.startsWith("Cooldown:")) cooldown = value;
				}
				if (pests < 0) pests = 0;
			} else if (s.is("Visitors")) {
				for (String line : s.lines()) {
					String plain = TabWidgets.strip(line).strip();
					if (plain.startsWith("(") || plain.isEmpty()) continue;
					if (plain.startsWith("Next Visitor:")) next = plain.substring(plain.indexOf(':') + 1).strip();
					else visitors.add(new Visitor(plain, color(line)));
				}
			} else if (s.is("Jacob's Contest")) {
				List<String> parts = new ArrayList<>();
				if (!s.value().isEmpty()) parts.add(s.value());
				for (String line : s.lines()) {
					String plain = TabWidgets.strip(line).strip();
					if (!plain.isEmpty() && !parts.contains(plain)) parts.add(plain);
				}
				contest = String.join(" · ", parts);
			} else if (s.is("Next Visitor") || s.title().startsWith("Next Visitor")) {
				next = s.value();
			}
		}
		List<String> contestLines = new ArrayList<>();
		for (List<String> group : sidebar) {
			for (int i = 0; i < group.size(); i++) {
				if (!TabWidgets.strip(group.get(i)).strip().startsWith("Jacob's Contest")) continue;
				for (int j = i; j < group.size(); j++) contestLines.add(group.get(j));
				break;
			}
		}
		return new GardenStatus(pests, plots, spray, repellent, bonus, cooldown, List.copyOf(visitors), next, contest, List.copyOf(contestLines));
	}

	public static Offer offer(List<String> lore) {
		List<Stack> required = new ArrayList<>(), items = new ArrayList<>();
		int brass = 0;
		double garden = 0, farming = 0;
		String part = "";
		for (String raw : lore) {
			String line = TabWidgets.strip(raw).strip();
			if (line.equals("Items Required:")) part = "req";
			else if (line.equals("Rewards:")) part = "rew";
			else if (line.isEmpty()) part = "";
			else if (part.equals("req")) required.add(stack(line));
			else if (part.equals("rew")) {
				Matcher m = REWARD.matcher(line);
				if (m.matches() && m.group(2).matches("Brass|Copper")) brass = (int) amount(m.group(1));
				else if (m.matches() && m.group(2).equals("Garden Experience")) garden = amount(m.group(1));
				else if (m.matches() && m.group(2).equals("Farming XP")) farming = amount(m.group(1));
				else if (m.matches() && m.group(2).endsWith(" XP")) continue;
				else items.add(stack(line.startsWith("+") ? line.substring(1).strip() : line));
			}
		}
		return new Offer(List.copyOf(required), List.copyOf(items), brass, garden, farming);
	}

	private static Stack stack(String line) {
		Matcher a = COUNT_AFTER.matcher(line), b = COUNT_BEFORE.matcher(line);
		if (a.matches()) return new Stack(a.group(1).strip(), parseInt(a.group(2)));
		if (b.matches()) return new Stack(b.group(2).strip(), parseInt(b.group(1)));
		return new Stack(line, 1);
	}

	private static char color(String legacy) {
		char color = 'f';
		for (int i = 0; i + 1 < legacy.length() && legacy.charAt(i) == '§'; i += 2) {
			char c = Character.toLowerCase(legacy.charAt(i + 1));
			if ("0123456789abcdef".indexOf(c) >= 0) color = c;
		}
		return color;
	}

	private static int parseInt(String text) {
		try {
			return Integer.parseInt(text.replace(",", "").strip());
		} catch (NumberFormatException e) {
			return 0;
		}
	}

	private static double amount(String text) {
		String t = text.replace(",", "");
		double mult = t.endsWith("k") ? 1e3 : t.endsWith("M") ? 1e6 : 1;
		if (mult > 1) t = t.substring(0, t.length() - 1);
		try {
			return Double.parseDouble(t) * mult;
		} catch (NumberFormatException e) {
			return 0;
		}
	}
}
