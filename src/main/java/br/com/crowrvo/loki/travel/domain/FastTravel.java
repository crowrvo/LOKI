package br.com.crowrvo.loki.travel.domain;

import br.com.crowrvo.loki.shared.skyblock.domain.MenuSlot;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;

import java.util.ArrayList;
import java.util.List;

public record FastTravel(List<Island> islands, Integer browser, Integer advanced, boolean advancedOn, Integer back, Integer close) {
	public record Island(int slot, String name, String spot, String warp, List<String> about, String skill, String tier,
			boolean here, boolean locked, String requirement, boolean spots, boolean limited) {}

	public static boolean is(String title) {
		return title.equals("Fast Travel");
	}

	public static FastTravel read(List<MenuSlot> slots) {
		List<Island> islands = new ArrayList<>();
		Integer browser = null, advanced = null, back = null, close = null;
		boolean on = false;
		for (MenuSlot s : slots) {
			String name = TabWidgets.strip(s.name()).strip();
			if (name.isEmpty() || s.item().endsWith("glass_pane")) continue;
			switch (name) {
				case "Island Browser" -> browser = s.slot();
				case "Advanced Mode" -> {
					advanced = s.slot();
					on = s.lore().stream().anyMatch(l -> TabWidgets.strip(l).contains("Enabled: ON"));
				}
				case "Go Back" -> back = s.slot();
				case "Close" -> close = s.slot();
				default -> {
					Island island = island(s, name);
					if (island != null) islands.add(island);
				}
			}
		}
		return new FastTravel(List.copyOf(islands), browser, advanced, on, back, close);
	}

	private static Island island(MenuSlot s, String name) {
		List<String> lore = s.lore().stream().map(l -> TabWidgets.strip(l).strip()).toList();
		boolean limited = name.startsWith("Warp to:");
		String warp = lore.stream().filter(l -> l.startsWith("/warp ")).findFirst().orElse(null);
		if (warp == null && !limited) return null;
		String island = limited ? name.substring("Warp to:".length()).strip() : name, spot = "";
		int dash = island.indexOf(" - ");
		if (dash > 0) {
			spot = island.substring(dash + 3).strip();
			island = island.substring(0, dash).strip();
		}
		List<String> about = new ArrayList<>();
		String skill = null, tier = null, requirement = null;
		boolean here = false, locked = false, spots = false, gated = false;
		for (String l : lore) {
			if (l.isEmpty() || l.equals(warp)) continue;
			if (l.startsWith("Main skill:")) skill = l.substring(11).strip();
			else if (l.startsWith("Island tier:")) tier = l.substring(12).strip();
			else if (l.equals("You are here!")) here = true;
			else if (l.equals("Warp not unlocked!")) locked = true;
			else if (l.equals("Left-Click to open!")) spots = true;
			else if (l.endsWith("to warp!") || l.startsWith("Available for")) continue;
			else if (l.startsWith("Collection:") || l.endsWith("bought from NPC!")) {
				requirement = l;
				gated = true;
			} else if (gated) requirement = requirement + " " + l;
			else about.add(l);
		}
		return new Island(s.slot(), island, spot, warp, List.copyOf(about), skill, tier, here, locked, requirement, spots, limited);
	}
}
