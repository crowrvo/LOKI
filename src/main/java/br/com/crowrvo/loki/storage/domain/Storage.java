package br.com.crowrvo.loki.storage.domain;

import br.com.crowrvo.loki.shared.skyblock.domain.MenuSlot;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Storage {
	public static final String OVERVIEW = "Storage";
	public static final int FIRST = 9, COLUMNS = 9, ENDER_ROWS = 5;

	private static final Pattern ENDER = Pattern.compile("^Ender Chest \\((\\d+)/(\\d+)\\)$");
	private static final Pattern BACKPACK = Pattern.compile("^.*Backpack.*\\(Slot #(\\d+)\\)$");
	private static final Pattern ENDER_ENTRY = Pattern.compile("^Ender Chest Page (\\d+)$");
	private static final Pattern BACKPACK_ENTRY = Pattern.compile("^.*Backpack Slot (\\d+)$");
	private static final Pattern SLOTS = Pattern.compile("has (\\d+) slots");

	public enum Kind {ENDER_CHEST, BACKPACK}

	public record Page(Kind kind, int number) {
		public String key() {
			return (kind == Kind.ENDER_CHEST ? "ec" : "bp") + number;
		}

		public String command() {
			return (kind == Kind.ENDER_CHEST ? "ec " : "backpack ") + number;
		}

		public String label() {
			return (kind == Kind.ENDER_CHEST ? "Ender Chest " : "Backpack ") + number;
		}

		public static Page parse(String key) {
			if (key == null || key.length() < 3) return null;
			Kind kind = key.startsWith("ec") ? Kind.ENDER_CHEST : key.startsWith("bp") ? Kind.BACKPACK : null;
			if (kind == null) return null;
			try {
				return new Page(kind, Integer.parseInt(key.substring(2)));
			} catch (NumberFormatException e) {
				return null;
			}
		}

		public static final Comparator<Page> ORDER = Comparator.comparing(Page::kind).thenComparingInt(Page::number);
	}

	public record Opened(Page page, int enderPages) {}

	public static Opened opened(String title) {
		String t = TabWidgets.strip(title).trim();
		Matcher m = ENDER.matcher(t);
		if (m.matches()) return new Opened(new Page(Kind.ENDER_CHEST, Integer.parseInt(m.group(1))), Integer.parseInt(m.group(2)));
		m = BACKPACK.matcher(t);
		return m.matches() ? new Opened(new Page(Kind.BACKPACK, Integer.parseInt(m.group(1))), 0) : null;
	}

	public static boolean overview(String title) {
		return TabWidgets.strip(title).trim().equals(OVERVIEW);
	}

	public record Entry(Page page, int slot, String name, int rows, boolean usable) {}

	public static List<Entry> entries(List<MenuSlot> slots) {
		List<Entry> out = new ArrayList<>();
		for (MenuSlot s : slots) {
			String name = TabWidgets.strip(s.name()).trim();
			boolean usable = s.lore().stream().anyMatch(l -> TabWidgets.strip(l).contains("Left-click to open"));
			Matcher m = ENDER_ENTRY.matcher(name);
			if (m.matches()) {
				out.add(new Entry(new Page(Kind.ENDER_CHEST, Integer.parseInt(m.group(1))), s.slot(), s.name(), ENDER_ROWS, usable));
				continue;
			}
			m = BACKPACK_ENTRY.matcher(name);
			if (!m.matches()) continue;
			int rows = 0;
			String type = "";
			for (String line : s.lore()) {
				Matcher size = SLOTS.matcher(TabWidgets.strip(line));
				if (size.find()) rows = Integer.parseInt(size.group(1)) / COLUMNS;
			}
			if (usable && !s.lore().isEmpty()) type = s.lore().getFirst();
			out.add(new Entry(new Page(Kind.BACKPACK, Integer.parseInt(m.group(1))), s.slot(), type, rows, usable));
		}
		return out;
	}

	public record Nav(Integer close, Integer back, Integer toolkits) {}

	public static Nav nav(List<MenuSlot> slots) {
		Integer close = null, back = null, toolkits = null;
		for (MenuSlot s : slots) {
			String name = TabWidgets.strip(s.name()).trim();
			switch (name) {
				case "Close" -> close = s.slot();
				case "Back", "Go Back" -> back = s.slot();
				case "Toolkits" -> toolkits = s.slot();
				default -> {}
			}
		}
		return new Nav(close, back, toolkits);
	}

	public static boolean content(int slot, int size) {
		return slot >= FIRST && slot < size;
	}

	public static int rows(int size) {
		return Math.max(0, (size - FIRST) / COLUMNS);
	}

	public static int[][] masonry(int[] heights, int columns, int gap) {
		int[] bottom = new int[Math.max(1, columns)];
		int[][] out = new int[heights.length][];
		for (int i = 0; i < heights.length; i++) {
			int col = 0;
			for (int c = 1; c < bottom.length; c++) if (bottom[c] < bottom[col]) col = c;
			out[i] = new int[] {col, bottom[col]};
			bottom[col] += heights[i] + gap;
		}
		return out;
	}

	private Storage() {}
}
