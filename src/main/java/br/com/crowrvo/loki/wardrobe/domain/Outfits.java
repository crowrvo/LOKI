package br.com.crowrvo.loki.wardrobe.domain;

import br.com.crowrvo.loki.shared.skyblock.domain.MenuSlot;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Outfits {
	private static final Pattern SETS = Pattern.compile("^(?:\\((\\d+)/(\\d+)\\) )?(Armor Sets|Equipment Sets|Wardrobe)(?: \\((\\d+)/(\\d+)\\))?$");
	private static final Pattern LOADOUTS = Pattern.compile("^(?:\\((\\d+)/(\\d+)\\) )?Loadouts(?: \\((\\d+)/(\\d+)\\))?$");
	private static final Pattern SET_BUTTON = Pattern.compile("^Slot (\\d+):\\s*(.*)$");

	public enum Kind {
		ARMOR("Wardrobe"), EQUIPMENT("Equipment");

		public final String title;

		Kind(String title) {
			this.title = title;
		}
	}

	public enum State { EQUIPPED, READY, EMPTY, LOCKED }

	public record Piece(int slot, boolean empty) {}

	public record Outfit(int number, int button, State state, List<Piece> pieces) {
		public boolean bare() {
			return pieces.stream().allMatch(Piece::empty);
		}
	}

	public record Nav(Integer previous, Integer next, Integer back, Integer close) {}

	public record Sets(Kind kind, int page, int pages, List<Outfit> outfits, Nav nav) {}

	public record Loadout(int slot, String name, Map<String, String> fields) {
		public boolean empty() {
			return fields.values().stream().allMatch(v -> v.equals("None"));
		}

		public String field(String key) {
			String v = fields.get(key);
			return v == null || v.equals("None") ? null : v;
		}
	}

	public record Current(int slot, String name, String detail) {}

	public record Loadouts(int page, int pages, List<Loadout> loadouts, List<Current> worn, List<Current> extras, Nav nav) {}

	public static Sets sets(String title, List<MenuSlot> slots) {
		Matcher m = SETS.matcher(title.strip());
		if (!m.matches()) return null;
		Kind kind = m.group(3).equals("Equipment Sets") ? Kind.EQUIPMENT : Kind.ARMOR;
		Map<Integer, MenuSlot> at = index(slots);
		List<Outfit> outfits = new ArrayList<>();
		for (int col = 0; col < 9; col++) {
			MenuSlot button = at.get(36 + col);
			if (button == null) continue;
			Matcher b = SET_BUTTON.matcher(strip(button.name()));
			int number = b.matches() ? Integer.parseInt(b.group(1)) : col + 1;
			List<Piece> pieces = new ArrayList<>();
			for (int row = 0; row < 4; row++) {
				int slot = row * 9 + col;
				MenuSlot s = at.get(slot);
				pieces.add(new Piece(slot, s == null || s.item().endsWith("glass_pane")));
			}
			outfits.add(new Outfit(number, button.slot(), state(button, b.matches() ? b.group(2) : ""), pieces));
		}
		int[] page = page(m.group(1), m.group(2), m.group(4), m.group(5));
		return new Sets(kind, page[0], page[1], outfits, nav(slots));
	}

	private static State state(MenuSlot button, String label) {
		String l = label.toLowerCase();
		if (l.contains("equipped")) return State.EQUIPPED;
		if (l.contains("ready")) return State.READY;
		if (l.contains("locked") || button.item().equals("red_dye") || button.item().equals("barrier")) return State.LOCKED;
		return State.EMPTY;
	}

	public static Loadouts loadouts(String title, List<MenuSlot> slots) {
		Matcher m = LOADOUTS.matcher(title.strip());
		if (!m.matches()) return null;
		List<Loadout> loadouts = new ArrayList<>();
		List<Current> worn = new ArrayList<>(), extras = new ArrayList<>();
		for (MenuSlot s : slots) {
			int row = s.slot() / 9, col = s.slot() % 9;
			if (row < 1 || row > 4 || s.item().endsWith("glass_pane")) continue;
			if (col >= 5 && col <= 7) {
				loadouts.add(new Loadout(s.slot(), strip(s.name()), fields(s.lore())));
			} else if (col == 0) {
				extras.add(new Current(s.slot(), strip(s.name()), current(s.lore())));
			} else if (col <= 3) {
				worn.add(new Current(s.slot(), strip(s.name()), null));
			}
		}
		int[] page = page(m.group(1), m.group(2), m.group(3), m.group(4));
		return new Loadouts(page[0], page[1], loadouts, worn, extras, nav(slots));
	}

	private static Map<String, String> fields(List<String> lore) {
		Map<String, String> out = new LinkedHashMap<>();
		for (String line : lore) {
			String l = strip(line);
			int colon = l.indexOf(": ");
			if (colon <= 0 || l.startsWith("Click") || l.startsWith("Right-click")) continue;
			out.put(l.substring(0, colon), l.substring(colon + 2).strip());
		}
		return out;
	}

	private static String current(List<String> lore) {
		for (String line : lore) {
			String l = strip(line);
			if (l.startsWith("Current: ")) return l.substring(9);
			if (l.startsWith("Your Tuning Points: ")) return l.substring(20) + " points";
		}
		return null;
	}

	private static Nav nav(List<MenuSlot> slots) {
		Integer previous = null, next = null, back = null, close = null;
		for (MenuSlot s : slots) {
			switch (strip(s.name())) {
				case "Previous Page" -> previous = s.slot();
				case "Next Page" -> next = s.slot();
				case "Go Back" -> back = s.slot();
				case "Close" -> close = s.slot();
				default -> {}
			}
		}
		return new Nav(previous, next, back, close);
	}

	private static int[] page(String a, String b, String c, String d) {
		String page = a != null ? a : c, pages = a != null ? b : d;
		return page == null ? new int[]{1, 1} : new int[]{Integer.parseInt(page), Integer.parseInt(pages)};
	}

	private static Map<Integer, MenuSlot> index(List<MenuSlot> slots) {
		Map<Integer, MenuSlot> out = new LinkedHashMap<>();
		for (MenuSlot s : slots) out.put(s.slot(), s);
		return out;
	}

	static String strip(String s) {
		return s == null ? "" : s.replaceAll("§.", "").replaceAll("\\p{Co}", "").strip();
	}

	private Outfits() {}
}
