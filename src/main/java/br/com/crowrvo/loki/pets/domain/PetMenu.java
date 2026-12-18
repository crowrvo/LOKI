package br.com.crowrvo.loki.pets.domain;

import br.com.crowrvo.loki.shared.skyblock.domain.MenuSlot;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record PetMenu(int page, int pages, List<Pet> pets, Controls controls, String sort, double score) {
	public record Pet(int slot, String name, char color, int level, String type, double progress, boolean max, boolean active, boolean skinned, String perk) {}

	public record Controls(Integer previous, Integer next, Integer back, Integer close, Integer search, Integer sort,
			Integer visibility, Integer expShare, Integer rewards, Integer slots) {}

	private static final Pattern TITLE = Pattern.compile("^(?:\\((\\d+)/(\\d+)\\) )?Pets$");
	private static final Pattern NAME = Pattern.compile("^\\[Lvl (\\d+)] (.+?)( ✦)?$");
	private static final Pattern PROGRESS = Pattern.compile("^Progress to Level \\d+: ([\\d.]+)%");
	private static final Pattern SCORE = Pattern.compile("^Your Pet Score: ([\\d.,]+)");

	public static boolean is(String title) {
		return TITLE.matcher(title).matches();
	}

	public static PetMenu read(String title, List<MenuSlot> slots) {
		Matcher t = TITLE.matcher(title);
		if (!t.matches()) return null;
		int page = t.group(1) == null ? 1 : Integer.parseInt(t.group(1)), pages = t.group(2) == null ? 1 : Integer.parseInt(t.group(2));
		List<Pet> pets = new ArrayList<>();
		Integer previous = null, next = null, back = null, close = null, search = null, sort = null, visibility = null, share = null, rewards = null, more = null;
		String sortBy = null;
		double score = 0;
		for (MenuSlot s : slots) {
			String name = TabWidgets.strip(s.name()).strip();
			if (name.isEmpty()) continue;
			Matcher m = NAME.matcher(name);
			if (m.matches()) {
				pets.add(pet(s, m));
				continue;
			}
			switch (name) {
				case "Previous Page" -> previous = s.slot();
				case "Next Page" -> next = s.slot();
				case "Go Back" -> back = s.slot();
				case "Close" -> close = s.slot();
				case "Search" -> search = s.slot();
				case "Pet visibility" -> visibility = s.slot();
				case "Exp Sharing" -> share = s.slot();
				case "Pet Score Rewards" -> {
					rewards = s.slot();
					for (String l : s.lore()) {
						Matcher sc = SCORE.matcher(TabWidgets.strip(l).strip());
						if (sc.find()) score = Double.parseDouble(sc.group(1).replace(",", ""));
					}
				}
				case "Sort" -> {
					sort = s.slot();
					sortBy = s.lore().stream().map(l -> TabWidgets.strip(l).strip()).filter(l -> l.startsWith("▶")).map(l -> l.substring(1).strip()).findFirst().orElse(null);
				}
				default -> {
					if (name.endsWith("Pet Slots")) more = s.slot();
				}
			}
		}
		return new PetMenu(page, pages, List.copyOf(pets), new Controls(previous, next, back, close, search, sort, visibility, share, rewards, more), sortBy, score);
	}

	private static Pet pet(MenuSlot s, Matcher m) {
		String raw = s.name();
		int at = raw.indexOf(']');
		char color = 'f';
		for (int i = at; i >= 0 && i + 1 < raw.length(); i = raw.indexOf('§', i + 1)) {
			if (raw.charAt(i) == '§' && i > at && "0123456789abcdef".indexOf(raw.charAt(i + 1)) >= 0) {
				color = raw.charAt(i + 1);
				break;
			}
		}
		String type = null, perk = null;
		double progress = 0;
		boolean max = false, active = false;
		List<String> lore = s.lore().stream().map(l -> TabWidgets.strip(l).strip()).toList();
		for (int i = 0; i < lore.size(); i++) {
			String l = lore.get(i);
			Matcher p = PROGRESS.matcher(l);
			if (i == 0 && l.endsWith(" Pet")) type = l.substring(0, l.length() - 4);
			else if (p.find()) progress = Double.parseDouble(p.group(1)) / 100;
			else if (l.equals("MAX LEVEL")) max = true;
			else if (l.equals("Click to despawn!")) active = true;
			else if (perk == null && i > 0 && lore.get(i - 1).isEmpty() && i + 1 < lore.size() && !lore.get(i + 1).isEmpty() && !l.contains(":") && !l.startsWith("Held Item") && !l.startsWith("Progress")) perk = l;
		}
		return new Pet(s.slot(), m.group(2), color, Integer.parseInt(m.group(1)), type, max ? 1 : progress, max, active, m.group(3) != null, perk);
	}
}
