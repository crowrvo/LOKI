package br.com.crowrvo.loki.hud.domain;

import java.util.LinkedHashMap;
import java.util.Map;

public class HudLayout {
	public enum Anchor {
		TOP_LEFT, TOP, TOP_RIGHT, LEFT, CENTER, RIGHT, BOTTOM_LEFT, BOTTOM, BOTTOM_RIGHT;

		int column() {
			return ordinal() % 3;
		}

		int row() {
			return ordinal() / 3;
		}
	}

	public static class Pos {
		public Anchor anchor = Anchor.TOP_LEFT;
		public int x, y;
		public float scale = 1;

		public Pos() {}

		public Pos(Anchor anchor, int x, int y) {
			this.anchor = anchor;
			this.x = x;
			this.y = y;
		}

		@Override
		public boolean equals(Object o) {
			return o instanceof Pos p && p.anchor == anchor && p.x == x && p.y == y && p.scale == scale;
		}

		@Override
		public int hashCode() {
			return (anchor.hashCode() * 31 * 31 + x * 31 + y) * 31 + Float.hashCode(scale);
		}

		@Override
		public String toString() {
			return anchor + " " + x + "," + y + (scale == 1 ? "" : " x" + scale);
		}
	}

	public static final float MIN_SCALE = 0.5f, MAX_SCALE = 2f;

	public Map<String, Pos> positions = new LinkedHashMap<>();

	public static float scale(Pos p) {
		return p.scale <= 0 ? 1 : Math.clamp(p.scale, MIN_SCALE, MAX_SCALE);
	}

	public static float step(float scale, int clicks) {
		return Math.clamp(Math.round((scale + clicks * 0.1f) * 10) / 10f, MIN_SCALE, MAX_SCALE);
	}

	public static int snap(int value, int grid) {
		return grid <= 1 ? value : Math.round(value / (float) grid) * grid;
	}

	public static int[] place(Pos p, int w, int h, int sw, int sh) {
		return new int[]{axis(p.anchor.column(), p.x, w, sw), axis(p.anchor.row(), p.y, h, sh)};
	}

	private static int axis(int side, int offset, int size, int screen) {
		return switch (side) {
			case 0 -> offset;
			case 1 -> (screen - size) / 2 + offset;
			default -> screen - size - offset;
		};
	}

	public static Pos at(int x, int y, int w, int h, int sw, int sh, float scale) {
		Pos p = at(x, y, w, h, sw, sh);
		p.scale = scale;
		return p;
	}

	public static Pos at(int x, int y, int w, int h, int sw, int sh) {
		int column = third(x + w / 2, sw), row = third(y + h / 2, sh);
		Anchor anchor = Anchor.values()[row * 3 + column];
		return new Pos(anchor, offset(column, x, w, sw), offset(row, y, h, sh));
	}

	private static int third(int centre, int screen) {
		return centre < screen / 3 ? 0 : centre < screen * 2 / 3 ? 1 : 2;
	}

	private static int offset(int side, int pos, int size, int screen) {
		return switch (side) {
			case 0 -> pos;
			case 1 -> pos - (screen - size) / 2;
			default -> screen - size - pos;
		};
	}
}
