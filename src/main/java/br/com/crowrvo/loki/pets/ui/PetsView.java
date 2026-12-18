package br.com.crowrvo.loki.pets.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.pets.domain.PetMenu;
import br.com.crowrvo.loki.pets.domain.PetMenu.Pet;
import br.com.crowrvo.loki.shared.skyblock.infra.Menus;
import br.com.crowrvo.loki.shared.skyblock.ui.MenuRedesigns;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.shared.ui.Theme;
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

public final class PetsView implements MenuRedesigns.View {
	private static final int CARD_W = 124, CARD_H = 38, GAP = 5, BUTTON_H = 16;

	private record Hit(int x, int y, int w, int h, int slot) {
		boolean contains(double mx, double my) {
			return mx >= x && my >= y && mx < x + w && my < y + h;
		}
	}

	private final AbstractContainerScreen<?> screen;
	private final List<Hit> hits = new ArrayList<>();
	private PetMenu menu;
	private Object read;
	private boolean vanilla;

	private PetsView(AbstractContainerScreen<?> screen) {
		this.screen = screen;
	}

	public static void register() {
		MenuRedesigns.register(screen -> LokiClient.CONFIG.menus.pets && PetMenu.is(Menus.title(screen)) ? new PetsView(screen) : null);
	}

	@Override
	public void render(GuiGraphicsExtractor g, int mx, int my) {
		var slots = Menus.slots(screen);
		if (slots != read) {
			read = slots;
			PetMenu next = PetMenu.read(Menus.title(screen), slots);
			if (next != null && (!next.pets().isEmpty() || next.controls().close() != null)) menu = next;
		}
		if (menu == null) return;
		hits.clear();
		Font font = Theme.font();
		int sw = g.guiWidth(), sh = g.guiHeight();
		g.fill(0, 0, sw, sh, 0xB0000000);
		int cols = Math.max(2, Math.min(4, (sw - 40 + GAP) / (CARD_W + GAP))), rows = Math.max(1, (28 + cols - 1) / cols);
		rows = Math.min(rows, Math.max(1, (sh - 110) / (CARD_H + GAP)));
		int gridW = cols * CARD_W + (cols - 1) * GAP, gridH = rows * CARD_H + (rows - 1) * GAP;
		int x0 = (sw - gridW) / 2, y0 = Math.max(40, (sh - gridH - 2 * BUTTON_H - 40) / 2 + 14);
		Theme.panel(g, x0 - 12, y0 - 32, gridW + 24, gridH + 2 * BUTTON_H + 56);
		Component title = Theme.title("§6Pets");
		g.text(font, title, (sw - font.width(title)) / 2, y0 - 24, Theme.WHITE, true);
		String info = "§7Page §e" + menu.page() + "§7/§e" + menu.pages() + (menu.sort() != null ? " §8· §7Sort §e" + menu.sort() : "") + " §8· §7Score §b" + fmt(menu.score());
		Component sub = RawText.fromLegacy(info, '§');
		g.text(font, sub, (sw - font.width(sub)) / 2, y0 - 13, Theme.WHITE, true);

		Pet hovered = null;
		int shown = Math.min(menu.pets().size(), cols * rows);
		for (int i = 0; i < shown; i++) {
			Pet p = menu.pets().get(i);
			int x = x0 + i % cols * (CARD_W + GAP), y = y0 + i / cols * (CARD_H + GAP);
			boolean hover = mx >= x && my >= y && mx < x + CARD_W && my < y + CARD_H;
			Theme.button(g, x, y, CARD_W, CARD_H, hover, p.active());
			g.item(Menus.stack(screen, p.slot()), x + 4, y + 4);
			g.text(font, fit(font, "§" + p.color() + p.name() + (p.skinned() ? " §d✦" : ""), CARD_W - 28), x + 24, y + 4, Theme.WHITE, true);
			String line = "§7Lvl §e" + p.level() + (p.type() != null ? " §8· §7" + p.type() : "") + (p.active() ? " §a●" : "");
			g.text(font, fit(font, line, CARD_W - 28), x + 24, y + 14, Theme.WHITE, true);
			int bx = x + 4, bw = CARD_W - 8, by = y + CARD_H - 8;
			g.fill(bx, by, bx + bw, by + 3, 0xFF1A1410);
			g.fill(bx, by, bx + (int) Math.round(bw * Math.clamp(p.progress(), 0, 1)), by + 3, p.max() ? 0xFFFFC040 : 0xFF55CC55);
			hits.add(new Hit(x, y, CARD_W, CARD_H, p.slot()));
			if (hover) hovered = p;
		}
		if (menu.pets().isEmpty()) {
			Component none = RawText.fromLegacy("§8No pets on this page", '§');
			g.text(font, none, (sw - font.width(none)) / 2, y0 + gridH / 2 - 4, Theme.WHITE, true);
		}

		var c = menu.controls();
		int by = y0 + gridH + 8, bw = 70, gap = 5;
		int bx = (sw - (5 * bw + 4 * gap)) / 2;
		button(g, font, bx, by, bw, "< Page", c.previous(), mx, my);
		button(g, font, bx + (bw + gap), by, bw, "Search", c.search(), mx, my);
		button(g, font, bx + 2 * (bw + gap), by, bw, "Sort", c.sort(), mx, my);
		button(g, font, bx + 3 * (bw + gap), by, bw, "Visibility", c.visibility(), mx, my);
		button(g, font, bx + 4 * (bw + gap), by, bw, "Page >", c.next(), mx, my);
		by += BUTTON_H + 4;
		button(g, font, bx, by, bw, "Exp Sharing", c.expShare(), mx, my);
		button(g, font, bx + (bw + gap), by, bw, "Score", c.rewards(), mx, my);
		button(g, font, bx + 2 * (bw + gap), by, bw, "Pet Slots", c.slots(), mx, my);
		button(g, font, bx + 3 * (bw + gap), by, bw, "Back", c.back(), mx, my);
		button(g, font, bx + 4 * (bw + gap), by, bw, "Close", c.close(), mx, my);

		Component hint = RawText.fromLegacy("§7Click §8summon · §7Shift §8favorite · §7Right §8to item · §7[Tab] §8Hypixel menu", '§');
		g.text(font, hint, (sw - font.width(hint)) / 2, by + BUTTON_H + 8, Theme.WHITE, true);
		if (hovered != null) g.setTooltipForNextFrame(Minecraft.getInstance().font, Menus.stack(screen, hovered.slot()), mx, my);
	}

	private void button(GuiGraphicsExtractor g, Font font, int x, int y, int w, String label, Integer slot, int mx, int my) {
		boolean hover = slot != null && mx >= x && my >= y && mx < x + w && my < y + BUTTON_H;
		Theme.button(g, x, y, w, BUTTON_H, hover, false);
		Component text = fit(font, (slot == null ? "§8" : "§f") + label, w - 6);
		g.text(font, text, x + (w - font.width(text)) / 2, y + 4, Theme.WHITE, true);
		if (slot != null) {
			hits.add(new Hit(x, y, w, BUTTON_H, slot));
			if (hover) g.setTooltipForNextFrame(Minecraft.getInstance().font, Menus.stack(screen, slot), x, y);
		}
	}

	private static String fmt(double v) {
		return v == Math.floor(v) ? String.valueOf((long) v) : String.valueOf(v);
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
			Menus.click(screen, h.slot(), Menus.button(event), event.hasShiftDown() ? ContainerInput.QUICK_MOVE : ContainerInput.PICKUP);
			break;
		}
		return false;
	}

	@Override
	public boolean allowScroll(double amount) {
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
