package br.com.crowrvo.loki.heart.domain;

import br.com.crowrvo.loki.heart.domain.HeartPage.Perk;
import br.com.crowrvo.loki.heart.domain.HeartPage.State;

import java.util.ArrayList;
import java.util.List;

public final class HeartArt {
	public record Backdrop(int w, int h, int[] px, int[] rows, int[][] lift, double[] spread) {
		public static Backdrop of(int w, int h, int[] px, String json) {
			var map = com.google.gson.JsonParser.parseString(json).getAsJsonObject();
			var rowsJson = map.getAsJsonArray("rows");
			int[] rows = new int[rowsJson.size()];
			for (int i = 0; i < rows.length; i++) rows[i] = rowsJson.get(i).getAsInt();
			int[][] lift = new int[rows.length][];
			if (map.has("lift")) for (var e : map.getAsJsonObject("lift").entrySet()) {
				int t = Integer.parseInt(e.getKey());
				if (t < 1 || t > rows.length) continue;
				var cols = e.getValue().getAsJsonArray();
				lift[t - 1] = new int[7];
				for (int c = 0; c < 7 && c < cols.size(); c++) lift[t - 1][c] = cols.get(c).getAsInt();
			}
			double[] spread = new double[rows.length];
			java.util.Arrays.fill(spread, 1);
			if (map.has("spread")) {
				var s = map.getAsJsonArray("spread");
				for (int i = 0; i < spread.length && i < s.size(); i++) spread[i] = s.get(i).getAsDouble();
			}
			return new Backdrop(w, h, px, rows, lift, spread);
		}
	}

	public final int w, h;
	public final int[] px;
	private final HeartLayout l;
	private final HeartTree tree;
	public final List<int[]> veins = new ArrayList<>();

	private HeartArt(HeartTree tree, HeartLayout layout) {
		this.tree = tree;
		this.l = layout;
		this.w = layout.width();
		this.h = layout.height();
		this.px = new int[w * h];
	}

	public static HeartArt paint(HeartTree tree, HeartLayout layout, Backdrop backdrop) {
		HeartArt a = new HeartArt(tree, layout);
		a.backdrop(backdrop);
		a.mist();
		if (tree.kind() == HeartKind.FOREST) a.forest();
		else a.mountain();
		return a;
	}

	private void backdrop(Backdrop bg) {
		double s = h / (double) bg.h();
		double ox = (w - bg.w() * s) / 2, oy = (h - bg.h() * s) / 2;
		for (int y = 0; y < h; y++) {
			int sy = Math.clamp((int) Math.floor((y - oy) / s), 0, bg.h() - 1);
			for (int x = 0; x < w; x++) {
				int sx = Math.clamp((int) Math.floor((x - ox) / s), 0, bg.w() - 1);
				double ex = Math.abs(x - w / 2.0) / (w / 2.0), ey = Math.abs(y - h / 2.0) / (h / 2.0);
				float dim = 0.25f + 0.3f * (float) Math.max(0, Math.max(ex, ey) - 0.6) / 0.4f;
				px[y * w + x] = mix(bg.px()[sy * bg.w() + sx] | 0xFF000000, 0xFF05040A, dim);
			}
		}
	}

	private void mist() {
		for (int t = 1; t <= l.tiers(); t++) {
			if (tree.tier(t) != null) continue;
			for (int y = Math.max(0, l.top(t)); y < Math.min(h, l.bottom(t)); y++) for (int x = 0; x < w; x++) blend(y, x, 0xFF0A0C14, 0.45f);
		}
	}

	private static final int GOLD_LIGHT = 0xFFF2D27A, OUTLINE = 0xFF140C06;

	private void forest() {
		for (Perk[] link : tree.links()) {
			Perk a = link[0], b = link[1];
			boolean lit = a.state() != State.LOCKED && b.state() != State.LOCKED;
			int ax = l.x(a.tier(), a.col()), ay = l.y(a.tier(), a.col()), bx = l.x(b.tier(), b.col()), by = l.y(b.tier(), b.col());
			if (a.tier() == b.tier()) {
				for (int x = Math.min(ax, bx); x <= Math.max(ax, bx); x++) {
					int y = ay + (by - ay) * (x - ax) / (bx - ax);
					set(x, y - 1, lit ? GOLD_LIGHT : 0xFF3A3024);
					set(x, y, OUTLINE);
				}
				if (lit) veins.add(new int[] {ax, ay - 1, bx, by - 1});
				continue;
			}
			for (int y = by; y <= ay; y++) {
				int x = ax + (int) Math.round(Math.sin(y * 0.35) * 2);
				set(x - 1, y, OUTLINE);
				set(x, y, lit ? 0xFF8BE36A : 0xFF24502C);
				set(x + 1, y, lit ? 0xFF3E9A40 : 0xFF183A1E);
				set(x + 2, y, OUTLINE);
				if (Math.floorMod(y * 7 + ax, 9) == 0) leaf(x + (y % 2 == 0 ? 2 : -3), y, lit ? 0xFF4CAF50 : 0xFF23452A);
			}
			if (lit) veins.add(new int[] {ax, ay, bx, by});
		}
		for (Perk p : tree.perks()) {
			if (p.state() == State.LOCKED) continue;
			int x = l.x(p.tier(), p.col()), y = l.y(p.tier(), p.col()), r = l.radius() + 4;
			for (int i = 0; i < 10; i++) {
				double ang = i * 2.399 + p.col();
				int lx = x + (int) (Math.cos(ang) * r * (0.8 + hash(i, p.col(), p.tier()) * 0.4));
				int ly = y + (int) (Math.sin(ang) * r * 0.8);
				leaf(lx, ly, p.state() == State.MAXED ? 0xFF5DBB4A : 0xFF3C8E3E);
			}
		}
		for (Perk p : tree.perks()) {
			if (!p.core()) continue;
			int x = l.x(p.tier(), p.col()), y = l.y(p.tier(), p.col()), r = l.radius() + 3;
			for (int i = r + 6; i > r; i--) disc(x, y, i, 0xFF6AE89A, 0.08f);
		}
	}

	private void leaf(int x, int y, int color) {
		set(x, y, color);
		set(x + 1, y, shade(color, 25));
		set(x, y + 1, shade(color, -25));
		set(x + 1, y - 1, shade(color, 40));
		set(x - 1, y + 1, 0x80140C06);
	}

	private void mountain() {
		for (Perk[] link : tree.links()) vein(link[0], link[1]);
		for (Perk p : tree.perks()) {
			if (!p.core()) continue;
			int x = l.x(p.tier(), p.col()), y = l.y(p.tier(), p.col()), r = l.radius() + 3;
			boolean lit = p.state() != State.LOCKED;
			for (int i = 0; i < 8; i++) {
				double ang = i * Math.PI / 4 + 0.3;
				int ex = x + (int) (Math.cos(ang) * l.colW() * 0.9), ey = y + (int) (Math.sin(ang) * l.rowH() * 0.6);
				lineTo(x, y, ex, ey, lit ? 0xFFE83A3A : 0xFF4A2222, lit);
			}
			for (int i = r + 7; i > r; i--) disc(x, y, i, 0xFFFF4A4A, lit ? 0.07f : 0.02f);
		}
	}

	private static int veinColor(int tier) {
		return tier >= 8 ? 0xFF7FE8FF : tier >= 6 ? 0xFFFF6AD5 : tier == 5 ? 0xFFFF4A4A : 0xFF3FE0C0;
	}

	private void vein(Perk a, Perk b) {
		boolean lit = a.state() != State.LOCKED && b.state() != State.LOCKED, half = a.state() != State.LOCKED || b.state() != State.LOCKED;
		int ax = l.x(a.tier(), a.col()), ay = l.y(a.tier(), a.col()), bx = l.x(b.tier(), b.col()), by = l.y(b.tier(), b.col());
		int color = lit ? veinColor(Math.max(a.tier(), b.tier())) : half ? 0xFF6A7A78 : 0xFF3C3A40;
		int steps = Math.max(Math.abs(bx - ax), Math.abs(by - ay));
		int prevX = ax, prevY = ay;
		for (int i = 1; i <= steps; i++) {
			double t = i / (double) steps;
			double jag = Math.sin(t * Math.PI) * (noise(ax + i, ay + bx, 3, 29) - 0.5) * 6;
			int x = (int) Math.round(ax + (bx - ax) * t + (ay == by ? 0 : jag)), y = (int) Math.round(ay + (by - ay) * t + (ay == by ? jag : 0));
			lineTo(prevX, prevY, x, y, color, lit);
			prevX = x;
			prevY = y;
		}
		if (lit) veins.add(new int[] {ax, ay, bx, by});
	}

	private void lineTo(int x0, int y0, int x1, int y1, int c, boolean glow) {
		int dx = Math.abs(x1 - x0), dy = Math.abs(y1 - y0), n = Math.max(dx, dy);
		for (int i = 0; i <= n; i++) {
			int x = x0 + (n == 0 ? 0 : (x1 - x0) * i / n), y = y0 + (n == 0 ? 0 : (y1 - y0) * i / n);
			if (glow) for (int gy = -2; gy <= 2; gy++) for (int gx = -2; gx <= 2; gx++) blend(y + gy, x + gx, c, 0.05f);
			set(x - 1, y - 1, 0x90000000);
			set(x, y, c);
			set(x + 1, y, shade(c, -40));
			set(x, y + 1, shade(c, -70));
		}
	}

	private void disc(int cx, int cy, int r, int c, float a) {
		for (int dy = -r; dy <= r; dy++) for (int dx = -r; dx <= r; dx++) if (dx * dx + dy * dy <= r * r) blend(cy + dy, cx + dx, c, a);
	}

	private void set(int x, int y, int c) {
		if (x < 0 || y < 0 || x >= w || y >= h) return;
		int a = c >>> 24;
		if (a == 255) px[y * w + x] = c;
		else if (a > 0) blend(y, x, c | 0xFF000000, a / 255f);
	}

	private void blend(int y, int x, int c, float a) {
		if (x < 0 || y < 0 || x >= w || y >= h || a <= 0) return;
		px[y * w + x] = mix(px[y * w + x], c, Math.min(1, a));
	}

	static int mix(int a, int b, float t) {
		int r = (int) ((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t);
		int g = (int) ((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t);
		int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
		return 0xFF000000 | r << 16 | g << 8 | bl;
	}

	static int shade(int c, int d) {
		int r = Math.clamp((c >> 16 & 255) + d, 0, 255), g = Math.clamp((c >> 8 & 255) + d, 0, 255), b = Math.clamp((c & 255) + d, 0, 255);
		return c & 0xFF000000 | r << 16 | g << 8 | b;
	}

	static double hash(int x, int y, int seed) {
		long h = x * 374761393L + y * 668265263L + seed * 2147483647L;
		h = (h ^ (h >>> 13)) * 1274126177L;
		return ((h ^ (h >>> 16)) & 0xFFFFFF) / (double) 0x1000000;
	}

	static double noise(int x, int y, int scale, int seed) {
		int gx = Math.floorDiv(x, scale), gy = Math.floorDiv(y, scale);
		double fx = (x - gx * scale) / (double) scale, fy = (y - gy * scale) / (double) scale;
		fx = fx * fx * (3 - 2 * fx);
		fy = fy * fy * (3 - 2 * fy);
		double a = hash(gx, gy, seed), b = hash(gx + 1, gy, seed), c = hash(gx, gy + 1, seed), d = hash(gx + 1, gy + 1, seed);
		return a + (b - a) * fx + (c - a) * fy + (a - b - c + d) * fx * fy;
	}
}
