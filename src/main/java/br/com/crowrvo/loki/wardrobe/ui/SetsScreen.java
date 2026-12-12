package br.com.crowrvo.loki.wardrobe.ui;

import br.com.crowrvo.loki.shared.skyblock.infra.Menus;
import br.com.crowrvo.loki.shared.ui.Theme;
import br.com.crowrvo.loki.wardrobe.domain.Outfits;
import br.com.crowrvo.loki.wardrobe.domain.Outfits.Outfit;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

import java.util.List;

final class SetsScreen extends DressingView {
	private static final List<String> ARMOR = List.of("helmet", "chestplate", "leggings", "boots");
	private static final int GAP = 6, HEAD = 16, ROW = 20, FOOT = 14;

	private Outfits.Sets sets;

	SetsScreen(AbstractContainerScreen<?> screen) {
		super(screen);
	}

	@Override
	boolean read() {
		Outfits.Sets next = Outfits.sets(Menus.title(screen), Menus.slots(screen));
		if (next != null && !next.outfits().isEmpty()) sets = next;
		return sets != null;
	}

	@Override
	void draw(GuiGraphicsExtractor g, Font font, int mx, int my) {
		int n = sets.outfits().size(), sw = g.guiWidth(), sh = g.guiHeight();
		int cw = Math.max(26, Math.min(40, (sw - 20 - (n - 1) * GAP) / Math.max(1, n)));
		int ch = HEAD + 4 * ROW + FOOT, total = n * cw + (n - 1) * GAP;
		int x0 = (sw - total) / 2, y0 = Math.max(30, (sh - ch - BUTTON_H - 20) / 2);
		Theme.panel(g, x0 - 10, y0 - 14, total + 20, ch + BUTTON_H + 34);
		title(g, font, sets.kind().title, x0 - 10, y0 - 14, total + 20);

		for (int i = 0; i < n; i++) {
			Outfit o = sets.outfits().get(i);
			int x = x0 + i * (cw + GAP), y = y0;
			boolean hover = mx >= x && my >= y && mx < x + cw && my < y + ch;
			boolean usable = o.state() == Outfits.State.READY || o.state() == Outfits.State.EQUIPPED;
			Theme.inset(g, x, y, cw, ch);
			if (o.state() == Outfits.State.EQUIPPED) Theme.frame(g, x - 2, y - 2, cw + 4, ch + 4);
			else if (hover && usable) g.fill(x + 2, y + 2, x + cw - 2, y + ch - 2, 0x20FFE8A0);
			centered(g, font, Theme.title("§6" + roman(o.number())), x + cw / 2, y + 4);
			if (usable) hits.add(new Hit(x, y, cw, ch, o.button(), null));
			for (int r = 0; r < o.pieces().size(); r++) {
				String marker = sets.kind() == Outfits.Kind.ARMOR ? ARMOR.get(r) : null;
				item(g, o.pieces().get(r).slot(), marker, x + (cw - 16) / 2, y + HEAD + r * ROW, mx, my, false);
			}
			if (o.state() == Outfits.State.LOCKED || o.bare() && o.state() != Outfits.State.EQUIPPED)
				g.fill(x + 1, y + HEAD - 2, x + cw - 1, y + HEAD + 4 * ROW, 0x80000000);
			centered(g, font, fit(font, status(o), cw - 2), x + cw / 2, y + ch - FOOT + 2);
			if (hover && !usable) tooltip(g, o.button(), mx, my);
		}
		nav(g, font, sets.nav(), sets.page(), sets.pages(), sw / 2, y0 + ch + 10, mx, my);
	}

	private static String status(Outfit o) {
		return switch (o.state()) {
			case EQUIPPED -> "§aWorn";
			case READY -> o.bare() ? "§8Empty" : "§7Ready";
			case LOCKED -> "§cLocked";
			case EMPTY -> "§8Empty";
		};
	}

	private static String roman(int n) {
		String[] r = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
		return n >= 0 && n < r.length ? r[n] : String.valueOf(n);
	}
}
