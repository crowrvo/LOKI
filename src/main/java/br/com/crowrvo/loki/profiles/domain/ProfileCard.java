package br.com.crowrvo.loki.profiles.domain;

import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record ProfileCard(int slot, Kind kind, String name, String mode, boolean current, List<Skill> skills, String collection,
		String recipes, List<String> armor, String purse, String age, List<String> coop, String cost) {
	public enum Kind {PROFILE, EMPTY, LOCKED}

	public record Skill(String name, int level) {}

	private static final Pattern NAME = Pattern.compile("^(?:(.+?) )?Profile: (\\S+)$");
	private static final Pattern SKILL = Pattern.compile("^(\\w+): Level (\\d+)$");
	private static final Pattern FIELD = Pattern.compile("^([^:]+): (.+)$");

	public static ProfileCard parse(int slot, String legacyName, List<String> lore) {
		String plainName = TabWidgets.strip(legacyName).strip();
		if (plainName.equals("Empty Profile Slot")) return blank(slot, Kind.EMPTY, null);
		if (plainName.startsWith("Profile Slot #")) {
			String cost = null;
			for (int i = 0; i < lore.size() - 1; i++) if (TabWidgets.strip(lore.get(i)).strip().equals("Cost")) cost = lore.get(i + 1);
			return blank(slot, Kind.LOCKED, cost);
		}
		Matcher m = NAME.matcher(plainName);
		if (!m.matches()) return null;
		String mode = m.group(1) == null ? "" : m.group(1).replaceAll("^[^A-Za-z]+", "").strip();
		List<Skill> skills = new ArrayList<>();
		List<String> armor = new ArrayList<>(), coop = new ArrayList<>();
		String collection = null, recipes = null, purse = null, age = null;
		boolean current = false, inCoop = false;
		int blankAfterRecipes = -1;
		for (int i = 0; i < lore.size(); i++) {
			String line = lore.get(i), plain = TabWidgets.strip(line).strip();
			if (plain.isEmpty()) {
				inCoop = false;
				if (recipes != null && blankAfterRecipes < 0) blankAfterRecipes = i;
				else if (blankAfterRecipes >= 0) blankAfterRecipes = Integer.MAX_VALUE;
				continue;
			}
			if (plain.equals("Co-op:")) {
				inCoop = true;
				continue;
			}
			if (inCoop) {
				coop.add(line);
				continue;
			}
			if (plain.equals("You are playing on this profile!")) current = true;
			Matcher s = SKILL.matcher(plain);
			if (s.matches()) {
				skills.add(new Skill(s.group(1), Integer.parseInt(s.group(2))));
				continue;
			}
			Matcher f = FIELD.matcher(plain);
			if (f.matches()) {
				switch (f.group(1)) {
					case "Collection Unlocked" -> collection = f.group(2);
					case "Recipe Book Unlocked" -> recipes = f.group(2);
					case "Purse Coins" -> purse = f.group(2);
					case "Age" -> age = f.group(2);
					default -> {}
				}
				continue;
			}
			if (blankAfterRecipes >= 0 && blankAfterRecipes != Integer.MAX_VALUE && line.startsWith("§") && !plain.contains("/")) armor.add(line);
		}
		return new ProfileCard(slot, Kind.PROFILE, m.group(2), mode, current, List.copyOf(skills), collection, recipes, List.copyOf(armor),
				purse, age, List.copyOf(coop), null);
	}

	private static ProfileCard blank(int slot, Kind kind, String cost) {
		return new ProfileCard(slot, kind, null, "", false, List.of(), null, null, List.of(), null, null, List.of(), cost);
	}

	private static final Pattern AGE = Pattern.compile("(\\d+) (year|month|day)s?");

	public String ageShort() {
		if (age == null) return "";
		double years = 0;
		boolean found = false;
		Matcher m = AGE.matcher(age);
		while (m.find()) {
			int n = Integer.parseInt(m.group(1));
			found = true;
			years += switch (m.group(2)) {
				case "year" -> n;
				case "month" -> n / 12.0;
				default -> n / 365.0;
			};
		}
		if (!found || years < 1) return age;
		return String.format(Locale.ROOT, "%.1f years", Math.floor(years * 10) / 10);
	}

	public double skillAverage() {
		return skills.stream().filter(s -> !s.name().equals("Runecrafting") && !s.name().equals("Social"))
				.mapToInt(Skill::level).average().orElse(0);
	}

	public List<Skill> top(int n) {
		return skills.stream().sorted((a, b) -> b.level() - a.level()).limit(n).toList();
	}
}
