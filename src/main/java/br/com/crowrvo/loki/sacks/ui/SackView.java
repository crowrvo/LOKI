package br.com.crowrvo.loki.sacks.ui;

import br.com.crowrvo.loki.codex.infra.SkyItems;
import br.com.crowrvo.loki.sacks.domain.Sacks;
import br.com.crowrvo.loki.sacks.infra.SackBook;
import br.com.crowrvo.loki.shared.skyblock.domain.TextSearch;
import br.com.crowrvo.loki.shared.skyblock.infra.Menus;
import br.com.crowrvo.loki.shared.skyblock.ui.MenuRedesigns;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.shared.ui.SearchField;
import br.com.crowrvo.loki.shared.ui.Theme;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class SackView implements MenuRedesigns.View {
	private static final int TILE_W = 136, TILE_H = 32, GAP = 4, HEADER = 34, FOOTER = 24, FILTER_H = 22;
	private static Sacks.Sort sort = Sacks.Sort.AMOUNT;
	private static boolean hideEmpty;
	private static String query = "";

	private final AbstractContainerScreen<?> screen;
	private final List<SackArt.Hit> hits = new ArrayList<>();
	private final SearchField search;
	private Sacks.Sack sack;
	private final Map<Integer, String> ids = new HashMap<>();
	private final Map<Integer, Double> value = new HashMap<>();
	private double worth;
	private long readAt;
	private boolean vanilla;
	private int scroll;

	SackView(AbstractContainerScreen<?> screen) {
		this.screen = screen;
		search = new SearchField(screen, "Search items…", query, s -> {
			query = s;
			scroll = 0;
		});
	}

	@Override
	public boolean active() {
		if (vanilla) return false;
		long now = System.currentTimeMillis();
		if (now - readAt > 250) {
			readAt = now;
			read();
		}
		return sack != null;
	}

	private void read() {
		Sacks.Sack next = Sacks.sack(Menus.title(screen), Menus.slots(screen));
		if (next == null) return;
		sack = next;
		ids.clear();
		value.clear();
		worth = 0;
		for (Sacks.Entry e : next.entries()) {
			String id = SkyItems.idOf(Menus.stack(screen, e.slot()));
			if (id != null) ids.put(e.slot(), id);
			double v = SackArt.unit(id) * e.stored();
			value.put(e.slot(), v);
			worth += v;
		}
	}

	private List<Sacks.Entry> shown() {
		String[] words = TextSearch.words(query);
		return sack.entries().stream().filter(e -> !hideEmpty || !e.empty()).filter(e -> TextSearch.matches(words, e.name()))
				.sorted(sort.order(value)).toList();
	}

	@Override
	public void render(GuiGraphicsExtractor g, int mx, int my) {
		hits.clear();
		Font font = Theme.font();
		int sw = g.guiWidth(), sh = g.guiHeight();
		g.fill(0, 0, sw, sh, 0x90000000);

		List<Sacks.Entry> entries = shown();
		int cols = Math.clamp((sw - 60) / (TILE_W + GAP), 1, 3);
		int gridW = cols * TILE_W + (cols - 1) * GAP;
		int rows = Math.max(1, (entries.size() + cols - 1) / cols), content = rows * (TILE_H + GAP) - GAP;
		int footer = FOOTER + (sack.filter() != null ? FILTER_H : 0);
		int areaH = Math.max(TILE_H, Math.min(content, Math.min(sh * 3 / 5, sh - 70 - HEADER - footer)));
		int pw = Math.max(gridW, 300) + 28, ph = areaH + HEADER + footer + 30;
		int px = (sw - pw) / 2, py = Math.max(20, (sh - ph) / 2), ix = px + 14, iy = py + 18, iw = pw - 28;
		Theme.panel(g, px, py, pw, ph);
		SackArt.title(g, font, sack.title(), px, py, pw);

		header(g, font, ix, iy, iw, mx, my);
		int ax = ix + (iw - gridW) / 2, ay = iy + HEADER;
		int max = Math.max(0, content - areaH);
		scroll = Math.clamp(scroll, 0, max);
		boolean inside = mx >= ax && my >= ay && mx < ax + gridW && my < ay + areaH;
		Sacks.Entry hovered = null;
		g.enableScissor(ax, ay, ax + gridW, ay + areaH);
		for (int i = 0; i < entries.size(); i++) {
			int x = ax + i % cols * (TILE_W + GAP), y = ay + i / cols * (TILE_H + GAP) - scroll;
			if (y + TILE_H < ay || y > ay + areaH) continue;
			Sacks.Entry e = entries.get(i);
			boolean hover = inside && mx >= x && my >= y && mx < x + TILE_W && my < y + TILE_H;
			tile(g, font, e, x, y, hover);
			if (inside) hits.add(new SackArt.Hit(x, Math.max(y, ay), TILE_W, Math.min(y + TILE_H, ay + areaH) - Math.max(y, ay), e.slot(), -1, null));
			if (hover) hovered = e;
		}
		g.disableScissor();
		if (entries.isEmpty()) SackArt.text(g, font, query.isBlank() ? "§7Every item here is empty." : "§7Nothing here matches.", ax + 4, ay + 4);
		SackArt.scrollbar(g, ax + gridW + 3, ay, areaH, scroll, max, content);
		int fy = ay + areaH + 8;
		if (sack.filter() != null) {
			filter(g, font, sack.filter(), ix, fy, iw, mx, my);
			fy += FILTER_H;
		}
		footer(g, font, ix, fy, iw, mx, my);
		SackArt.textRight(g, font, "§8Click: pick up · Right-click: a stack · [Tab] Hypixel menu", sw - 6, sh - 10);
		if (hovered != null) SackArt.tooltip(g, Menus.stack(screen, hovered.slot()), mx, my);
	}

	private void header(GuiGraphicsExtractor g, Font font, int x, int y, int w, int mx, int my) {
		int bx = x + w;
		String empty = hideEmpty ? "Show empty" : "Hide empty";
		int ew = SackArt.width(font, empty);
		bx -= ew;
		SackArt.button(g, font, empty, bx, y, ew, hideEmpty, mx, my);
		hits.add(new SackArt.Hit(bx, y, ew, 16, -1, 0, () -> hideEmpty = !hideEmpty));
		bx -= 6;
		for (int i = Sacks.Sort.values().length - 1; i >= 0; i--) {
			Sacks.Sort s = Sacks.Sort.values()[i];
			String label = switch (s) {
				case AMOUNT -> "Amount";
				case VALUE -> "Value";
				case NAME -> "A-Z";
			};
			int sw = SackArt.width(font, label);
			bx -= sw + 2;
			SackArt.button(g, font, label, bx, y, sw, sort == s, mx, my);
			hits.add(new SackArt.Hit(bx, y, sw, 16, -1, 0, () -> sort = s));
		}
		search.render(g, x, y - 1, Math.max(60, bx - 6 - x));
		String stats = "§e" + SackArt.amount(sack.total()) + " §7items  §a" + sack.filled() + "§8/" + sack.entries().size() + " §7kinds"
				+ (worth > 0 ? "  §6≈" + SackArt.coins(worth) : "");
		SackArt.text(g, font, stats, x + 2, y + 21);
	}

	private void filter(GuiGraphicsExtractor g, Font font, Sacks.Filter f, int x, int y, int w, int mx, int my) {
		String label = "§7Take out:";
		List<Integer> widths = new ArrayList<>();
		int total = SackArt.width(font, label) - 8;
		for (String o : f.options()) {
			int bw = Math.max(44, SackArt.width(font, o));
			widths.add(bw);
			total += bw + 3;
		}
		int bx = x + (w - total) / 2;
		SackArt.text(g, font, label, bx, y + 4);
		bx += SackArt.width(font, label) - 8;
		for (int i = 0; i < f.options().size(); i++) {
			String o = f.options().get(i);
			String text = (o.equals("None") ? "§fAll" : Sacks.tierColor(o) + o);
			int bw = widths.get(i), step = f.step(i);
			SackArt.button(g, font, text, bx, y, bw, i == f.current(), mx, my);
			if (step != 0) hits.add(new SackArt.Hit(bx, y, bw, 16, f.slot(), step > 0 ? 0 : 1, null));
			bx += bw + 3;
		}
	}

	private void tile(GuiGraphicsExtractor g, Font font, Sacks.Entry e, int x, int y, boolean hover) {
		ItemStack stack = Menus.stack(screen, e.slot());
		Theme.inset(g, x, y, TILE_W, TILE_H);
		g.fill(x + 3, y + 3, x + 5, y + TILE_H - 3, SackArt.rarity(e.name()));
		if (hover) {
			int a = Theme.menuMotion() ? (int) (36 + 18 * Math.sin(System.currentTimeMillis() / 180.0)) : 40;
			g.fill(x + 3, y + 3, x + TILE_W - 3, y + TILE_H - 3, a << 24 | 0xFFD24A);
		}
		Theme.slot(g, x + 8, y + 8);
		g.item(stack, x + 8, y + 8);
		int tx = x + 28, tw = TILE_W - 32;
		g.text(font, SackArt.fit(font, RawText.fromLegacy(e.name(), '§'), tw), tx, y + 6, Theme.WHITE, true);
		if (!e.tiers().isEmpty()) {
			SackArt.text(g, font, String.join(" ", SackArt.gemTiers(e.tiers())), tx, y + 17);
		} else {
			String have = (e.empty() ? "§8" : "§e") + SackArt.amount(e.stored()) + (e.capacity() > 0 ? "§8/" + SackArt.amount(e.capacity()) : "");
			SackArt.text(g, font, have, tx, y + 17);
			double v = value.getOrDefault(e.slot(), 0.0);
			if (v > 0) SackArt.textRight(g, font, "§6" + SackArt.coins(v), x + TILE_W - 5, y + 17);
		}
		if (e.capacity() > 0) SackArt.bar(g, tx, y + TILE_H - 5, tw - 2, e.fill());
		if (e.empty()) g.fill(x + 3, y + 3, x + TILE_W - 3, y + TILE_H - 3, 0x70000000);
	}

	private void footer(GuiGraphicsExtractor g, Font font, int x, int y, int w, int mx, int my) {
		Sacks.Nav nav = sack.nav();
		List<Object[]> buttons = new ArrayList<>();
		if (nav.pickupAll() != null) buttons.add(new Object[] {"§aPickup All", nav.pickupAll()});
		if (nav.previous() != null) buttons.add(new Object[] {"< Page", nav.previous()});
		if (nav.next() != null) buttons.add(new Object[] {"Page >", nav.next()});
		if (nav.back() != null) buttons.add(new Object[] {"Back", nav.back()});
		if (nav.close() != null) buttons.add(new Object[] {"Close", nav.close()});
		int total = buttons.stream().mapToInt(b -> Math.max(64, SackArt.width(font, (String) b[0]))).sum() + (buttons.size() - 1) * 4;
		int bx = x + (w - total) / 2;
		for (Object[] b : buttons) {
			int bw = Math.max(64, SackArt.width(font, (String) b[0]));
			SackArt.button(g, font, (String) b[0], bx, y, bw, false, mx, my);
			hits.add(new SackArt.Hit(bx, y, bw, 16, (Integer) b[1], 0, null));
			bx += bw + 4;
		}
	}

	@Override
	public boolean allowClick(MouseButtonEvent event) {
		if (search.click(event.x(), event.y())) return false;
		for (SackArt.Hit h : hits) {
			if (!h.contains(event.x(), event.y())) continue;
			if (h.local() != null) {
				h.local().run();
				scroll = 0;
			} else Menus.click(screen, h.slot(), h.button() >= 0 ? h.button() : Menus.button(event), ContainerInput.PICKUP);
			break;
		}
		return false;
	}

	@Override
	public boolean allowScroll(double amount) {
		scroll -= (int) Math.signum(amount) * 20;
		return false;
	}

	@Override
	public boolean allowKey(KeyEvent event) {
		if (search.key(event)) return false;
		if (event.key() == InputConstants.KEY_TAB) {
			vanilla = !vanilla;
			return false;
		}
		if (event.key() == InputConstants.KEY_F && event.hasControlDown()) {
			search.focus();
			return false;
		}
		return true;
	}

	@Override
	public boolean allowChar(CharacterEvent event) {
		return !search.character(event);
	}

	@Override
	public void close() {
		if (sack == null) return;
		List<SackBook.Item> items = new ArrayList<>();
		for (Sacks.Entry e : sack.entries()) {
			String id = ids.get(e.slot());
			if (id != null) items.add(new SackBook.Item(id, e.stored()));
		}
		SackBook.record(sack.title(), items);
	}
}
