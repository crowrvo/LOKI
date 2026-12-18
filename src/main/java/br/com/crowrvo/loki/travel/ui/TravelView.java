package br.com.crowrvo.loki.travel.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.shared.skyblock.infra.Menus;
import br.com.crowrvo.loki.shared.skyblock.ui.MenuRedesigns;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.shared.ui.Theme;
import br.com.crowrvo.loki.travel.domain.FastTravel;
import br.com.crowrvo.loki.travel.domain.FastTravel.Island;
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

public final class TravelView implements MenuRedesigns.View {
	private static final int CARD_W = 132, CARD_H = 46, GAP = 6, BUTTON_H = 16;

	private record Hit(int x, int y, int w, int h, int slot) {
		boolean contains(double mx, double my) {
			return mx >= x && my >= y && mx < x + w && my < y + h;
		}
	}

	private final AbstractContainerScreen<?> screen;
	private final List<Hit> hits = new ArrayList<>();
	private FastTravel menu;
	private Object read;
	private boolean vanilla;

	private TravelView(AbstractContainerScreen<?> screen) {
		this.screen = screen;
	}

	public static void register() {
		MenuRedesigns.register(screen -> LokiClient.CONFIG.menus.fastTravel && FastTravel.is(Menus.title(screen)) ? new TravelView(screen) : null);
	}

	@Override
	public void render(GuiGraphicsExtractor g, int mx, int my) {
		var slots = Menus.slots(screen);
		if (slots != read) {
			read = slots;
			FastTravel next = FastTravel.read(slots);
			if (!next.islands().isEmpty()) menu = next;
		}
		if (menu == null) return;
		hits.clear();
		Font font = Theme.font();
		int sw = g.guiWidth(), sh = g.guiHeight();
		g.fill(0, 0, sw, sh, 0xB0000000);
		int cols = Math.max(2, Math.min(4, (sw - 40 + GAP) / (CARD_W + GAP)));
		int rows = (menu.islands().size() + cols - 1) / cols;
		int gridW = cols * CARD_W + (cols - 1) * GAP, gridH = rows * CARD_H + (rows - 1) * GAP;
		int x0 = (sw - gridW) / 2, y0 = Math.max(34, (sh - gridH - BUTTON_H - 40) / 2 + 10);
		Theme.panel(g, x0 - 12, y0 - 26, gridW + 24, gridH + BUTTON_H + 50);
		Component title = Theme.title("§6Fast Travel");
		g.text(font, title, (sw - font.width(title)) / 2, y0 - 16, Theme.WHITE, true);

		Island hovered = null;
		for (int i = 0; i < menu.islands().size(); i++) {
			Island is = menu.islands().get(i);
			int x = x0 + i % cols * (CARD_W + GAP), y = y0 + i / cols * (CARD_H + GAP);
			boolean hover = mx >= x && my >= y && mx < x + CARD_W && my < y + CARD_H;
			Theme.button(g, x, y, CARD_W, CARD_H, hover && !is.locked(), is.here());
			if (is.locked()) g.fill(x + 1, y + 1, x + CARD_W - 1, y + CARD_H - 1, 0x80000000);
			g.item(Menus.stack(screen, is.slot()), x + 5, y + 5);
			String color = is.locked() ? "§8" : is.here() ? "§a" : "§6";
			g.text(font, fit(font, color + is.name(), CARD_W - 30), x + 25, y + 5, Theme.WHITE, true);
			String sub = is.here() ? "§aYou are here" : is.limited() ? "§dLimited time" : "§7" + (is.spot().isEmpty() ? "" : is.spot());
			if (is.spots() && !is.locked()) sub += " §8· §espots";
			g.text(font, fit(font, sub, CARD_W - 30), x + 25, y + 15, Theme.WHITE, true);
			String last = is.locked() ? "§c" + (is.requirement() != null ? is.requirement() : "Locked")
					: is.skill() != null ? "§b" + is.skill() + (is.tier() != null ? " §8· §etier " + is.tier() : "") : is.tier() != null ? "§etier " + is.tier() : "";
			g.text(font, fit(font, last, CARD_W - 10), x + 5, y + 31, Theme.WHITE, true);
			hits.add(new Hit(x, y, CARD_W, CARD_H, is.slot()));
			if (hover) hovered = is;
		}

		int by = y0 + gridH + 10, bw = 84, gap = 6;
		int bx = (sw - (4 * bw + 3 * gap)) / 2;
		button(g, font, bx, by, bw, "Island Browser", menu.browser(), mx, my);
		button(g, font, bx + bw + gap, by, bw, "Advanced: " + (menu.advancedOn() ? "§aON" : "§cOFF"), menu.advanced(), mx, my);
		button(g, font, bx + 2 * (bw + gap), by, bw, "Back", menu.back(), mx, my);
		button(g, font, bx + 3 * (bw + gap), by, bw, "Close", menu.close(), mx, my);

		String help = hovered != null && hovered.spots() && !hovered.locked() ? "§7Click §8spots · §7Right-click §8warp" : "§7Click §8to warp · §7[Tab] §8Hypixel menu";
		Component h = RawText.fromLegacy(help, '§');
		g.text(font, h, (sw - font.width(h)) / 2, by + BUTTON_H + 8, Theme.WHITE, true);
		if (hovered != null) g.setTooltipForNextFrame(Minecraft.getInstance().font, Menus.stack(screen, hovered.slot()), mx, my);
	}

	private void button(GuiGraphicsExtractor g, Font font, int x, int y, int w, String label, Integer slot, int mx, int my) {
		boolean hover = slot != null && mx >= x && my >= y && mx < x + w && my < y + BUTTON_H;
		Theme.button(g, x, y, w, BUTTON_H, hover, false);
		Component text = fit(font, (slot == null ? "§8" : "§f") + label, w - 6);
		g.text(font, text, x + (w - font.width(text)) / 2, y + 4, Theme.WHITE, true);
		if (slot != null) hits.add(new Hit(x, y, w, BUTTON_H, slot));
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
