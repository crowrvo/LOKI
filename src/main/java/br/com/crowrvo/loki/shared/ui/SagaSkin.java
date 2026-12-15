package br.com.crowrvo.loki.shared.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;

final class SagaSkin {
	static final int DARK = 0x0A0604, GOLD = 0xC99A2E, LIGHT = 0xE8C060, PURPLE = 0xAA55FF;
	private static final int BACKDROP = 0xF00C0806;
	private static final int BUTTON = 0xE01C140D, BUTTON_HOVER = 0xE02C2013, BUTTON_ON = 0xE03C2C12;

	static boolean draw(GuiGraphicsExtractor g, String path, int x, int y, int w, int h, float alpha) {
		switch (PlainSkin.style(path)) {
			case SPRITE -> {
				return false;
			}
			case SKIP -> ornament(g, path, x, y, w, h, alpha);
			case BACKDROP -> g.fill(x, y, x + w, y + h, fade(BACKDROP, alpha));
			case FILL -> g.fill(x, y, x + w, y + h, fade(0x50000000, alpha));
			case PANEL -> band(g, x, y, w, h, alpha);
			case WELL -> well(g, x, y, w, h, alpha);
			case RIM -> frame(g, x, y, w, h, GOLD, alpha);
			case PURPLE_RIM -> frame(g, x, y, w, h, PURPLE, alpha);
			case BUTTON -> button(g, x, y, w, h, BUTTON, 0x90, alpha);
			case HOVER -> {
				button(g, x, y, w, h, BUTTON_HOVER, 0xFF, alpha);
				g.fill(x, y, x + w, y + h, fade(0x18000000 | LIGHT, alpha));
			}
			case ON -> {
				button(g, x, y, w, h, BUTTON_ON, 0xFF, alpha);
				g.fill(x + 2, y + h - 2, x + w - 2, y + h - 1, fade(0xFF000000 | GOLD, alpha));
			}
			case SLOT -> g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0x48000000);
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
		for (int i = 0; i < w; i += step) {
			int s = Math.min(step, w - i);
			float edge = Math.min(1f, Math.min(i + s / 2f, w - i - s / 2f) / feather);
			float a = alpha * edge * edge;
			if (a <= 0.01f) continue;
			g.fill(x + i, y, x + i + s, y + h, fade(0xC8000000 | DARK, a));
			g.fill(x + i, y, x + i + s, y + 1, fade(0xD0000000 | GOLD, a));
			g.fill(x + i, y + h - 1, x + i + s, y + h, fade(0xD0000000 | GOLD, a));
		}
	}

	static void frame(GuiGraphicsExtractor g, int x, int y, int w, int h, int color, float alpha) {
		if (w <= 0 || h <= 0) return;
		int feather = Math.clamp(w / 5, 2, 24), step = 2;
		for (int i = 0; i < w; i += step) {
			int s = Math.min(step, w - i);
			float edge = Math.min(1f, Math.min(i + s / 2f, w - i - s / 2f) / feather);
			float a = alpha * edge * edge;
			if (a <= 0.01f) continue;
			g.fill(x + i, y, x + i + s, y + 1, fade(0xF0000000 | color, a));
			g.fill(x + i, y + h - 1, x + i + s, y + h, fade(0xF0000000 | color, a));
		}
	}

	private static void well(GuiGraphicsExtractor g, int x, int y, int w, int h, float alpha) {
		g.fill(x, y, x + w, y + h, fade(0x38000000, alpha));
	}

	private static void button(GuiGraphicsExtractor g, int x, int y, int w, int h, int fill, int line, float alpha) {
		if (w <= 0 || h <= 0) return;
		g.fill(x, y, x + w, y + h, fade(0x70000000 | fill & 0xFFFFFF, alpha));
		g.fill(x + 2, y + h - 1, x + w - 2, y + h, fade(line << 24 | GOLD, alpha));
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
