package br.com.crowrvo.loki.shared.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.shared.skyblock.MenusConfig;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.shared.ui.mixin.FontAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GlyphSource;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.font.glyphs.EffectGlyph;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;

public final class Theme {
	public static final int GOLD = 0xFFFFAA00;
	public static final int YELLOW = 0xFFFFFF55;
	public static final int WHITE = 0xFFFFFFFF;
	public static final int GRAY = 0xFFAAAAAA;
	public static final int DARK_GRAY = 0xFF555555;
	public static final int GREEN = 0xFF55FF55;
	public static final int RED = 0xFFFF5555;
	public static final int AQUA = 0xFF55FFFF;
	public static final int LIGHT_PURPLE = 0xFFFF55FF;
	public static final int DARK_GRAY_ON_WOOD = 0xFF8C7A5C;

	public static final int GREEN_FILL = 0xFF2E8B3A;
	public static final int RED_FILL = 0xFF8B2E2E;
	public static final int GOLD_FILL = 0xFFC99A2E;
	public static final int TRACK = 0xFF3A2A1C;
	public static final int KNOB = 0xFFF2C94C;
	public static final int HIGHLIGHT = 0x40FFAA00;

	public static final int PANEL_BORDER = 22;
	public static final int PANEL_EDGE = 10;
	public static final int BUTTON_MIN = 14;
	public static final int FIELD_H = 18;
	public static final int ICON_BUTTON = 16;

	private static final Identifier PANEL = sprite("panel");
	private static final Identifier PANEL_CREST = sprite("panel_crest");
	private static final Identifier FIELD = sprite("field");
	private static final Identifier INSET = sprite("inset");
	private static final Identifier CLOTH = sprite("cloth");
	private static final Identifier PLANKS = sprite("planks");
	private static final Identifier HUD_BAR = sprite("hud_bar");
	private static final Identifier HUD_BAR_THIN = sprite("hud_bar_thin");
	private static final Identifier HUD_SOCKET = sprite("hud_socket");
	private static final Identifier HUD_SOCKET_WIDE = sprite("hud_socket_wide");
	public static final int HUD_BAR_H = 13, HUD_THIN_H = 7, ICON = 21, SOCKET = 22;
	private static final Identifier FRAME = sprite("frame");
	private static final Identifier FRAME_PURPLE = sprite("frame_purple");
	private static final Identifier BUTTON = sprite("button");
	private static final Identifier BUTTON_HOVER = sprite("button_hover");
	private static final Identifier BUTTON_SELECTED = sprite("button_selected");

	public static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		blit(g, PANEL, x, y, w, h);
		blit(g, PANEL_CREST, x + (w - 32) / 2, y, 32, 22);
	}

	public static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h, float alpha) {
		blit(g, PANEL, x, y, w, h, alpha);
		blit(g, PANEL_CREST, x + (w - 32) / 2, y, 32, 22, alpha);
	}

	public static int logo(GuiGraphicsExtractor g, int x, int y) {
			Font font = font();
			g.text(font, "LOKI", x, y + (FIELD_H - 8) / 2, GOLD, true);
			return x + font.width("LOKI");
	}

	public static void field(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		blit(g, FIELD, x, y, w, h);
	}

	public static void inset(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		if (saga()) return;
		blit(g, CLOTH, x + 3, y + 3, w - 6, h - 6);
		blit(g, INSET, x, y, w, h);
	}

	public static void frame(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		blit(g, CLOTH, x + 2, y + 2, w - 4, h - 4);
		blit(g, FRAME, x, y, w, h);
	}

	public static void framePurple(GuiGraphicsExtractor g, int x, int y, int w, int h, float alpha) {
		blit(g, FRAME_PURPLE, x, y, w, h, alpha);
	}

	public static void button(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean hover, boolean selected) {
		if (hover) UiSounds.hovered();
		blit(g, selected ? BUTTON_SELECTED : hover ? BUTTON_HOVER : BUTTON, x, y, w, h);
	}

	public static void handle(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean openLeft, boolean pointRight, boolean hover) {
		if (hover) UiSounds.hovered();
		SagaSkin.handle(g, x, y, w, h, openLeft, pointRight, hover);
	}

	public static void tab(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean hover, boolean on) {
		if (!saga()) {
			button(g, x, y, w, h, hover, on);
			return;
		}
		if (hover) UiSounds.hovered();
		SagaSkin.tab(g, x, y, w, h, hover, on);
	}

	public static void iconButton(GuiGraphicsExtractor g, Font font, int x, int y, String icon, int color, boolean hover) {
		button(g, x, y, ICON_BUTTON, ICON_BUTTON, hover, false);
		g.text(font, icon, x + (ICON_BUTTON - font.width(icon) + 2) / 2, y + (ICON_BUTTON - 8) / 2 + 1, color, true);
	}

	public static final int EMERALD = 0xFF2FB34A;
	public static final int RUBY = 0xFFC8283C;
	public static final int SAPPHIRE = 0xFF2F6BD8;
	public static final int AMBER = 0xFFD8902F;

	public static final int HEALTH_FILL = 0xFFC0282F;
	public static final int MANA_FILL = 0xFF2F5FD0;
	public static final int OVERFLOW_FILL = 0xFF35C8D8;
	public static final int ARCANE_FILL = 0xFF9B59E8;
	public static final int FOOD_FILL = 0xFFC07A2A;
	public static final int AIR_FILL = 0xFF8FD0F0;
	public static final int PRESSURE_FILL = 0xFF3C4FC0, PRESSURE_TEXT = 0xFF8FA8FF;
	public static final int FUEL_FILL = 0xFF2F9E3A, FUEL_TEXT = 0xFF55C860;
	public static final int WATER_FILL = 0xFF2F6FD8;
	public static final int COLD_FILL = 0xFF7FD8FF, COLD_TEXT = 0xFFAEEBFF, HEAT_FILL = 0xFFE8502A, HEAT_TEXT = 0xFFFF8A50;
	public static final int XP_FILL = 0xFF6FCF2F;
	public static final int VITALITY_FILL = 0xFFB0305A;

	public static void hudBar(GuiGraphicsExtractor g, int x, int y, int w, float fraction, int fill, float overlay, int overlayFill, boolean liquid) {
		if (!saga()) {
			blit(g, CLOTH, x + 12, y + 2, w - 23, 9);
			blit(g, HUD_BAR, x, y, w, HUD_BAR_H);
		}
		int ix = x + 12, iw = w - 24, fw = Math.round(iw * Math.clamp(fraction, 0, 1));
		if (saga()) track(g, ix, y + 2, iw, 9);
		if (liquid) liquidSegment(g, ix, y + 2, fw, iw, 9, fill);
		else fillSegment(g, ix, y + 2, fw, 9, fill);
		if (overlay > 0) fillSegment(g, ix, y + 2, Math.round(iw * Math.clamp(overlay, 0, 1)), 9, overlayFill);
	}

	public static void hudBarSplit(GuiGraphicsExtractor g, int x, int y, int w, float first, int firstFill, float second, int secondFill, boolean liquid) {
		if (!saga()) {
			blit(g, CLOTH, x + 12, y + 2, w - 23, 9);
			blit(g, HUD_BAR, x, y, w, HUD_BAR_H);
		}
		int ix = x + 12, iw = w - 24;
		if (saga()) track(g, ix, y + 2, iw, 9);
		int w1 = Math.round(iw * Math.clamp(first, 0, 1));
		int w2 = Math.round(iw * Math.clamp(second, 0, 1 - Math.clamp(first, 0, 1)));
		if (liquid) {
			liquidSegment(g, ix, y + 2, w1, w2 > 0 ? w1 : iw, 9, firstFill);
			mysticSegment(g, ix + w1, y + 2, w2, iw - w1, 9);
		} else {
			fillSegment(g, ix, y + 2, w1, 9, firstFill);
			fillSegment(g, ix + w1, y + 2, w2, 9, secondFill);
		}
	}

	public static void fuelBar(GuiGraphicsExtractor g, int x, int y, int w, float fraction, float tilt, int fill, boolean liquid) {
		if (!saga()) {
			blit(g, CLOTH, x + 12, y + 2, w - 23, 9);
			blit(g, HUD_BAR, x, y, w, HUD_BAR_H);
		}
		int ix = x + 12, iw = w - 24, h = 9, top = y + 2;
		if (saga()) track(g, ix, top, iw, h);
		float level = iw * Math.clamp(fraction, 0, 1);
		if (!liquid) {
			fillSegment(g, ix, top, Math.round(level), h, fill);
			return;
		}
		if (level <= 0) return;
		double t = (System.currentTimeMillis() % 100_000) / 1000.0;
		int[] rows = new int[h];
		for (int r = 0; r < h; r++) {
			double lean = tilt * (h / 2.0 - r) / (h / 2.0);
			double wave = Math.sin(r * 0.9 + t * 4.5) * 1.3 + Math.sin(r * 0.45 - t * 2.3) * 0.9;
			rows[r] = (int) Math.round(Math.clamp(level + lean + wave, 0, iw));
			g.fill(ix, top + r, ix + rows[r], top + r + 1, shade(fill, 18 - r * 7));
			if (rows[r] > 1 && rows[r] < iw) g.fill(ix + rows[r] - 1, top + r, ix + rows[r], top + r + 1, shade(fill, 70));
		}
		for (int i = 0; i < rows[0]; i++) {
			double crest = Math.sin(i * 0.35 - t * 5) + 0.5 * Math.sin(i * 0.8 + t * 3.1);
			g.fill(ix + i, top, ix + i + 1, top + 1, shade(fill, crest > 0.7 ? 75 : crest < -0.9 ? -35 : 40));
			double sheen = Math.sin(i * 0.2 - t * 3);
			if (sheen > 0.85 && i < rows[h / 2]) g.fill(ix + i, top + 1, ix + i + 1, top + h - 1, (int) ((sheen - 0.85) * 6.6 * 0x40) << 24 | 0xFFFFFF);
		}
		int bubbles = Math.max(3, (int) level / 6);
		for (int b = 0; b < bubbles; b++) {
			double life = (t * 1.3 + b * 0.61) % 1.0;
			int by = h - 2 - (int) (life * (h - 2));
			int bx = (int) ((b + 0.5) * level / bubbles + Math.sin(t * 6 + b * 2.1) * 2);
			if (bx < 0 || bx >= rows[by] - 1) continue;
			g.fill(ix + bx, top + by, ix + bx + (b % 3 == 0 ? 2 : 1), top + by + 1, shade(fill, 80));
		}
	}

	public static void hudBarThin(GuiGraphicsExtractor g, int x, int y, int w, float fraction, int fill) {
		hudBarThin(g, x, y, w, fraction, fill, false);
	}

	public static void hudBarThin(GuiGraphicsExtractor g, int x, int y, int w, float fraction, int fill, boolean liquid) {
		if (!saga()) {
			blit(g, CLOTH, x + 7, y + 1, w - 15, 4);
			blit(g, HUD_BAR_THIN, x, y, w, HUD_THIN_H);
		}
		if (saga()) track(g, x + 8, y + 1, w - 17, 4);
		int fw = Math.round((w - 17) * Math.clamp(fraction, 0, 1));
		if (liquid) liquidSegment(g, x + 8, y + 1, fw, w - 17, 4, fill);
		else fillSegment(g, x + 8, y + 1, fw, 4, fill);
	}


	private static void track(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xA0000000);
		g.fill(x - 2, y - 2, x - 1, y + h + 2, 0xFF000000 | SagaSkin.GOLD);
		g.fill(x + w + 1, y - 2, x + w + 2, y + h + 2, 0xFF000000 | SagaSkin.GOLD);
	}

	public static void divider(GuiGraphicsExtractor g, int x, int y, int w) {
		divider(g, x, y, w, false);
	}

	public static void divider(GuiGraphicsExtractor g, int x, int y, int w, boolean arcane) {
		if (saga()) SagaSkin.divider(g, x, y, w, arcane);
		else g.fill(x, y + 2, x + w, y + 3, vanilla() ? 0xFF555555 : PlainSkin.PANEL_EDGE);
	}

	public static final int DIVIDER_H = 5;

	public enum Glow {
		GOLD(0xF3D27A, 0xC99A2E, 0x7A5A1A), FIRE(0xFFE9B0, 0xFFB347, 0xB3260E), MAGIC(0xF0E4FF, 0xB57BFF, 0x3A1FB0);

		final int text, mid, outer;

		Glow(int text, int mid, int outer) {
			this.text = text;
			this.mid = mid;
			this.outer = outer;
		}
	}

	public static void neon(GuiGraphicsExtractor g, Font font, Component text, int x, int y, Glow glow) {
		if (!saga()) {
			g.text(font, text, x, y, 0xFF000000 | glow.text, true);
			return;
		}
		Component plain = Component.empty().append(text.getString()).withStyle(text.getStyle().withColor((net.minecraft.network.chat.TextColor) null));
		for (int dx = -1; dx <= 1; dx++)
			for (int dy = -1; dy <= 1; dy++)
				if (dx != 0 || dy != 0) g.text(font, plain, x + dx, y + dy, 0x30000000 | glow.outer, false);
		for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) g.text(font, plain, x + d[0], y + d[1], 0x55000000 | glow.mid, false);
		g.text(font, plain, x, y, 0xFF000000 | glow.text, false);
	}

	public static void outlined(GuiGraphicsExtractor g, Font font, String text, int x, int y, int color) {
		int shadow = color & 0xFF000000;
		for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) g.text(font, text, x + d[0], y + d[1], shadow, false);
		g.text(font, text, x, y, color, false);
	}

	public static final int STRIP_H = 12;

	public static void strip(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		SagaSkin.band(g, x, y, w, h, 1f);
	}

	public static final int THERMO_W = 11, THERMO_H = 54;
	private static final int THERMO_OUTLINE = 0xFF1A1008, THERMO_GOLD = 0xFFE0A82E;

	public static void thermometer(GuiGraphicsExtractor g, int x, int y, float fraction, int fill) {
		int tubeX = x + 2, tubeW = 7, tubeH = THERMO_H - 9, bulbY = y + tubeH - 2;
		g.fill(tubeX, y, tubeX + tubeW, y + tubeH, THERMO_OUTLINE);
		g.fill(tubeX + 1, y + 1, tubeX + tubeW - 1, y + tubeH, THERMO_GOLD);
		blit(g, CLOTH, tubeX + 2, y + 2, tubeW - 4, tubeH - 2);
		disc(g, x + 6, bulbY + 5, 5, THERMO_OUTLINE);
		disc(g, x + 6, bulbY + 5, 4, THERMO_GOLD);
		disc(g, x + 6, bulbY + 5, 3, fill);
		int inner = tubeH - 4, level = Math.round(inner * Math.clamp(fraction, 0, 1));
		fillSegment(g, tubeX + 2, y + 2 + inner - level, 3, level + 2, fill);
		for (int i = 1; i < 5; i++) g.fill(tubeX + tubeW, y + i * tubeH / 5, tubeX + tubeW + 2, y + i * tubeH / 5 + 1, THERMO_GOLD);
	}

	public static final int BAR_HOUSING_W = 238, BAR_HOUSING_H = 51, BAR_WELL_X = 20, BAR_LIFT = 8, BAR_WING_H = 24;
	public static final int BAR_TRAY_INNER = 15, BAR_TRAY_OUTER = 30;

	public static void barHousing(GuiGraphicsExtractor g, int x, int y, int w) {
		if (saga()) return;
		blit(g, sprite("bar_housing"), x, y + BAR_LIFT, w, BAR_HOUSING_H - BAR_LIFT);
	}

	public static void barWing(GuiGraphicsExtractor g, int x, int y, int w, boolean left) {
		if (saga()) return;
		blit(g, PLANKS, x + (left ? 29 : 15), y + 6, w - 44, 10);
		blit(g, sprite(left ? "bar_wing_left" : "bar_wing_right"), x, y, w, BAR_WING_H);
	}

	public static final int CHAIN_LINK = 8, CHAIN_H = 7;

	public static void chain(GuiGraphicsExtractor g, int x, int y, int w) {
		for (int i = 0; i < w; i += CHAIN_LINK) blit(g, sprite("chain_small"), x + i, y, CHAIN_LINK, CHAIN_H);
	}

	private static final java.util.Map<String, Boolean> SPRITES = new java.util.HashMap<>();

	public static boolean hasSprite(String name) {
		return SPRITES.computeIfAbsent(name, n -> Minecraft.getInstance().getResourceManager()
				.getResource(Identifier.fromNamespaceAndPath("loki", "textures/gui/sprites/" + n + ".png")).isPresent());
	}

	public static void glyph(GuiGraphicsExtractor g, String name, int x, int y, int w, int h) {
		blit(g, sprite(name), x, y, w, h);
	}

	public static void glyph(GuiGraphicsExtractor g, String name, int x, int y, int size) {
		blit(g, sprite(name), x, y, size, size);
	}

	public static final int SLOT = 18, RESULT_SLOT = 26, RUNE_ARROW_W = 22, RUNE_ARROW_H = 12;

	public static void slot(GuiGraphicsExtractor g, int x, int y) {
		if (!saga()) blit(g, CLOTH, x + 2, y + 2, 12, 12);
		blit(g, sprite("inv_slot"), x - 1, y - 1, SLOT, SLOT);
	}

	public static final int LOCK_MARK = 0xFFFF5A1F;

	private static final Identifier CORNERS = sprite("saga/corners");

	public static void slotCorners(GuiGraphicsExtractor g, int x, int y, int rgb) {
		corners(g, x - 1, y - 1, 0xFF000000 | rgb);
	}

	static void corners(GuiGraphicsExtractor g, int x, int y, int argb) {
		g.blitSprite(RenderPipelines.GUI_TEXTURED, CORNERS, x, y, SLOT, SLOT, argb);
	}

	public static void slotMidpoints(GuiGraphicsExtractor g, int x, int y, int color) {
		int l = x - 1, t = y - 1, r = x + 16, b = y + 16;
		g.fill(x + 6, t, x + 10, t + 1, color);
		g.fill(x + 6, b, x + 10, b + 1, color);
		g.fill(l, y + 6, l + 1, y + 10, color);
		g.fill(r, y + 6, r + 1, y + 10, color);
	}

	public static void markedSlot(GuiGraphicsExtractor g, String marker, int x, int y) {
		if (vanilla()) {
			VanillaSkin.slot(g, x - 1, y - 1, SLOT, SLOT);
			VanillaSkin.blit(g, VanillaSkin.mc("container/slot/" + marker), x, y, 16, 16, 1);
			return;
		}
		blit(g, CLOTH, x + 2, y + 2, 12, 12);
		blit(g, sprite("inv_" + marker), x - 1, y - 1, SLOT, SLOT);
	}

	public static void resultSlot(GuiGraphicsExtractor g, int x, int y) {
		blit(g, sprite("inv_result"), x - 5, y - 5, RESULT_SLOT, RESULT_SLOT);
	}

	public static void runeArrow(GuiGraphicsExtractor g, int x, int y) {
		blit(g, sprite("inv_arrow"), x, y, RUNE_ARROW_W, RUNE_ARROW_H);
	}

	public static final int NAIL = 9, SEAL = 20, NOTICE_HEADER_H = 20, NOTICE_BORDER = 16;

	public static void board(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		blit(g, PLANKS, x, y, w, h);
	}

	public static void notice(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		blit(g, sprite("notice_note"), x, y, w, h);
	}

	public static void noticeHeader(GuiGraphicsExtractor g, int x, int y, int w) {
		blit(g, sprite("notice_header"), x, y, w, NOTICE_HEADER_H);
	}

	public static void nail(GuiGraphicsExtractor g, int x, int y) {
		blit(g, sprite("notice_nail"), x - NAIL / 2, y - NAIL / 2, NAIL, NAIL);
	}

	public static void seal(GuiGraphicsExtractor g, int x, int y) {
		blit(g, sprite("notice_seal"), x - SEAL / 2, y - SEAL / 2, SEAL, SEAL);
	}

	public static void icon(GuiGraphicsExtractor g, String name, int x, int y) {
		blit(g, sprite("icon_" + name), x, y, ICON, ICON);
	}

	public static void hotbar(GuiGraphicsExtractor g, int x, int y, int slots) {
		if (vanilla() || saga()) {
			int w = VanillaSkin.HOTBAR_W, h = VanillaSkin.HOTBAR_H, body = Math.min(slots, 9) * 20 + 1;
			g.blitSprite(RenderPipelines.GUI_TEXTURED, VanillaSkin.HOTBAR, w, h, 0, 0, x, y, body, h);
			g.blitSprite(RenderPipelines.GUI_TEXTURED, VanillaSkin.HOTBAR, w, h, w - 1, 0, x + body, y, 1, h);
			return;
		}
		for (int i = 0; i < slots; i++) blit(g, sprite("hotbar_slot"), x - 1 + i * 20, y, 23, 22);
		blit(g, sprite("hotbar_cap_left"), x - 8, y, 7, 22);
		blit(g, sprite("hotbar_cap_right"), x + slots * 20 + 2, y, 7, 22);
	}

	public static void hotbarSelection(GuiGraphicsExtractor g, int x, int y) {
		if (vanilla() || saga()) {
			g.blitSprite(RenderPipelines.GUI_TEXTURED, VanillaSkin.HOTBAR_SELECTION, x, y, 24, 23);
			return;
		}
		blit(g, sprite("hotbar_selected"), x + 1, y - 3, 22, 24);
		g.fill(x + 4, y + 2, x + 20, y + 18, 0x38FFD24A);
	}

	public static void nameplate(GuiGraphicsExtractor g, int x, int y, int w, float alpha) {
		nameplate(g, x, y, w, NAMEPLATE_H, alpha);
	}

	public static void nameplate(GuiGraphicsExtractor g, int x, int y, int w, int h, float alpha) {
		blit(g, CLOTH, x + 2, y + 2, w - 4, h - 4, alpha);
		blit(g, FRAME, x, y, w, h, alpha);
	}

	public static final int NAMEPLATE_H = 16;

	private static final FontDescription NORSE = new FontDescription.Resource(sprite("norse"));

	private static Font norseFont, norseBase;

	public static boolean hudMotion() {
		return LokiClient.CONFIG.performance.hudAnimations;
	}

	public static boolean menuMotion() {
		return LokiClient.CONFIG.performance.menuAnimations;
	}

	public static boolean saga() {
		return LokiClient.CONFIG.menus.skin == MenusConfig.Skin.SAGA;
	}

	public static boolean vanilla() {
		return LokiClient.CONFIG.menus.skin == MenusConfig.Skin.VANILLA;
	}

	private static boolean norse() {
		return LokiClient.CONFIG.menus.norseFont && saga();
	}

	public static void box(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		box(g, x, y, w, h, 0);
	}

	public static void box(GuiGraphicsExtractor g, int x, int y, int w, int h, int edge) {
		if (vanilla() && edge == 0) VanillaSkin.tooltip(g, x, y, w, h, 1);
		else if (saga() && edge == 0) SagaSkin.surface(g, x, y, w, h, 1);
		else PlainSkin.box(g, x, y, w, h, PlainSkin.PANEL, edge != 0 ? edge : PlainSkin.PANEL_EDGE);
	}

	public static Font font() {
		Font vanilla = Minecraft.getInstance().font;
		if (!norse()) return vanilla;
		if (norseBase != vanilla) {
			Font.Provider base = ((FontAccessor) vanilla).loki$provider();
			norseFont = new Font(new Font.Provider() {
				@Override
				public GlyphSource glyphs(FontDescription font) {
					return base.glyphs(font.equals(FontDescription.DEFAULT) ? NORSE : font);
				}

				@Override
				public EffectGlyph effect() {
					return base.effect();
				}
			});
			norseBase = vanilla;
		}
		return norseFont;
	}

	public static Component title(Component text) {
		return norse() ? text.copy().withStyle(s -> s.withFont(NORSE)) : text;
	}

	public static Component title(String legacy) {
		return title(RawText.fromLegacy(legacy, '§'));
	}

	public static void socketWide(GuiGraphicsExtractor g, int x, int y, int w) {
		if (saga()) return;
		blit(g, CLOTH, x + 4, y + 4, w - 8, 14);
		blit(g, HUD_SOCKET_WIDE, x, y, w, SOCKET);
	}

	public static void hotbarGem(GuiGraphicsExtractor g, int x, int y) {
		if (saga()) return;
		blit(g, sprite("hotbar_gem"), x, y - 3, 22, 7);
	}

	public static void runeGlow(GuiGraphicsExtractor g, int cx, int cy, int rgb) {
		double t = (System.currentTimeMillis() % 100_000) / 1000.0;
		double breath = hudMotion() ? 0.5 + 0.5 * Math.sin(t * 2 * Math.PI / 2.6) : 0.6;
		int light = shade(rgb, 90) & 0xFFFFFF;
		disc(g, cx, cy, 5, (int) (breath * 0x30) << 24 | light);
		disc(g, cx, cy, 3, (int) (breath * 0x40) << 24 | light);
	}

	private static void disc(GuiGraphicsExtractor g, int cx, int cy, int r, int argb) {
		if ((argb >>> 24) == 0) return;
		for (int dy = -r; dy <= r; dy++) {
			int dx = (int) Math.round(Math.sqrt(r * r - dy * dy));
			g.fill(cx - dx, cy + dy, cx + dx, cy + dy + 1, argb);
		}
	}

	public static void socket(GuiGraphicsExtractor g, int x, int y) {
		if (saga()) return;
		blit(g, CLOTH, x + 4, y + 4, 14, 14);
		blit(g, HUD_SOCKET, x, y, SOCKET, SOCKET);
	}

	private static void liquidSegment(GuiGraphicsExtractor g, int x, int y, int w, int max, int h, int color) {
		if (w <= 0) return;
		double t = (System.currentTimeMillis() % 100_000) / 1000.0;
		boolean edge = w > 3 && w < max;
		for (int r = 0; r < h; r++) {
			int sway = edge ? (int) Math.round(Math.sin(r * 0.7 + t * 3) * 1.0) : 0;
			int rw = Math.clamp(w + sway, 0, max);
			g.fill(x, y + r, x + rw, y + r + 1, shade(color, 16 - r * 6));
		}
		for (int i = 0; i < w; i++) {
			double swell = Math.sin(i * 0.22 - t * 2.2);
			g.fill(x + i, y, x + i + 1, y + 1, shade(color, 42 + (int) (swell * 10)));
			double sheen = Math.sin(i * 0.12 - t * 1.4);
			if (sheen > 0.8) g.fill(x + i, y + 1, x + i + 1, y + h - 1, (int) ((sheen - 0.8) * 5 * 0x30) << 24 | 0xFFFFFF);
		}
		int bubbles = Math.max(2, w / 9);
		for (int b = 0; b < bubbles; b++) {
			double life = (t * 0.7 + b * 0.37) % 1.0;
			int bx = (int) ((b + 0.5) * w / bubbles + Math.sin(t * 2 + b) * 1.5);
			int by = h - 2 - (int) (life * (h - 2));
			if (bx >= 0 && bx < w - 1) g.fill(x + bx, y + by, x + bx + 1, y + by + 1, shade(color, 75));
		}
	}

	private static void mysticSegment(GuiGraphicsExtractor g, int x, int y, int w, int max, int h) {
		if (w <= 0) return;
		double t = (System.currentTimeMillis() % 100_000) / 1000.0;
		for (int i = 0; i < w; i++) {
			int col = lerp(OVERFLOW_FILL, ARCANE_FILL, 0.5 + 0.5 * Math.sin(t * 2.2 - i * 0.18));
			g.fill(x + i, y, x + i + 1, y + h - 1, col);
			g.fill(x + i, y, x + i + 1, y + 1, shade(col, 50 + (int) (Math.sin(i * 0.9 + t * 9) * 25)));
			g.fill(x + i, y + h - 1, x + i + 1, y + h, shade(col, -50));
		}
		if (w < max) {
			for (int r = 0; r < h; r++) {
				int ripple = (int) Math.round(Math.sin(r * 1.7 + t * 11) * 2.5);
				int rw = Math.clamp(w + ripple, 0, max);
				if (rw > w) g.fill(x + w, y + r, x + rw, y + r + 1, ARCANE_FILL);
			}
		}
		double band = w + 12 - (t * 40) % (w + 24);
		for (int i = Math.max(0, (int) band - 2); i < Math.min(w, (int) band + 3); i++) {
			g.fill(x + i, y + 1, x + i + 1, y + h - 1, 0x60FFFFFF);
		}
		long tick = (long) (t * 6);
		for (int s = 0; s < 5; s++) {
			long hash = (tick + s * 7919L) * 2654435761L;
			int sx = (int) Math.floorMod(hash, (long) w), sy = 1 + (int) Math.floorMod(hash >> 16, (long) Math.max(1, h - 2));
			g.fill(x + sx, y + sy, x + sx + 1, y + sy + 1, 0xFFE8FFFF);
		}
	}

	private static int lerp(int a, int b, double t) {
		int r = (int) ((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t);
		int gr = (int) ((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t);
		int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
		return 0xFF000000 | r << 16 | gr << 8 | bl;
	}

	private static void fillSegment(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
		if (w <= 0) return;
		g.fill(x, y, x + w, y + h, color);
		g.fill(x, y, x + w, y + 1, shade(color, 45));
		if (h > 2) g.fill(x, y + h - 1, x + w, y + h, shade(color, -45));
	}
	private static final String[] GEM = {
			"   o   ",
			"  oHo  ",
			" oHLMo ",
			"oLLMMDo",
			" oMMDo ",
			"  oDo  ",
			"   o   "};

	public static void gem(GuiGraphicsExtractor g, int x, int y, int color) {
		for (int j = 0; j < GEM.length; j++) {
			for (int i = 0; i < GEM[j].length(); i++) {
				int c = switch (GEM[j].charAt(i)) {
					case 'o' -> 0xFF1E1208;
					case 'H' -> 0xFFFFFFFF;
					case 'L' -> shade(color, 50);
					case 'M' -> color;
					case 'D' -> shade(color, -60);
					default -> 0;
				};
				if (c != 0) g.fill(x + i, y + j, x + i + 1, y + j + 1, c);
			}
		}
	}

	private static int shade(int argb, int d) {
		int r = Math.clamp((argb >> 16 & 255) + d, 0, 255), gr = Math.clamp((argb >> 8 & 255) + d, 0, 255), b = Math.clamp((argb & 255) + d, 0, 255);
		return 0xFF000000 | r << 16 | gr << 8 | b;
	}

	private static void blit(GuiGraphicsExtractor g, Identifier sprite, int x, int y, int w, int h) {
		blit(g, sprite, x, y, w, h, 1f);
	}

	private static void blit(GuiGraphicsExtractor g, Identifier sprite, int x, int y, int w, int h, float alpha) {
		String path = sprite.getPath();
		if (vanilla() ? VanillaSkin.draw(g, path, x, y, w, h, alpha) : saga() ? SagaSkin.draw(g, path, x, y, w, h, alpha) : PlainSkin.draw(g, path, x, y, w, h, alpha)) return;
		if (alpha >= 1) g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, w, h);
		else g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, w, h, alpha);
	}

	private static Identifier sprite(String name) {
		return Identifier.fromNamespaceAndPath("loki", name);
	}

	private Theme() {}
}
