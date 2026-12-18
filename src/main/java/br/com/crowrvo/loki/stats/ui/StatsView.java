package br.com.crowrvo.loki.stats.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.shared.skyblock.infra.Menus;
import br.com.crowrvo.loki.shared.skyblock.ui.MenuRedesigns;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.shared.ui.Theme;
import br.com.crowrvo.loki.stats.domain.StatMenu;
import br.com.crowrvo.loki.stats.domain.StatMenu.Category;
import br.com.crowrvo.loki.stats.domain.StatMenu.Control;
import br.com.crowrvo.loki.stats.domain.StatMenu.Stat;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ContainerInput;

import java.util.ArrayList;
import java.util.List;

public final class StatsView implements MenuRedesigns.View {
	private static final int CELL = 20, CARD_W = 150, GAP = 6, BUTTON_H = 16, LINE = 10;

	private record Hit(int x, int y, int w, int h, int slot) {
		boolean contains(double mx, double my) {
			return mx >= x && my >= y && mx < x + w && my < y + h;
		}
	}

	private final AbstractContainerScreen<?> screen;
	private final List<Hit> hits = new ArrayList<>();
	private StatMenu menu;
	private Object read;
	private boolean vanilla;
	private int scroll;

	private StatsView(AbstractContainerScreen<?> screen) {
		this.screen = screen;
	}

	public static void register() {
		MenuRedesigns.register(screen -> LokiClient.CONFIG.menus.stats && StatMenu.is(Menus.title(screen)) ? new StatsView(screen) : null);
	}

	@Override
	public void render(GuiGraphicsExtractor g, int mx, int my) {
		var slots = Menus.slots(screen);
		if (slots != read) {
			read = slots;
			StatMenu next = StatMenu.read(Menus.title(screen), slots);
			if (!next.controls().isEmpty()) menu = next;
		}
		if (menu == null) return;
		hits.clear();
		int sw = g.guiWidth(), sh = g.guiHeight();
		g.fill(0, 0, sw, sh, 0xB0000000);
		if (menu.categories().isEmpty()) breakdown(g, mx, my, sw, sh);
		else sheet(g, mx, my, sw, sh);
	}

	private void sheet(GuiGraphicsExtractor g, int mx, int my, int sw, int sh) {
		Font font = Theme.font();
		int cols = Math.max(1, Math.min(4, (sw - 120 - 40) / (CARD_W + GAP)));
		List<Category> cats = menu.categories();
		int[] heights = new int[cols];
		int[] col = new int[cats.size()], top = new int[cats.size()];
		for (int i = 0; i < cats.size(); i++) {
			int c = 0;
			for (int k = 1; k < cols; k++) if (heights[k] < heights[c]) c = k;
			col[i] = c;
			top[i] = heights[c];
			heights[c] += 16 + cats.get(i).lines().size() * LINE + GAP;
		}
		int gridH = 0;
		for (int h : heights) gridH = Math.max(gridH, h);
		int leftW = 3 * CELL + 8, gridW = cols * CARD_W + (cols - 1) * GAP, total = leftW + 14 + gridW;
		int viewH = Math.min(gridH, sh - 90);
		scroll = Math.clamp(scroll, 0, Math.max(0, gridH - viewH));
		int x0 = (sw - total) / 2, y0 = Math.max(36, (sh - viewH - BUTTON_H - 20) / 2);
		Theme.panel(g, x0 - 12, y0 - 26, total + 24, viewH + BUTTON_H + 46);
		Component title = Theme.title("§6Stats & Equipment");
		g.text(font, title, (sw - font.width(title)) / 2, y0 - 17, Theme.WHITE, true);

		int hover = -1;
		for (int slot : menu.gear()) {
			int c = slot % 9, r = slot / 9;
			int x = x0 + 4 + (c - 1) * CELL, y = y0 + (r - 1) * CELL;
			if (r == 5) {
				x = x0 + 4 + CELL;
				y = y0 + 4 * CELL + 6;
			}
			Theme.slot(g, x, y);
			g.item(Menus.stack(screen, slot), x, y);
			if (mx >= x && my >= y && mx < x + 16 && my < y + 16) hover = slot;
		}

		int gx = x0 + leftW + 14;
		g.enableScissor(gx, y0, gx + gridW, y0 + viewH);
		for (int i = 0; i < cats.size(); i++) {
			Category cat = cats.get(i);
			int x = gx + col[i] * (CARD_W + GAP), y = y0 + top[i] - scroll, h = 12 + cat.lines().size() * LINE;
			boolean over = my >= y0 && my < y0 + viewH && mx >= x && my >= y && mx < x + CARD_W && my < y + h;
			Theme.button(g, x, y, CARD_W, h, over, false);
			g.text(font, fit(font, cat.name(), CARD_W - 8), x + 4, y + 3, Theme.WHITE, true);
			for (int k = 0; k < cat.lines().size(); k++)
				g.text(Minecraft.getInstance().font, fit(Minecraft.getInstance().font, cat.lines().get(k), CARD_W - 8), x + 4, y + 14 + k * LINE, Theme.WHITE, true);
			if (my >= y0 && my < y0 + viewH) hits.add(new Hit(x, y, CARD_W, h, cat.slot()));
		}
		g.disableScissor();
		controls(g, font, mx, my, sw, y0 + viewH + 8);
		if (hover >= 0) g.setTooltipForNextFrame(Minecraft.getInstance().font, Menus.stack(screen, hover), mx, my);
	}

	private void breakdown(GuiGraphicsExtractor g, int mx, int my, int sw, int sh) {
		Font font = Theme.font(), vanillaFont = Minecraft.getInstance().font;
		int w = 160, h = 20, cols = Math.max(1, Math.min(3, (sw - 40) / (w + GAP)));
		List<Stat> stats = menu.stats();
		int rows = Math.max(1, (stats.size() + cols - 1) / cols);
		int gridW = cols * w + (cols - 1) * GAP, gridH = rows * (h + 4);
		int x0 = (sw - gridW) / 2, y0 = Math.max(36, (sh - gridH - BUTTON_H - 20) / 2);
		Theme.panel(g, x0 - 12, y0 - 26, gridW + 24, gridH + BUTTON_H + 42);
		Component title = Theme.title("§6" + menu.title());
		g.text(font, title, (sw - font.width(title)) / 2, y0 - 17, Theme.WHITE, true);
		int hover = -1;
		for (int i = 0; i < stats.size(); i++) {
			Stat s = stats.get(i);
			int x = x0 + i % cols * (w + GAP), y = y0 + i / cols * (h + 4);
			boolean over = mx >= x && my >= y && mx < x + w && my < y + h;
			Theme.button(g, x, y, w, h, over, false);
			g.item(Menus.stack(screen, s.slot()), x + 2, y + 2);
			g.text(vanillaFont, fit(vanillaFont, s.name(), w - 24), x + 21, y + 6, Theme.WHITE, true);
			hits.add(new Hit(x, y, w, h, s.slot()));
			if (over) hover = s.slot();
		}
		controls(g, font, mx, my, sw, y0 + gridH + 6);
		if (hover >= 0) g.setTooltipForNextFrame(vanillaFont, Menus.stack(screen, hover), mx, my);
	}

	private void controls(GuiGraphicsExtractor g, Font font, int mx, int my, int sw, int y) {
		int bw = 90, gap = 5, n = menu.controls().size();
		int x = (sw - (n * bw + (n - 1) * gap)) / 2;
		for (Control c : menu.controls()) {
			boolean hover = mx >= x && my >= y && mx < x + bw && my < y + BUTTON_H;
			Theme.button(g, x, y, bw, BUTTON_H, hover, false);
			Component text = fit(font, "§f" + c.name(), bw - 6);
			g.text(font, text, x + (bw - font.width(text)) / 2, y + 4, Theme.WHITE, true);
			hits.add(new Hit(x, y, bw, BUTTON_H, c.slot()));
			if (hover) g.setTooltipForNextFrame(Minecraft.getInstance().font, Menus.stack(screen, c.slot()), mx, my);
			x += bw + gap;
		}
	}

	private static Component fit(Font font, String legacy, int w) {
		Component c = RawText.fromLegacy(legacy, '§');
		if (font.width(c) <= w) return c;
		String s = legacy;
		while (s.length() > 1 && font.width(RawText.fromLegacy(s + "…", '§')) > w) s = s.substring(0, s.length() - 1);
		return RawText.fromLegacy(s + "…", '§');
	}

	@Override
	public boolean allowClick(MouseButtonEvent event) {
		for (Hit h : hits) {
			if (!h.contains(event.x(), event.y())) continue;
			Menus.click(screen, h.slot(), Menus.button(event), ContainerInput.PICKUP);
			break;
		}
		return false;
	}

	@Override
	public boolean allowScroll(double amount) {
		scroll -= (int) (amount * 20);
		return false;
	}

	@Override
	public boolean allowKey(KeyEvent event) {
		if (event.key() == InputConstants.KEY_TAB) {
			vanilla = !vanilla;
			return false;
		}
		return true;
	}

	@Override
	public boolean active() {
		return !vanilla;
	}

	@Override
	public void close() {}
}
