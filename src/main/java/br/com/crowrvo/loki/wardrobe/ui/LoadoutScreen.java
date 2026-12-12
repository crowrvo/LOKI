package br.com.crowrvo.loki.wardrobe.ui;

import br.com.crowrvo.loki.shared.skyblock.infra.Menus;
import br.com.crowrvo.loki.shared.ui.Theme;
import br.com.crowrvo.loki.wardrobe.domain.Outfits;
import br.com.crowrvo.loki.wardrobe.domain.Outfits.Current;
import br.com.crowrvo.loki.wardrobe.domain.Outfits.Loadout;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

final class LoadoutScreen extends DressingView {
	private static final int CELL = 20, CARD_W = 118, CARD_H = 42, GAP = 6, EXTRA_W = 120, EXTRA_H = 22;

	private Outfits.Loadouts loadouts;

	LoadoutScreen(AbstractContainerScreen<?> screen) {
		super(screen);
	}

	@Override
	boolean read() {
		Outfits.Loadouts next = Outfits.loadouts(Menus.title(screen), Menus.slots(screen));
		if (next != null && !next.loadouts().isEmpty()) loadouts = next;
		return loadouts != null;
	}

	@Override
	void draw(GuiGraphicsExtractor g, Font font, int mx, int my) {
		int sw = g.guiWidth(), sh = g.guiHeight();
		int leftW = Math.max(3 * CELL, EXTRA_W) + 8, cols = 3, rows = 4;
		int cardW = Math.max(80, Math.min(CARD_W, (sw - leftW - 60 - (cols - 1) * GAP) / cols));
		int gridW = cols * cardW + (cols - 1) * GAP, gridH = rows * CARD_H + (rows - 1) * GAP;
		int total = leftW + 16 + gridW, x0 = (sw - total) / 2;
		int bodyH = Math.max(gridH, 3 * CELL + 8 + loadouts.extras().size() * (EXTRA_H + 2) + 30);
		int y0 = Math.max(30, (sh - bodyH - BUTTON_H - 20) / 2);
		Theme.panel(g, x0 - 10, y0 - 14, total + 20, bodyH + BUTTON_H + 34);
		title(g, font, "Loadouts", x0 - 10, y0 - 14, total + 20);

		Theme.inset(g, x0, y0, leftW, bodyH);
		centered(g, font, Theme.title("§6Worn"), x0 + leftW / 2, y0 + 4);
		int gx = x0 + (leftW - 3 * CELL) / 2, gy = y0 + 16;
		for (Current c : loadouts.worn()) {
			int col = c.slot() % 9 - 1, row = c.slot() / 9 - 1;
			item(g, c.slot(), col == 1 ? marker(row) : null, gx + col * CELL + 2, gy + row * CELL, mx, my, false);
		}
		int ey = gy + 4 * CELL + 4;
		for (Current c : loadouts.extras()) {
			int ex = x0 + 4, ew = leftW - 8;
			boolean hover = mx >= ex && my >= ey && mx < ex + ew && my < ey + EXTRA_H;
			Theme.button(g, ex, ey, ew, EXTRA_H, hover, false);
			g.item(Menus.stack(screen, c.slot()), ex + 3, ey + 3);
			g.text(font, fit(font, "§e" + c.name().replace(" Slot", ""), ew - 24), ex + 22, ey + 3, Theme.WHITE, true);
			if (c.detail() != null) g.text(font, fit(font, "§7" + c.detail(), ew - 24), ex + 22, ey + 12, Theme.WHITE, true);
			hits.add(new Hit(ex, ey, ew, EXTRA_H, c.slot(), null));
			if (hover) tooltip(g, c.slot(), mx, my);
			ey += EXTRA_H + 2;
		}

		int lx = x0 + leftW + 16;
		for (Loadout l : loadouts.loadouts()) {
			int col = l.slot() % 9 - 5, row = l.slot() / 9 - 1;
			int x = lx + col * (cardW + GAP), y = y0 + row * (CARD_H + GAP);
			boolean hover = mx >= x && my >= y && mx < x + cardW && my < y + CARD_H;
			Theme.inset(g, x, y, cardW, CARD_H);
			if (hover) g.fill(x + 2, y + 2, x + cardW - 2, y + CARD_H - 2, 0x20FFE8A0);
			g.item(Menus.stack(screen, l.slot()), x + 4, y + 4);
			g.text(font, fit(font, (l.empty() ? "§8" : "§6") + l.name(), cardW - 26), x + 23, y + 5, Theme.WHITE, true);
			if (l.empty()) {
				g.text(font, fit(font, "§8Empty", cardW - 8), x + 23, y + 16, Theme.WHITE, true);
			} else {
				String armor = l.field("Helmet") != null ? l.field("Helmet") : l.field("Chestplate");
				if (armor != null) g.text(font, fit(font, "§7" + armor, cardW - 8), x + 4, y + 22, Theme.WHITE, true);
				String pet = l.field("Pet");
				if (pet != null) g.text(font, fit(font, "§7" + pet, cardW - 8), x + 4, y + 31, Theme.WHITE, true);
			}
			hits.add(new Hit(x, y, cardW, CARD_H, l.slot(), null));
			if (hover) tooltip(g, l.slot(), mx, my);
		}
		nav(g, font, loadouts.nav(), loadouts.page(), loadouts.pages(), sw / 2, y0 + bodyH + 10, mx, my);
	}

	private static String marker(int row) {
		return switch (row) {
			case 0 -> "helmet";
			case 1 -> "chestplate";
			case 2 -> "leggings";
			case 3 -> "boots";
			default -> null;
		};
	}
}
