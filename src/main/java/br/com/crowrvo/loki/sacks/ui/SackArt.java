package br.com.crowrvo.loki.sacks.ui;

import br.com.crowrvo.loki.prices.domain.Prices;
import br.com.crowrvo.loki.prices.infra.PriceRepo;
import br.com.crowrvo.loki.sacks.domain.Sacks;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.shared.ui.Theme;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Locale;

final class SackArt {
	record Hit(int x, int y, int w, int h, int slot, int button, Runnable local) {
		boolean contains(double mx, double my) {
			return mx >= x && my >= y && mx < x + w && my < y + h;
		}
	}

	static void title(GuiGraphicsExtractor g, Font font, String text, int x, int y, int w) {
		Component label = Theme.title("§6" + text);
		int tw = font.width(label) + 16, tx = x + (w - tw) / 2, ty = y - Theme.NAMEPLATE_H / 2;
		Theme.nameplate(g, tx, ty, tw, 1f);
		g.text(font, label, tx + 8, ty + 4, Theme.WHITE, true);
	}

	static boolean button(GuiGraphicsExtractor g, Font font, String text, int x, int y, int w, boolean selected, int mx, int my) {
		boolean hover = mx >= x && my >= y && mx < x + w && my < y + 16;
		Theme.button(g, x, y, w, 16, hover, selected);
		Component label = fit(font, RawText.fromLegacy(text, '§'), w - 6);
		g.text(font, label, x + (w - font.width(label)) / 2, y + 4, selected ? Theme.YELLOW : Theme.WHITE, true);
		return hover;
	}

	static int width(Font font, String text) {
		return font.width(RawText.fromLegacy(text, '§')) + 14;
	}

	static void bar(GuiGraphicsExtractor g, int x, int y, int w, float fill) {
		g.fill(x, y, x + w, y + 2, Theme.TRACK);
		int f = Math.round(w * fill);
		int color = fill >= 1 ? Theme.RED_FILL : fill >= 0.9f ? Theme.AMBER : Theme.GREEN_FILL;
		if (f > 0) g.fill(x, y, x + f, y + 2, color);
	}

	static int rarity(String name) {
		if (name.length() >= 2 && name.charAt(0) == '§') {
			ChatFormatting f = ChatFormatting.getByCode(name.charAt(1));
			TextColor c = f == null ? null : TextColor.fromLegacyFormat(f);
			if (c != null) return 0xFF000000 | c.getValue();
		}
		return Theme.GRAY;
	}

	static double unit(String id) {
		if (id == null) return 0;
		Prices.Quote q = PriceRepo.quote(id);
		return q == null ? 0 : q.value();
	}

	static String amount(long n) {
		return n < 100_000 ? String.format(Locale.ROOT, "%,d", n) : Prices.coins(n);
	}

	static String coins(double n) {
		return Prices.coins(n);
	}

	static Component fit(Font font, Component c, int w) {
		if (font.width(c) <= w) return c;
		String s = RawText.toLegacy(c);
		while (s.length() > 1 && font.width(RawText.fromLegacy(s + "…", '§')) > w) s = s.substring(0, s.length() - 1);
		return RawText.fromLegacy(s + "…", '§');
	}

	static void tooltip(GuiGraphicsExtractor g, ItemStack stack, int mx, int my) {
		if (stack != null && !stack.isEmpty()) g.setTooltipForNextFrame(Minecraft.getInstance().font, stack, mx, my);
	}

	static void text(GuiGraphicsExtractor g, Font font, String legacy, int x, int y) {
		g.text(font, RawText.fromLegacy(legacy, '§'), x, y, Theme.WHITE, true);
	}

	static void textRight(GuiGraphicsExtractor g, Font font, String legacy, int right, int y) {
		Component c = RawText.fromLegacy(legacy, '§');
		g.text(font, c, right - font.width(c), y, Theme.WHITE, true);
	}

	static void scrollbar(GuiGraphicsExtractor g, int x, int top, int h, int scroll, int max, int content) {
		if (max <= 0) return;
		int knob = Math.max(12, h * h / content), ky = top + (h - knob) * scroll / max;
		g.fill(x, top, x + 2, top + h, Theme.TRACK);
		g.fill(x, ky, x + 2, ky + knob, Theme.KNOB);
	}

	static List<String> gemTiers(List<Sacks.Tier> tiers) {
		return tiers.stream().filter(t -> t.count() > 0).map(t -> Sacks.tierColor(t.name()) + t.name().charAt(0) + (t.name().equals("Flawless") ? "l" : t.name().equals("Fine") ? "i" : "") + " §e" + amount(t.count())).toList();
	}

	private SackArt() {}
}
