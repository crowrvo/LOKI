package br.com.crowrvo.loki.calendar.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.calendar.domain.EventCalendar;
import br.com.crowrvo.loki.calendar.domain.EventCalendar.Event;
import br.com.crowrvo.loki.calendar.domain.EventCalendar.Extra;
import br.com.crowrvo.loki.chronicle.domain.Durations;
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

public final class CalendarView implements MenuRedesigns.View {
	private static final int ROW_H = 22, LIST_W = 250, SIDE_W = 120, BUTTON_H = 20, GAP = 10;

	private record Hit(int x, int y, int w, int h, int slot) {
		boolean contains(double mx, double my) {
			return mx >= x && my >= y && mx < x + w && my < y + h;
		}
	}

	private final AbstractContainerScreen<?> screen;
	private final List<Hit> hits = new ArrayList<>();
	private EventCalendar calendar;
	private Object read;
	private boolean vanilla;

	private CalendarView(AbstractContainerScreen<?> screen) {
		this.screen = screen;
	}

	public static void register() {
		MenuRedesigns.register(screen -> LokiClient.CONFIG.menus.calendar && EventCalendar.is(Menus.title(screen)) ? new CalendarView(screen) : null);
	}

	@Override
	public void render(GuiGraphicsExtractor g, int mx, int my) {
		var slots = Menus.slots(screen);
		if (slots != read) {
			read = slots;
			EventCalendar next = EventCalendar.read(slots, System.currentTimeMillis());
			if (!next.events().isEmpty()) calendar = next;
		}
		if (calendar == null) return;
		hits.clear();
		Font font = Theme.font();
		int sw = g.guiWidth(), sh = g.guiHeight();
		g.fill(0, 0, sw, sh, 0xB0000000);
		int rows = Math.min(calendar.events().size(), Math.max(3, (sh - 90) / ROW_H));
		int listH = rows * ROW_H, sideH = calendar.extras().size() * (BUTTON_H + 4) + 2 * (BUTTON_H + 4);
		int bodyH = Math.max(listH, sideH), total = LIST_W + GAP + SIDE_W;
		int x0 = (sw - total) / 2, y0 = Math.max(36, (sh - bodyH) / 2);
		Theme.panel(g, x0 - 12, y0 - 26, total + 24, bodyH + 40);
		Component title = Theme.title("§6Calendar and Events");
		g.text(font, title, (sw - font.width(title)) / 2, y0 - 17, Theme.WHITE, true);

		long now = System.currentTimeMillis();
		long horizon = calendar.events().stream().mapToLong(Event::endsAt).max().orElse(now + 1) - now;
		Event hovered = null;
		for (int i = 0; i < rows; i++) {
			Event e = calendar.events().get(i);
			int x = x0, y = y0 + i * ROW_H;
			boolean hover = mx >= x && my >= y && mx < x + LIST_W && my < y + ROW_H - 2;
			boolean running = e.running() || now >= e.startsAt() && now < e.endsAt();
			if (hover) g.fill(x, y, x + LIST_W, y + ROW_H - 2, 0x20FFE8A0);
			g.item(Menus.stack(screen, e.slot()), x + 2, y + 2);
			g.text(font, fit(font, "§" + e.color() + e.name(), LIST_W - 100), x + 22, y + 3, Theme.WHITE, true);
			String when = running ? "§aNow §7· ends in §e" + Durations.format(Math.max(0, (e.endsAt() - now) / 1000))
					: "§7in §e" + Durations.format(Math.max(0, (e.startsAt() - now) / 1000));
			Component w = RawText.fromLegacy(when, '§');
			g.text(font, w, x + LIST_W - font.width(w) - 2, y + 3, Theme.WHITE, true);
			int bx = x + 22, bw = LIST_W - 24, by = y + 14;
			g.fill(bx, by, bx + bw, by + 2, 0xFF1A1410);
			int from = (int) (bw * Math.clamp((double) (e.startsAt() - now) / horizon, 0, 1));
			int to = (int) (bw * Math.clamp((double) (e.endsAt() - now) / horizon, 0, 1));
			g.fill(bx + from, by, bx + Math.max(from + 2, to), by + 2, running ? 0xFF55CC55 : 0xFFE0B040);
			hits.add(new Hit(x, y, LIST_W, ROW_H - 2, e.slot()));
			if (hover) hovered = e;
		}

		int sx = x0 + LIST_W + GAP, sy = y0;
		for (Extra extra : calendar.extras()) {
			button(g, font, sx, sy, extra.slot(), "§f" + extra.name(), mx, my);
			sy += BUTTON_H + 4;
		}
		if (calendar.back() != null) {
			button(g, font, sx, sy, calendar.back(), "§fBack", mx, my);
			sy += BUTTON_H + 4;
		}
		if (calendar.close() != null) button(g, font, sx, sy, calendar.close(), "§fClose", mx, my);
		if (hovered != null) g.setTooltipForNextFrame(Minecraft.getInstance().font, Menus.stack(screen, hovered.slot()), mx, my);
	}

	private void button(GuiGraphicsExtractor g, Font font, int x, int y, int slot, String label, int mx, int my) {
		boolean hover = mx >= x && my >= y && mx < x + SIDE_W && my < y + BUTTON_H;
		Theme.button(g, x, y, SIDE_W, BUTTON_H, hover, false);
		g.item(Menus.stack(screen, slot), x + 2, y + 2);
		g.text(font, fit(font, label, SIDE_W - 24), x + 21, y + 6, Theme.WHITE, true);
		hits.add(new Hit(x, y, SIDE_W, BUTTON_H, slot));
		if (hover) g.setTooltipForNextFrame(Minecraft.getInstance().font, Menus.stack(screen, slot), mx, my);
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
