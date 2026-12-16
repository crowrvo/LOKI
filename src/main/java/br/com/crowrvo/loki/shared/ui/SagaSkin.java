package br.com.crowrvo.loki.shared.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;

final class SagaSkin {
	static final int DARK = 0x0A0604, GOLD = 0xC99A2E, LIGHT = 0xE8C060, PURPLE = 0xAA55FF;
	private static final int BACKDROP = 0xF00C0806;
	static final int INK = 0x2A1E14, SHADOW = 0x7A5A1A, SPARK = 0xFFF1C2, EMBER = 0xB3260E, FLAME = 0xFF5A1F, FIRE = 0xFF7A2A;
	private static final int SURFACE_TOP = 0x120C0F, SURFACE_BOTTOM = 0x0A0709;

	static boolean draw(GuiGraphicsExtractor g, String path, int x, int y, int w, int h, float alpha) {
		switch (PlainSkin.style(path)) {
			case SPRITE -> {
				return false;
			}
			case SKIP -> ornament(g, path, x, y, w, h, alpha);
			case BACKDROP -> g.fill(x, y, x + w, y + h, fade(BACKDROP, alpha));
			case FILL -> g.fill(x, y, x + w, y + h, fade(0x50000000, alpha));
			case PANEL -> surface(g, x, y, w, h, alpha);
			case WELL -> well(g, x, y, w, h, alpha);
			case FIELD -> field(g, x, y, w, h, alpha);
			case RIM -> rim(g, x, y, w, h, GOLD, LIGHT, alpha);
			case PURPLE_RIM -> rim(g, x, y, w, h, 0x6A3DFF, 0xB57BFF, alpha);
			case BUTTON -> button(g, x, y, w, h, alpha);
			case HOVER -> hover(g, x, y, w, h, alpha);
			case ON -> on(g, x, y, w, h, alpha);
			case SLOT -> {
				g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0x59000000);
				if (w == Theme.SLOT && h == Theme.SLOT) Theme.corners(g, x, y, 0xFF000000 | SHADOW);
				else brackets(g, x, y, w, h, 3, 0xFF000000 | SHADOW);
			}
			case SELECTION -> {
				g.fill(x + 1, y + 2, x + w - 1, y + h - 1, 0x30000000 | LIGHT);
				g.fill(x + 1, y + h - 3, x + w - 1, y + h - 1, 0xFF000000 | LIGHT);
			}
			case BAR -> bar(g, x + 11, y, w - 22, h, alpha);
			case BAR_THIN -> bar(g, x + 7, y, w - 15, h, alpha);
			case ARROW -> arrow(g, x, y, w, h);
		}
		return true;
	}

	static void band(GuiGraphicsExtractor g, int x, int y, int w, int h, float alpha) {
		if (w <= 0 || h <= 0) return;
		int feather = Math.clamp(w / 5, 2, 24), step = 2;
		int solidFrom = Math.min(feather, w / 2), solidTo = w - solidFrom;
		if (solidTo > solidFrom) {
			g.fill(x + solidFrom, y, x + solidTo, y + h, fade(0xC8000000 | DARK, alpha));
			g.fill(x + solidFrom, y, x + solidTo, y + 1, fade(0xD0000000 | GOLD, alpha));
			g.fill(x + solidFrom, y + h - 1, x + solidTo, y + h, fade(0xD0000000 | GOLD, alpha));
		}
		for (int i = 0; i < w; i += step) {
			if (i >= solidFrom && i < solidTo) {
				i = solidTo - step;
				continue;
			}
			int s = Math.min(step, w - i);
			float edge = Math.min(1f, Math.min(i + s / 2f, w - i - s / 2f) / feather);
			float a = alpha * edge * edge;
			if (a <= 0.01f) continue;
			g.fill(x + i, y, x + i + s, y + h, fade(0xC8000000 | DARK, a));
			g.fill(x + i, y, x + i + s, y + 1, fade(0xD0000000 | GOLD, a));
			g.fill(x + i, y + h - 1, x + i + s, y + h, fade(0xD0000000 | GOLD, a));
		}
	}

	static void surface(GuiGraphicsExtractor g, int x, int y, int w, int h, float alpha) {
		if (w <= 0 || h <= 0) return;
		for (int i = 0, bands = Math.max(1, Math.min(h, 8)); i < bands; i++) {
			int y0 = y + h * i / bands, y1 = y + h * (i + 1) / bands;
			g.fill(x, y0, x + w, y1, fade(0xF0000000 | mix(SURFACE_TOP, SURFACE_BOTTOM, i / (float) Math.max(1, bands - 1)), alpha));
		}
		outline(g, x, y, w, h, fade(0xC0000000 | GOLD, alpha));
		outline(g, x + 1, y + 1, w - 2, h - 2, fade(0xFF000000 | INK, alpha));
		if (w < 12 || h < 12) return;
		int light = fade(0xFF000000 | LIGHT, alpha), gold = fade(0xFF000000 | GOLD, alpha);
		for (int c = 0; c < 4; c++) {
			boolean right = (c & 1) == 1, bottom = c >= 2;
			int cx = right ? x + w - 1 : x, cy = bottom ? y + h - 1 : y, dx = right ? -1 : 1, dy = bottom ? -1 : 1;
			for (int i = 0; i < 9; i++) {
				int color = i < 5 ? light : gold;
				px(g, cx + dx * i, cy, color);
				px(g, cx, cy + dy * i, color);
			}
			if (w >= 40 && h >= 40) {
				int gx = cx + dx * 3, gy = cy + dy * 3, fire = fade(0xFF000000 | FIRE, alpha);
				px(g, gx, gy - 1, fire);
				px(g, gx - 1, gy, fire);
				px(g, gx + 1, gy, fire);
				px(g, gx, gy + 1, fire);
				px(g, gx, gy, fade(0xFF000000 | SPARK, alpha));
			}
		}
	}

	static void divider(GuiGraphicsExtractor g, int x, int y, int w, boolean arcane) {
		int line = arcane ? 0x6A3DFF : GOLD, gem = arcane ? 0xB57BFF : FIRE, core = arcane ? 0x5FE3FF : SPARK, mid = x + w / 2;
		int ramp = Math.max(1, (int) (w * 0.3f)), steps = Math.min(ramp, 6), base = 0xFF000000 | line;
		float scale = arcane ? 0.6f : 1f;
		for (int s = 0; s < steps; s++) {
			int a = ramp * s / steps, b = ramp * (s + 1) / steps;
			int c = fade(base, scale * (s + 0.5f) / steps);
			g.fill(x + a, y + 2, x + b, y + 3, c);
			g.fill(x + w - b, y + 2, x + w - a, y + 3, c);
		}
		int solid = fade(base, scale);
		if (mid - 2 > x + ramp) g.fill(x + ramp, y + 2, mid - 2, y + 3, solid);
		if (x + w - ramp > mid + 3) g.fill(mid + 3, y + 2, x + w - ramp, y + 3, solid);
		g.fill(mid, y, mid + 1, y + 5, 0xFF000000 | gem);
		g.fill(mid - 1, y + 1, mid + 2, y + 4, 0xFF000000 | gem);
		g.fill(mid - 2, y + 2, mid + 3, y + 3, 0xFF000000 | gem);
		px(g, mid, y + 2, 0xFF000000 | core);
	}

	static void handle(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean openLeft, boolean pointRight, boolean hover) {
		for (int i = 0; i < w; i++) {
			int c = mix(openLeft ? SURFACE_TOP : SURFACE_BOTTOM, openLeft ? SURFACE_BOTTOM : SURFACE_TOP, i / (float) Math.max(1, w - 1));
			g.fill(x + i, y, x + i + 1, y + h, 0xF0000000 | c);
		}
		int line = hover ? 0xFF000000 | LIGHT : 0xC0000000 | GOLD;
		int outer = openLeft ? x + w - 1 : x;
		g.fill(x, y, x + w, y + 1, line);
		g.fill(x, y + h - 1, x + w, y + h, line);
		g.fill(outer, y, outer + 1, y + h, line);
		int corner = openLeft ? x + w - 4 : x;
		g.fill(corner, y - 1, corner + 4, y, 0xFF000000 | LIGHT);
		g.fill(corner, y + h, corner + 4, y + h + 1, 0xFF000000 | GOLD);
		int cx = x + w / 2, gem = hover ? FIRE : GOLD;
		for (int gy : new int[]{y + 5, y + h - 8}) {
			g.fill(cx - 1, gy, cx + 1, gy + 3, 0xFF000000 | gem);
			g.fill(cx - 2, gy + 1, cx + 2, gy + 2, 0xFF000000 | gem);
		}
		String[] chev = {"g...", "lg..", "wlg.", "lg..", "g..."};
		int ox = cx - 2, oy = y + h / 2 - 3;
		for (int r = 0; r < 5; r++)
			for (int c = 0; c < 4; c++) {
				char ch = chev[r].charAt(pointRight ? c : 3 - c);
				if (ch == '.') continue;
				int col = switch (ch) {
					case 'w' -> SPARK;
					case 'l' -> hover ? 0xFFB347 : LIGHT;
					default -> hover ? FLAME : GOLD;
				};
				g.fill(ox + c, oy + r, ox + c + 1, oy + r + 1, 0xFF000000 | col);
			}
	}

	static void tab(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean hover, boolean on) {
		int b = y + h - 1;
		if (on) {
			g.fill(x + w / 4, b - 3, x + w - w / 4, b - 1, 0x66000000 | EMBER);
			g.fill(x + w / 6, b - 1, x + w - w / 6, b, 0x99000000 | FIRE);
			g.fill(x, b, x + w, b + 1, 0xFF000000 | LIGHT);
		} else {
			if (hover) g.fill(x + 2, b - 1, x + w - 2, b, 0x66000000 | FLAME);
			g.fill(x, b, x + w, b + 1, 0xFF000000 | (hover ? GOLD : INK));
		}
	}

	private static void field(GuiGraphicsExtractor g, int x, int y, int w, int h, float alpha) {
		g.fill(x, y, x + w, y + h - 1, fade(0x40000000, alpha));
		g.fill(x, y + h - 1, x + w, y + h, fade(0x99000000 | GOLD, alpha));
	}

	private static void rim(GuiGraphicsExtractor g, int x, int y, int w, int h, int line, int corner, float alpha) {
		if (w <= 0 || h <= 0) return;
		outline(g, x, y, w, h, fade(0x90000000 | line, alpha));
		brackets(g, x, y, w, h, Math.min(5, Math.min(w, h) / 3), fade(0xFF000000 | corner, alpha));
	}

	private static void button(GuiGraphicsExtractor g, int x, int y, int w, int h, float alpha) {
		if (w <= 0 || h <= 0) return;
		g.fill(x, y, x + w, y + h, fade(0xE6000000 | 0x1A120C, alpha));
		g.fill(x, y, x + w, y + 1, fade(0xFF000000 | INK, alpha));
		g.fill(x + 2, y + h - 1, x + w - 2, y + h, fade(0x99000000 | GOLD, alpha));
	}

	private static void hover(GuiGraphicsExtractor g, int x, int y, int w, int h, float alpha) {
		if (w <= 0 || h <= 0) return;
		g.fill(x, y, x + w, y + h, fade(0xF0000000 | 0x241810, alpha));
		g.fill(x, y, x + w, y + 1, fade(0x66000000 | GOLD, alpha));
		if (h > 4) g.fill(x + 2, y + h - 3, x + w - 2, y + h - 1, fade(0x59000000 | FLAME, alpha));
		g.fill(x + 1, y + h - 1, x + w - 1, y + h, fade(0xFF000000 | LIGHT, alpha));
	}

	private static void on(GuiGraphicsExtractor g, int x, int y, int w, int h, float alpha) {
		if (w <= 0 || h <= 0) return;
		g.fill(x, y, x + w, y + h, fade(0xF0000000 | 0x3A2410, alpha));
		g.fill(x + 1, y + 1, x + w - 1, y + 2, fade(0x33000000 | SPARK, alpha));
		if (h > 6) g.fill(x + 4, y + h - 4, x + w - 4, y + h - 2, fade(0x73000000 | FIRE, alpha));
		g.fill(x, y + h - 2, x + w, y + h, fade(0xFF000000 | LIGHT, alpha));
	}

	private static void brackets(GuiGraphicsExtractor g, int x, int y, int w, int h, int len, int color) {
		int r = x + w - 1, b = y + h - 1;
		g.fill(x, y, x + len, y + 1, color);
		g.fill(x, y, x + 1, y + len, color);
		g.fill(r - len + 1, y, r + 1, y + 1, color);
		g.fill(r, y, r + 1, y + len, color);
		g.fill(x, b, x + len, b + 1, color);
		g.fill(x, b - len + 1, x + 1, b + 1, color);
		g.fill(r - len + 1, b, r + 1, b + 1, color);
		g.fill(r, b - len + 1, r + 1, b + 1, color);
	}

	private static void outline(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
		if (w <= 0 || h <= 0) return;
		g.fill(x, y, x + w, y + 1, color);
		g.fill(x, y + h - 1, x + w, y + h, color);
		g.fill(x, y + 1, x + 1, y + h - 1, color);
		g.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
	}

	private static void px(GuiGraphicsExtractor g, int x, int y, int color) {
		g.fill(x, y, x + 1, y + 1, color);
	}

	private static int mix(int a, int b, float t) {
		int r = (int) ((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t);
		int gr = (int) ((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t);
		int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
		return r << 16 | gr << 8 | bl;
	}

	private static void well(GuiGraphicsExtractor g, int x, int y, int w, int h, float alpha) {
		g.fill(x, y, x + w, y + h, fade(0x38000000, alpha));
	}

	private static void bar(GuiGraphicsExtractor g, int x, int y, int w, int h, float alpha) {
		if (w <= 0) return;
		g.fill(x, y, x + w, y + h, fade(0x60000000, alpha));
		g.fill(x, y + h - 1, x + w, y + h, fade(0xA0000000 | GOLD, alpha));
	}

	private static void ornament(GuiGraphicsExtractor g, String path, int x, int y, int w, int h, float alpha) {
		if (alpha < 0.3f || !path.equals("chain_small")) return;
		g.fill(x + 1, y + h / 2, x + w - 1, y + h / 2 + 1, fade(0xA0000000 | GOLD, alpha));
	}

	private static void arrow(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		int mid = y + h / 2, head = Math.min(h / 2, 5), color = 0xFF000000 | GOLD;
		g.fill(x + 2, mid - 1, x + w - head, mid + 1, color);
		for (int i = 0; i < head; i++) g.fill(x + w - head + i, mid - head + i + 1, x + w - head + i + 1, mid + head - i, color);
	}

	private static int fade(int argb, float alpha) {
		return alpha >= 1 ? argb : (int) ((argb >>> 24) * alpha) << 24 | argb & 0xFFFFFF;
	}

	private SagaSkin() {}
}
