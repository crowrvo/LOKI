package br.com.crowrvo.loki.shared.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;

final class PlainSkin {
	static final int BACKDROP = 0xFF141418;
	static final int PANEL = 0xF0202026, PANEL_EDGE = 0xFF45454F;
	static final int WELL = 0xFF101013, WELL_EDGE = 0xFF2C2C33;
	static final int BUTTON = 0xFF2B2B33, BUTTON_EDGE = 0xFF4D4D59, HOVER_EDGE = 0xFF8A8A99, ON_EDGE = 0xFFFFAA00;
	static final int SLOT = 0xFF1A1A1F, SLOT_EDGE = 0xFF3A3A43;
	static final int PURPLE_EDGE = 0xFFAA55FF;

	enum Style {SKIP, SPRITE, BACKDROP, PANEL, FILL, WELL, RIM, PURPLE_RIM, BUTTON, HOVER, ON, SLOT, SELECTION, BAR, BAR_THIN, ARROW}

	static Style style(String path) {
		if (path.startsWith("hall/profile_card")) return path.endsWith("_icon") ? Style.SPRITE : Style.FILL;
		if (path.startsWith("hall/banner")) return Style.FILL;
		if (path.startsWith("bar_button_")) return path.endsWith("_on") ? Style.ON : Style.BUTTON;
		return switch (path) {
			case "planks" -> Style.BACKDROP;
			case "panel", "hall/card", "notice_note", "bar_housing", "bar_wing_left", "bar_wing_right" -> Style.PANEL;
			case "cloth" -> Style.FILL;
			case "inset", "field", "hud_socket", "hud_socket_wide", "notice_header" -> Style.WELL;
			case "frame" -> Style.RIM;
			case "frame_purple" -> Style.PURPLE_RIM;
			case "button", "hall/button_back", "hall/button_enter", "hall/button_delete", "hall/plate", "hall/tab" -> Style.BUTTON;
			case "button_hover", "hall/plate_hover" -> Style.HOVER;
			case "button_selected", "hall/tab_on", "hall/plate_purple" -> Style.ON;
			case "inv_slot", "hotbar_slot", "inv_result", "inv_helmet", "inv_chestplate", "inv_leggings", "inv_boots", "inv_shield" -> Style.SLOT;
			case "hotbar_selected" -> Style.SELECTION;
			case "hud_bar" -> Style.BAR;
			case "hud_bar_thin" -> Style.BAR_THIN;
			case "inv_arrow" -> Style.ARROW;
			case "chain_small", "hotbar_gem", "hotbar_cap_left", "hotbar_cap_right", "panel_crest", "notice_nail", "notice_seal",
			     "hall/pedestal", "hall/medallion", "logo" -> Style.SKIP;
			default -> Style.SPRITE;
		};
	}

	static boolean draw(GuiGraphicsExtractor g, String path, int x, int y, int w, int h, float alpha) {
		switch (style(path)) {
			case SPRITE -> {
				return false;
			}
			case SKIP -> {}
			case BACKDROP -> g.fill(x, y, x + w, y + h, fade(BACKDROP, alpha));
			case FILL -> g.fill(x, y, x + w, y + h, fade(WELL, alpha));
			case PANEL -> box(g, x, y, w, h, fade(PANEL, alpha), fade(PANEL_EDGE, alpha));
			case WELL -> box(g, x, y, w, h, fade(WELL, alpha), fade(WELL_EDGE, alpha));
			case RIM -> rim(g, x, y, w, h, fade(PANEL_EDGE, alpha));
			case PURPLE_RIM -> rim(g, x, y, w, h, fade(PURPLE_EDGE, alpha));
			case BUTTON -> box(g, x, y, w, h, fade(BUTTON, alpha), fade(BUTTON_EDGE, alpha));
			case HOVER -> box(g, x, y, w, h, fade(BUTTON, alpha), fade(HOVER_EDGE, alpha));
			case ON -> box(g, x, y, w, h, fade(BUTTON, alpha), fade(ON_EDGE, alpha));
			case SLOT -> box(g, x + 1, y + 1, w - 2, h - 2, SLOT, SLOT_EDGE);
			case SELECTION -> rim(g, x, y + 2, w, h - 3, Theme.WHITE);
			case BAR -> rim(g, x + 11, y + 1, w - 22, h - 2, 0xFF000000);
			case BAR_THIN -> rim(g, x + 7, y, w - 14, h - 1, 0xFF000000);
			case ARROW -> arrow(g, x, y, w, h);
		}
		return true;
	}

	static void box(GuiGraphicsExtractor g, int x, int y, int w, int h, int fill, int edge) {
		g.fill(x, y, x + w, y + h, fill);
		rim(g, x, y, w, h, edge);
	}

	static void rim(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
		if (w <= 0 || h <= 0) return;
		g.fill(x, y, x + w, y + 1, color);
		g.fill(x, y + h - 1, x + w, y + h, color);
		g.fill(x, y + 1, x + 1, y + h - 1, color);
		g.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
	}

	private static void arrow(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		int mid = y + h / 2, head = Math.min(h / 2, 5);
		g.fill(x + 2, mid - 1, x + w - head, mid + 1, Theme.GRAY);
		for (int i = 0; i < head; i++) g.fill(x + w - head + i, mid - head + i + 1, x + w - head + i + 1, mid + head - i, Theme.GRAY);
	}

	private static int fade(int argb, float alpha) {
		return alpha >= 1 ? argb : (int) ((argb >>> 24) * alpha) << 24 | argb & 0xFFFFFF;
	}

	private PlainSkin() {}
}
