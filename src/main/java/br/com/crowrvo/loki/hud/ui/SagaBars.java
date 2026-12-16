package br.com.crowrvo.loki.hud.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.Map;

final class SagaBars {
	static final int ROW = 16, W = 86, LINE = 12;

	enum Risk { NONE, LOW, HIGH, TIME }

	enum Drift { EMBER, SPARK, HEAL, DRIP, BUBBLE, PRESS, SNOW, HAZE, SAND, NONE }

	record Look(String[] icon, int c1, int c2, int glow, int core, Drift drift, int p1, int p2, float glint, Risk risk, boolean tick, boolean still) {
		float danger(float fraction) {
			return switch (risk) {
				case LOW -> clamp((0.75f - fraction) / 0.6f);
				case HIGH -> clamp((fraction - 0.3f) / 0.65f);
				case TIME -> clamp((0.2f - fraction) / 0.17f);
				case NONE -> 0;
			};
		}
	}

	record Extra(int c1, int c2, int glow, int core, int sparkle) {}

	private static final Map<Character, Integer> PAL = Map.ofEntries(
			Map.entry('k', 0x1A1008), Map.entry('g', 0xE0A82E), Map.entry('r', 0xC8283C), Map.entry('R', 0xFF6A6A),
			Map.entry('c', 0x35C8D8), Map.entry('C', 0xAEF6FF), Map.entry('n', 0x1F6A8A), Map.entry('e', 0x2FB34A),
			Map.entry('E', 0x8CF08C), Map.entry('o', 0x1A6B2A), Map.entry('s', 0x9AA4AD), Map.entry('S', 0xD6DDE3),
			Map.entry('i', 0x5A6168), Map.entry('v', 0xB0305A), Map.entry('V', 0xF07098), Map.entry('W', 0xFFFFFF),
			Map.entry('b', 0x2F6FD8), Map.entry('B', 0x8FC0FF), Map.entry('q', 0xE0602A), Map.entry('Q', 0xFFA050),
			Map.entry('y', 0xFFF3A0), Map.entry('p', 0xD84FC8), Map.entry('P', 0xFFA8F0), Map.entry('f', 0x7A7A7A),
			Map.entry('F', 0xC8C8C8));

	static final Look HEALTH = new Look(new String[]{".kk.kk.", "kRrkrrk", "kRrrrrk", "krrrrrk", ".krrrk.", "..krk..", "...k..."},
			0xFF5A1F, 0xFFB347, 0xB3260E, 0xFFF1C2, Drift.EMBER, 0xFFB347, 0xFF7A2A, 2.6f, Risk.LOW, false, false);
	static final Look VITALITY = new Look(new String[]{".kk.kk.", "kVvkvvk", "kvvWvvk", "kvWWWvk", ".kvWvk.", "..kvk..", "...k..."},
			0xD8487A, 0xF7A8C4, 0x7A1E3E, 0xFFE6EF, Drift.HEAL, 0xF7A8C4, 0xFFFFFF, 2.2f, Risk.NONE, false, false);
	static final Look MANA = new Look(new String[]{"...k...", "..kCk..", ".kcCck.", "kCcCcCk", ".kcCck.", "..kCk..", "...k..."},
			0x3FB6E8, 0xAEF6FF, 0x1F6A8A, 0xEFFFFF, Drift.SPARK, 0xAEF6FF, 0x7FD8FF, 1.4f, Risk.NONE, false, false);
	static final Look FOOD = new Look(new String[]{"..kkk..", ".kQQqk.", "kQqqqqk", "kqqqqqk", "kqqqqqk", ".kqqqk.", "..kkk.."},
			0xC07A2A, 0xFFB347, 0x6A3A10, 0xFFF1C2, Drift.NONE, 0, 0, 2f, Risk.NONE, false, false);
	static final Look FUEL = new Look(new String[]{"...k...", "..kEk..", ".kEeek.", ".kEeek.", "kEeeeok", "keeeook", ".kkkkk."},
			0x2FB34A, 0x8CF08C, 0x1A6B2A, 0xE8FFE8, Drift.DRIP, 0x8CF08C, 0x2FB34A, 2f, Risk.NONE, false, false);
	static final Look WATER = new Look(new String[]{"...k...", "..kBk..", ".kBbbk.", "kBbbbbk", "kbbbbbk", ".kbbbk.", "..kkk.."},
			0x2F7FE8, 0x8FC0FF, 0x183A80, 0xE6F2FF, Drift.DRIP, 0x8FC0FF, 0x2F7FE8, 2f, Risk.NONE, false, false);
	static final Look AIR = new Look(new String[]{".kkkkk.", "kCCccck", "kCcccnk", "kccccnk", "kcccnnk", "kncnnnk", ".kkkkk."},
			0x8FD0F0, 0xE8FAFF, 0x2A6F90, 0xFFFFFF, Drift.BUBBLE, 0xCFF2FF, 0x8FD0F0, 2.4f, Risk.LOW, false, false);
	static final Look PRESSURE = new Look(new String[]{".kkkkk.", "kSSSSSk", "kSiSrSk", "kSSrSSk", "kSiSSik", "ksSSSsk", ".kkkkk."},
			0x5468E0, 0x8FA8FF, 0x26307A, 0xE6ECFF, Drift.PRESS, 0x8FA8FF, 0xC9D4FF, 1.8f, Risk.HIGH, false, false);
	static final Look COLD = new Look(new String[]{"...C...", ".C.C.C.", "..CcC..", "CCcWcCC", "..CcC..", ".C.C.C.", "...C..."},
			0x7FC8F0, 0xE8FAFF, 0x2A6F90, 0xFFFFFF, Drift.SNOW, 0xFFFFFF, 0xCFF2FF, 2.4f, Risk.HIGH, false, false);
	static final Look HEAT = new Look(new String[]{"...k...", "..kqk..", ".kqQqk.", ".kqyqk.", "kqQyQqk", "kqyyyqk", ".kkkkk."},
			0xFF7A2A, 0xFFD27A, 0xB3260E, 0xFFF1C2, Drift.HAZE, 0xFFD27A, 0xFF7A2A, 1.8f, Risk.HIGH, false, false);
	static final Look RIFT = new Look(new String[]{"kgggggk", ".kPPPk.", "..kpk..", "...p...", "..kpk..", ".kpppk.", "kgggggk"},
			0xD84FC8, 0xFFA8F0, 0x7A2470, 0xFFE8FA, Drift.SAND, 0xFFA8F0, 0xF3D27A, 2.2f, Risk.TIME, true, false);
	static final Look PAUSED = new Look(new String[]{"kfffffk", ".kFFFk.", "..kFk..", "...F...", "..kFk..", ".kFFFk.", "kfffffk"},
			0x8A8A8A, 0xC8C8C8, 0x3A3A3A, 0xDDDDDD, Drift.NONE, 0, 0, 1f, Risk.NONE, false, true);

	static final Look XP = new Look(new String[]{"..kkk..", ".kEEek.", "kEEeeek", "kEeeeek", "keeeeok", ".keeok.", "..kkk.."},
			0x6FCF2F, 0xC8FF8C, 0x2F6A10, 0xF0FFE0, Drift.SPARK, 0xC8FF8C, 0x8CF04C, 2f, Risk.NONE, false, false);

	static final Extra ABSORPTION = new Extra(0xF3D27A, 0xFFF1C2, 0xC99A2E, 0xFFF6D8, 0xFFF1C2);
	static final Extra OVERFLOW = new Extra(0xB57BFF, 0xE3D0FF, 0x6A3DFF, 0xF3EAFF, 0xE3D0FF);

	private static final int TRACK = 0x70C99A2E, NOTCH = 0xFFE8C060, WARN = 0xFF2A2A;

	static void draw(GuiGraphicsExtractor g, Look k, int x, int top, int w, float value, float extra, Extra e, float danger, boolean motion) {
		int cy = top + LINE, sx = x + 6, span = w - 6;
		double t = motion && !k.still ? (System.currentTimeMillis() % 1_000_000) / 1000.0 : 0;
		float u = motion ? danger : 0;
		g.fill(sx, cy, x + w, cy + 1, TRACK);
		int a = sx + Math.round(span * clamp(value));
		int e0 = extra > 0 ? a + 1 : a, e1 = Math.min(x + w, e0 + Math.round(span * clamp(extra)));
		g.pose().pushMatrix();
		if (u > 0.3f) {
			float j = (u - 0.3f) * 0.9f;
			double p = (t / (0.16 - 0.08 * u)) % 1;
			float[][] keys = {{0, 0}, {j, 0}, {-j, j / 2}, {0, -j}, {0, 0}};
			int i = (int) (p * 4);
			float f = (float) (p * 4 - i);
			g.pose().translate(keys[i][0] + (keys[i + 1][0] - keys[i][0]) * f, keys[i][1] + (keys[i + 1][1] - keys[i][1]) * f);
		}
		int c1 = u > 0.75f ? mix(k.c1, WARN, (float) (0.5 - 0.5 * Math.cos(t * Math.PI * 4))) : k.c1;
		segment(g, sx, a, cy, c1, k.c2, k.glow);
		if (e1 > e0) {
			segment(g, e0, e1, cy, e.c1, e.c2, e.glow);
			g.fill(a, cy - 2, a + 1, cy + 3, NOTCH);
		}
		if (motion && !k.still) {
			double gd = k.glint * (1 - 0.6 * u), gp = (t / gd) % 1;
			int gx = sx + (int) Math.round((a - sx) * gp);
			float ga = (float) (gp < 0.15 ? gp / 0.15 : gp > 0.85 ? (1 - gp) / 0.15 : 1) * 0.9f;
			if (a - sx > 4) g.fill(Math.max(sx, gx - 3), cy - 1, gx, cy, alpha(0xFFFFFF, ga));
			particles(g, k, sx, a, cy, u, t);
			if (e1 > e0) for (int i = 0; i < 3; i++) {
				double p = (t / 1.3 + i * 0.35) % 1;
				int px = e0 + (int) rnd(i + 11, Math.max(1, e1 - e0 - 1)), py = cy - 1 + (int) rnd(i + 13, 3);
				g.fill(px, py, px + 1, py + 1, alpha(e.sparkle, (float) Math.sin(p * Math.PI)));
			}
		}
		if (a > sx) flash(g, a, cy, k.glow, k.core, motion && !k.still ? t : -1, u, k.tick ? 1 : 1.6 * (1 - 0.65 * u), k.tick, k.still ? 0.6f : 1);
		if (e1 > e0) flash(g, e1, cy, e.glow, e.core, motion ? t + 0.8 : -1, 0, 1.6, false, 0.6f);
		g.pose().popMatrix();
		icon(g, k.icon, x, cy - 3);
	}

	private static void segment(GuiGraphicsExtractor g, int from, int to, int cy, int c1, int c2, int glow) {
		if (to <= from) return;
		g.fill(from, cy - 2, to, cy - 1, alpha(glow, 0.35f));
		g.fill(from, cy + 2, to, cy + 3, alpha(glow, 0.35f));
		g.fill(from, cy - 1, to, cy, 0xFF000000 | mix(c1, c2, 0.6f));
		g.fill(from, cy, to, cy + 1, 0xFF000000 | c1);
		g.fill(from, cy + 1, to, cy + 2, 0xFF000000 | mix(c1, 0, 0.3f));
	}

	private static void flash(GuiGraphicsExtractor g, int x, int cy, int glow, int core, double t, float u, double period, boolean tick, float size) {
		double p = t < 0 ? 0.5 : (t / period) % 1;
		double pulse = tick ? Math.max(0, 1 - p * 3) : spike(p);
		double halo = (2.4 + (tick ? 0 : (1 + u) * Math.sin(Math.PI * p))) * size;
		float haloAlpha = (float) (t < 0 ? 0.2 : tick ? 0.25 + 0.35 * pulse : 0.25 + 0.3 * Math.sin(Math.PI * p));
		disc(g, x, cy, (int) Math.round(halo), alpha(glow, haloAlpha));
		int streak = (int) Math.round((3.5 + (3.5 + 3 * u) * pulse) * size), rise = (int) Math.round((1.6 + (2 + 2 * u) * pulse) * size);
		if (t < 0) {
			streak = Math.round(2.4f * size * 1.6f);
			rise = 1;
		}
		for (int i = 1; i <= streak; i++) {
			int c = alpha(core, 0.9f * (1 - (i - 1) / (float) streak));
			g.fill(x - i, cy, x - i + 1, cy + 1, c);
			g.fill(x + i, cy, x + i + 1, cy + 1, c);
		}
		for (int i = 1; i <= rise; i++) {
			int c = alpha(core, 0.8f * (1 - (i - 1) / (float) rise));
			g.fill(x, cy - i, x + 1, cy - i + 1, c);
			g.fill(x, cy + i, x + 1, cy + i + 1, c);
		}
		float flick = 1;
		if (u > 0.4f && t >= 0) {
			double fp = (t / (0.5 - 0.3 * u)) % 1;
			float[] keys = {1, 0.25f, 1, 0.6f, 1, 0.15f, 1};
			int i = (int) (fp * 6);
			flick = keys[i] + (keys[i + 1] - keys[i]) * (float) (fp * 6 - i);
		}
		g.fill(x, cy, x + 1, cy + 1, alpha(0xFFFFFF, flick));
	}

	private static double spike(double p) {
		if (p < 0.45) return 0.15 * p / 0.45;
		if (p < 0.5) return 0.15 + 0.85 * (p - 0.45) / 0.05;
		if (p < 0.55) return 1 - 0.85 * (p - 0.5) / 0.05;
		return 0.15 * (1 - (p - 0.55) / 0.45);
	}

	private static void particles(GuiGraphicsExtractor g, Look k, int sx, int a, int cy, float u, double t) {
		if (k.drift == Drift.NONE || a - sx < 3) return;
		int count = 7 + Math.round(u * 5), seed = k.drift.ordinal() * 7;
		float j = u * 1.5f;
		for (int i = 0; i < count; i++) {
			int n = i + seed;
			double x = sx + 2 + rnd(n + 1, Math.max(1, a - sx - 3)), d = (1.4 + rnd(n + 7, 1.2)) * (1 - 0.6 * u), y = 0, alpha;
			int color = i % 2 == 0 ? k.p1 : k.p2;
			double dur = switch (k.drift) {
				case SPARK -> d * 0.7;
				case HEAL -> d + 1;
				case DRIP -> d + 0.4;
				case BUBBLE -> d + 0.6;
				case PRESS -> d * 0.8;
				case SNOW -> d + 0.8;
				case SAND -> 0.9 * (1 - 0.4 * u);
				default -> d;
			};
			double p = ((t + rnd(n + 3, dur)) / dur) % 1, rise = Math.sin(Math.PI * p);
			alpha = rise;
			switch (k.drift) {
				case EMBER -> {
					y = -5 * p;
					x += (1.4 - j) * p + Math.sin(Math.PI * p) * (j - 0.8) * 0.5;
				}
				case SPARK -> y = -1.8 + rnd(n + 5, 3.6);
				case HEAL -> {
					y = -4 * p;
					alpha = 0.9 * rise;
				}
				case DRIP -> y = 4.5 * p * p;
				case BUBBLE -> {
					y = -6 * p;
					x += Math.sin(p * Math.PI * 2) * (0.5 + j);
					alpha = 0.8 * rise;
				}
				case PRESS -> {
					y = (n % 2 == 0 ? 5 : -5) * (1 - p);
					x += (n % 2 == 0 ? -1 : 1) * j * p;
				}
				case SNOW -> {
					y = -7 + 7 * p;
					x += Math.sin(p * Math.PI * 2) * (0.6 + j);
				}
				case HAZE -> {
					y = -6 * p;
					x += Math.sin(p * Math.PI * 2) * (0.4 + j);
					alpha = 0.7 * rise;
				}
				case SAND -> {
					y = 5 * p;
					alpha = p < 0.5 ? 1 : 2 * (1 - p);
				}
				default -> {}
			}
			int px = (int) Math.round(x), py = cy + (int) Math.round(y);
			g.fill(px, py, px + 1, py + 1, alpha(color, (float) alpha));
		}
		if (k.drift == Drift.SNOW) for (int i = 0; i < Math.round(u * 8); i++) {
			double p = (t / 2.2 + rnd(i + 43, 1)) % 1;
			int px = sx + 2 + (int) rnd(i + 41, Math.max(1, a - sx - 3)), py = cy - 1 + (int) rnd(i + 45, 3);
			g.fill(px, py, px + 1, py + 1, alpha(0xFFFFFF, (float) Math.sin(Math.PI * p)));
		}
	}

	private static void icon(GuiGraphicsExtractor g, String[] rows, int x, int y) {
		for (int j = 0; j < rows.length; j++)
			for (int i = 0; i < rows[j].length(); i++) {
				Integer c = PAL.get(rows[j].charAt(i));
				if (c != null) g.fill(x + i, y + j, x + i + 1, y + j + 1, 0xFF000000 | c);
			}
	}

	private static void disc(GuiGraphicsExtractor g, int cx, int cy, int r, int argb) {
		for (int dy = -r; dy <= r; dy++) {
			int dx = (int) Math.sqrt(r * r - dy * dy + 0.5);
			g.fill(cx - dx, cy + dy, cx + dx + 1, cy + dy + 1, argb);
		}
	}

	private static double rnd(int i, double m) {
		double v = Math.sin(i * 12.9898) * 43758.5453;
		return (v - Math.floor(v)) * m;
	}

	private static int alpha(int rgb, float a) {
		return Math.round(clamp(a) * 255) << 24 | rgb & 0xFFFFFF;
	}

	private static int mix(int a, int b, float t) {
		int r = (int) ((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t);
		int g = (int) ((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t);
		int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
		return r << 16 | g << 8 | bl;
	}

	private static float clamp(float v) {
		return Math.max(0, Math.min(1, v));
	}

	private SagaBars() {}
}
