package br.com.crowrvo.loki.hall.ui;

import br.com.crowrvo.loki.hall.domain.HallEntry;
import br.com.crowrvo.loki.hall.domain.HallPreview;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.shared.ui.Theme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

final class HallMinimal {
	private static final int COLS = 4, CELL_W = 96, CELL_H = 30, GAP = 4, HEAD = 12;

	static void render(HallScreen.View view, GuiGraphicsExtractor g, Font font, int mx, int my) {
		int sw = g.guiWidth(), sh = g.guiHeight();
		List<List<HallEntry>> groups = new ArrayList<>();
		int rows = 0;
		for (HallEntry.Group group : HallEntry.Group.values()) {
			List<HallEntry> list = new ArrayList<>();
			for (HallEntry e : HallEntry.values()) if (e.group == group && e != HallEntry.CLOSE && view.present(e)) list.add(e);
			groups.add(list);
			rows += (list.size() + COLS - 1) / COLS;
		}
		int cols = Math.max(1, Math.min(COLS, (sw - 24) / (CELL_W + GAP)));
		if (cols < COLS) {
			rows = 0;
			for (List<HallEntry> list : groups) rows += (list.size() + cols - 1) / cols;
		}
		int w = cols * (CELL_W + GAP) - GAP + 20;
		int closeW = 50, gameW = EscapeMenu.width(font);
		boolean ownRow = gameW + closeW + 24 > w;
		int h = 26 + groups.size() * (HEAD + 2) + rows * (CELL_H + GAP) + 22 + (ownRow ? EscapeMenu.H + 4 : 0);
		int x = (sw - w) / 2, y = Math.max(2, (sh - h) / 2);
		Theme.panel(g, x, y, w, h);
		Component title = Theme.title("§6§lSkyBlock");
		g.text(font, title, x + (w - font.width(title)) / 2, y + 8, Theme.WHITE, true);
		int cy = y + 24;
		HallEntry tip = null;
		for (int gi = 0; gi < groups.size(); gi++) {
			List<HallEntry> list = groups.get(gi);
			if (list.isEmpty()) continue;
			HallEntry.Group group = HallEntry.Group.values()[gi];
			g.text(font, Theme.title((group == HallEntry.Group.LOKI ? "§d" : "§6") + group.label), x + 10, cy, Theme.WHITE, true);
			cy += HEAD + 2;
			for (int i = 0; i < list.size(); i++) {
				HallEntry e = list.get(i);
				int bx = x + 10 + i % cols * (CELL_W + GAP), by = cy + i / cols * (CELL_H + GAP);
				boolean hover = mx >= bx && my >= by && mx < bx + CELL_W && my < by + CELL_H;
				if (hover) tip = e;
				cell(view, g, font, e, bx, by, hover);
				view.addHit(bx, by, CELL_W, CELL_H, e);
			}
			cy += (list.size() + cols - 1) / cols * (CELL_H + GAP);
		}
		int closeX = x + w - closeW - 10, closeY = y + h - 20;
		EscapeMenu.draw(view, g, font, ownRow ? x + (w - gameW) / 2 : x + 10, ownRow ? closeY - EscapeMenu.H - 4 : closeY, mx, my);
		boolean hover = mx >= closeX && my >= closeY && mx < closeX + closeW && my < closeY + 15;
		Theme.button(g, closeX, closeY, closeW, 15, hover, false);
		g.text(font, RawText.fromLegacy("§c✖ Close", '§'), closeX + 6, closeY + 4, Theme.WHITE, true);
		view.addHit(closeX, closeY, closeW, 15, HallEntry.CLOSE);
		if (tip != null) view.tooltip(g, tip, mx, my);
	}

	private static void cell(HallScreen.View view, GuiGraphicsExtractor g, Font font, HallEntry e, int x, int y, boolean hover) {
		Theme.button(g, x, y, CELL_W, CELL_H, hover, false);
		icon(g, e, x + 15, y + CELL_H / 2);
		HallPreview p = view.preview(e);
		String head = (e.group == HallEntry.Group.LOKI ? "§d" : "§6") + view.label(e) + (e.key != 0 ? " §8" + e.key : "");
		g.text(font, RawText.fromLegacy(head, '§'), x + 30, y + 6, Theme.WHITE, true);
		String sub = p.locked() != null ? "§cLocked" : e == HallEntry.PETS && !p.subject().isEmpty() ? p.subject() : e == HallEntry.LEVELING && !p.subject().isEmpty() ? "§bLv " + p.subject() : p.value();
		if (sub.isEmpty()) return;
		String plain = TabWidgets.strip(sub);
		String shown = font.width(plain) > CELL_W - 34 ? font.plainSubstrByWidth(plain, CELL_W - 40) + "…" : null;
		g.text(font, shown != null ? Component.literal("§7" + shown) : RawText.fromLegacy(sub, '§'), x + 30, y + 17, Theme.GRAY, true);
		if (p.progress() >= 0) {
			int bw = CELL_W - 34;
			g.fill(x + 30, y + CELL_H - 4, x + 30 + bw, y + CELL_H - 3, 0xFF3A2A1C);
			g.fill(x + 30, y + CELL_H - 4, x + 30 + (int) (bw * Math.min(1, p.progress())), y + CELL_H - 3, Theme.XP_FILL);
		}
	}

	private static void icon(GuiGraphicsExtractor g, HallEntry e, int cx, int cy) {
		if (e.icon.startsWith("menu_")) Theme.glyph(g, e.icon + "_large", cx - 12, cy - 12, 24);
		else if (e.icon.startsWith("hall/icon_")) Theme.glyph(g, "hall/icon_small_" + e.icon.substring(10), cx - 8, cy - 8, 17);
		else Theme.glyph(g, e.icon, cx - 8, cy - 8, 16);
	}

	private HallMinimal() {}
}
