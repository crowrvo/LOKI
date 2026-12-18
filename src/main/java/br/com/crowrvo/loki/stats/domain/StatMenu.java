package br.com.crowrvo.loki.stats.domain;

import br.com.crowrvo.loki.shared.skyblock.domain.MenuSlot;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;

import java.util.ArrayList;
import java.util.List;

public record StatMenu(String title, List<Integer> gear, List<Category> categories, List<Stat> stats, List<Control> controls) {
	public record Category(int slot, String name, List<String> lines) {}

	public record Stat(int slot, String name, boolean missing) {}

	public record Control(int slot, String name) {}

	public static boolean is(String title) {
		return title.equals("Stats & Equipment") || title.endsWith("Stats Breakdown");
	}

	public static StatMenu read(String title, List<MenuSlot> slots) {
		List<Integer> gear = new ArrayList<>();
		List<Category> categories = new ArrayList<>();
		List<Stat> stats = new ArrayList<>();
		List<Control> controls = new ArrayList<>();
		boolean sheet = title.equals("Stats & Equipment");
		for (MenuSlot s : slots) {
			String name = TabWidgets.strip(s.name()).strip();
			if (name.isEmpty() || s.item().endsWith("glass_pane")) continue;
			List<String> lore = s.lore();
			boolean details = lore.stream().anyMatch(l -> TabWidgets.strip(l).strip().equals("Click for details!"));
			if (name.endsWith(" Stats") && (details || s.slot() == 4)) {
				if (sheet) categories.add(new Category(s.slot(), s.name(), statLines(lore)));
			} else if (sheet && name.startsWith("[Lvl")) gear.add(s.slot());
			else if (s.slot() >= 45) controls.add(new Control(s.slot(), name));
			else if (sheet && !name.startsWith("Active Effects") && !name.startsWith("SkyBlock Achievements")) gear.add(s.slot());
			else if (sheet) controls.add(new Control(s.slot(), name));
			else stats.add(new Stat(s.slot(), s.name(), s.name().contains("§m")));
		}
		return new StatMenu(title, List.copyOf(gear), List.copyOf(categories), List.copyOf(stats), List.copyOf(controls));
	}

	private static List<String> statLines(List<String> lore) {
		List<String> out = new ArrayList<>();
		boolean in = false;
		for (String l : lore) {
			String plain = TabWidgets.strip(l);
			if (plain.isBlank()) {
				if (in) break;
				in = true;
			} else if (in && plain.startsWith(" ")) out.add(l.strip());
		}
		return List.copyOf(out);
	}
}
