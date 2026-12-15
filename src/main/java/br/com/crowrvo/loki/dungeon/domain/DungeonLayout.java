package br.com.crowrvo.loki.dungeon.domain;

import java.util.ArrayList;
import java.util.List;

public record DungeonLayout(int room, int startX, int startY, int cols, int rows, List<Room> rooms, List<Door> doors) {
	public static final int MAP = 128, CELL_BLOCKS = 32, WORLD_CORNER = -200;
	static final int ENTRANCE = 30, BLOOD = 18, NORMAL = 63, PUZZLE = 66, TRAP = 62, MINIBOSS = 74, FAIRY = 82, UNOPENED = 85,
			WITHER = 119, WHITE = 34;

	public enum Kind {NORMAL, ENTRANCE, BLOOD, PUZZLE, TRAP, MINIBOSS, FAIRY, UNOPENED}

	public enum Mark {NONE, CLEARED, GREEN, FAILED, UNKNOWN}

	public enum DoorKind {NORMAL, WITHER, BLOOD, UNOPENED}

	public record Cell(int col, int row, boolean right, boolean down) {}

	public record Room(Kind kind, Mark mark, List<Cell> cells) {}

	public record Door(int col, int row, boolean vertical, DoorKind kind) {}

	public int gap() {
		return room + 4;
	}

	public int x(int col) {
		return startX + col * gap();
	}

	public int y(int row) {
		return startY + row * gap();
	}

	public double mapX(double worldX) {
		return startX + (worldX - WORLD_CORNER) * gap() / CELL_BLOCKS;
	}

	public double mapY(double worldZ) {
		return startY + (worldZ - WORLD_CORNER) * gap() / CELL_BLOCKS;
	}

	public static DungeonLayout read(byte[] colors) {
		if (colors == null || colors.length < MAP * MAP) return null;
		int start = -1, run = 0;
		for (int i = 0; i < MAP * MAP && start < 0; i++) {
			if (i % MAP == 0) run = 0;
			if (at(colors, i) != ENTRANCE) {
				run = 0;
				continue;
			}
			run++;
			boolean end = (i + 1) % MAP == 0 || at(colors, i + 1) != ENTRANCE;
			if (end && run >= 16) start = i - run + 1;
		}
		if (start < 0 || run != 16 && run != 18) return null;
		int room = run, gap = room + 4;
		int sx = start % MAP % gap, sy = start / MAP % gap;
		int cols = Math.min(6, (MAP - sx + 4) / gap), rows = Math.min(6, (MAP - sy + 4) / gap);
		int[][] kind = new int[cols][rows];
		for (int c = 0; c < cols; c++) {
			for (int r = 0; r < rows; r++) kind[c][r] = color(colors, sx + c * gap, sy + r * gap);
		}
		boolean[][] right = new boolean[cols][rows], down = new boolean[cols][rows];
		List<Door> doors = new ArrayList<>();
		for (int c = 0; c < cols; c++) {
			for (int r = 0; r < rows; r++) {
				if (kind(kind[c][r]) == null) continue;
				int x = sx + c * gap, y = sy + r * gap;
				if (c + 1 < cols && kind(kind[c + 1][r]) != null) {
					if (color(colors, x + room, y) == kind[c][r]) right[c][r] = true;
					else door(doors, c, r, false, color(colors, x + room + 1, y + room / 2));
				}
				if (r + 1 < rows && kind(kind[c][r + 1]) != null) {
					if (color(colors, x, y + room) == kind[c][r]) down[c][r] = true;
					else door(doors, c, r, true, color(colors, x + room / 2, y + room + 1));
				}
			}
		}
		List<Room> rooms = new ArrayList<>();
		boolean[][] seen = new boolean[cols][rows];
		for (int c = 0; c < cols; c++) {
			for (int r = 0; r < rows; r++) {
				Kind k = kind(kind[c][r]);
				if (k == null || seen[c][r]) continue;
				List<Cell> cells = new ArrayList<>();
				collect(c, r, right, down, seen, cells);
				Mark mark = Mark.NONE;
				for (Cell cell : cells) {
					int x = sx + cell.col * gap, y = sy + cell.row * gap;
					mark = pick(mark, color(colors, x + room / 2, y + room / 2), kind[c][r]);
					if (cell.right) mark = pick(mark, color(colors, x + room + 2, y + room / 2), kind[c][r]);
					if (cell.down) mark = pick(mark, color(colors, x + room / 2, y + room + 2), kind[c][r]);
					if (cell.right && cell.down) mark = pick(mark, color(colors, x + room + 2, y + room + 2), kind[c][r]);
				}
				rooms.add(new Room(k, mark, List.copyOf(cells)));
			}
		}
		return new DungeonLayout(room, sx, sy, cols, rows, List.copyOf(rooms), List.copyOf(doors));
	}

	private static void collect(int c, int r, boolean[][] right, boolean[][] down, boolean[][] seen, List<Cell> out) {
		if (c < 0 || r < 0 || c >= seen.length || r >= seen[0].length || seen[c][r]) return;
		seen[c][r] = true;
		out.add(new Cell(c, r, right[c][r], down[c][r]));
		if (right[c][r]) collect(c + 1, r, right, down, seen, out);
		if (down[c][r]) collect(c, r + 1, right, down, seen, out);
		if (c > 0 && right[c - 1][r]) collect(c - 1, r, right, down, seen, out);
		if (r > 0 && down[c][r - 1]) collect(c, r - 1, right, down, seen, out);
	}

	private static void door(List<Door> doors, int c, int r, boolean vertical, int color) {
		DoorKind k = switch (color) {
			case 0 -> null;
			case WITHER -> DoorKind.WITHER;
			case BLOOD -> DoorKind.BLOOD;
			case UNOPENED -> DoorKind.UNOPENED;
			default -> DoorKind.NORMAL;
		};
		if (k != null) doors.add(new Door(c, r, vertical, k));
	}

	private static Mark pick(Mark current, int center, int roomColor) {
		if (current != Mark.NONE || center == roomColor) return current;
		return switch (center) {
			case WHITE -> Mark.CLEARED;
			case ENTRANCE -> Mark.GREEN;
			case BLOOD -> Mark.FAILED;
			case WITHER -> Mark.UNKNOWN;
			default -> Mark.NONE;
		};
	}

	static Kind kind(int color) {
		return switch (color) {
			case NORMAL -> Kind.NORMAL;
			case ENTRANCE -> Kind.ENTRANCE;
			case BLOOD -> Kind.BLOOD;
			case PUZZLE -> Kind.PUZZLE;
			case TRAP -> Kind.TRAP;
			case MINIBOSS -> Kind.MINIBOSS;
			case FAIRY -> Kind.FAIRY;
			case UNOPENED -> Kind.UNOPENED;
			default -> null;
		};
	}

	private static int color(byte[] colors, int x, int y) {
		return x < 0 || y < 0 || x >= MAP || y >= MAP ? 0 : at(colors, x + y * MAP);
	}

	private static int at(byte[] colors, int i) {
		return colors[i] & 0xFF;
	}
}
