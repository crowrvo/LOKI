package br.com.crowrvo.loki.sacks.ui;

import br.com.crowrvo.loki.codex.infra.SkyItems;
import br.com.crowrvo.loki.sacks.domain.Sacks;
import br.com.crowrvo.loki.sacks.infra.SackBook;
import br.com.crowrvo.loki.shared.skyblock.infra.Menus;
import br.com.crowrvo.loki.shared.skyblock.ui.MenuRedesigns;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.shared.ui.Theme;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class RackView implements MenuRedesigns.View {
	private static final int CARD_W = 150, CARD_H = 46, GAP = 4, GROUP_H = 14, HEADER = 18, FOOTER = 24, TOP_ITEMS = 6;

	private record Contents(long items, double worth, List<String> top) {}

	private final AbstractContainerScreen<?> screen;
	private final List<SackArt.Hit> hits = new ArrayList<>();
	private final Map<String, Contents> contents = new HashMap<>();
	private Sacks.Rack rack;
	private long readAt, items;
	private double worth;
	private int opened;
	private boolean vanilla;
	private int scroll;
	private ItemStack hoveredItem;

	RackView(AbstractContainerScreen<?> screen) {
		this.screen = screen;
	}

	@Override
	public boolean active() {
		if (vanilla) return false;
		long now = System.currentTimeMillis();
		if (now - readAt > 500) {
			readAt = now;
			read();
		}
		return rack != null;
	}

	private void read() {
		Sacks.Rack next = Sacks.rack(Menus.title(screen), Menus.slots(screen));
		if (next == null) return;
		rack = next;
		contents.clear();
		items = 0;
		worth = 0;
		opened = 0;
		for (Sacks.Owned s : next.sacks()) {
			SackBook.Seen seen = SackBook.seen(s.name());
			if (seen == null) continue;
			Map<String, Double> value = new HashMap<>();
			double sum = 0;
			for (SackBook.Item i : seen.items()) {
				double v = SackArt.unit(i.id()) * i.stored();
				value.put(i.id(), v);
				sum += v;
			}
			List<String> top = seen.items().stream().filter(i -> i.stored() > 0)
					.sorted(Comparator.comparingDouble((SackBook.Item i) -> value.get(i.id())).reversed().thenComparing(Comparator.comparingLong(SackBook.Item::stored).reversed()))
					.limit(TOP_ITEMS).map(SackBook.Item::id).toList();
			contents.put(s.name(), new Contents(seen.total(), sum, top));
			items += seen.total();
			worth += sum;
			opened++;
		}
	}

	@Override
	public void render(GuiGraphicsExtractor g, int mx, int my) {
		hits.clear();
		Font font = Theme.font();
		int sw = g.guiWidth(), sh = g.guiHeight();
		Theme.glyph(g, "planks", 0, 0, sw, sh);
		g.fill(0, 0, sw, sh, 0xA0000000);

		Map<Sacks.Group, List<Sacks.Owned>> groups = rack.groups();
		int cols = Math.clamp((sw - 60) / (CARD_W + GAP), 1, 4);
		int gridW = cols * CARD_W + (cols - 1) * GAP, content = 0;
		for (List<Sacks.Owned> list : groups.values()) content += GROUP_H + (list.size() + cols - 1) / cols * (CARD_H + GAP) + 4;
		int areaH = Math.max(CARD_H, Math.min(content, sh - 70 - HEADER - FOOTER));
		int pw = Math.max(gridW, 320) + 28, ph = areaH + HEADER + FOOTER + 30;
		int px = (sw - pw) / 2, py = Math.max(20, (sh - ph) / 2), ix = px + 14, iy = py + 18, iw = pw - 28;
		Theme.panel(g, px, py, pw, ph);
		SackArt.title(g, font, "Sack of Sacks", px, py, pw);

		String stats = "§e" + rack.sacks().stream().mapToInt(Sacks.Owned::count).sum() + " §7sacks";
		if (opened > 0) stats += "  §e" + SackArt.amount(items) + " §7items" + (worth > 0 ? "  §6≈" + SackArt.coins(worth) : "");
		SackArt.text(g, font, stats, ix + 2, iy + 2);
		if (opened < rack.sacks().size()) SackArt.textRight(g, font, "§8open a sack once to see inside", ix + iw - 2, iy + 2);

		int ax = ix + (iw - gridW) / 2, ay = iy + HEADER;
		int max = Math.max(0, content - areaH);
		scroll = Math.clamp(scroll, 0, max);
		boolean inside = mx >= ax && my >= ay && mx < ax + gridW && my < ay + areaH;
		Sacks.Owned hovered = null;
		g.enableScissor(ax, ay, ax + gridW, ay + areaH);
		int y = ay - scroll;
		for (var group : groups.entrySet()) {
			if (y + GROUP_H > ay && y < ay + areaH) {
				var label = Theme.title("§6" + group.getKey().label);
				g.text(font, label, ax + 2, y + 3, Theme.WHITE, true);
				g.fill(ax + font.width(label) + 8, y + 7, ax + gridW - 2, y + 8, 0x80C99A2E);
			}
			y += GROUP_H;
			List<Sacks.Owned> list = group.getValue();
			for (int i = 0; i < list.size(); i++) {
				int x = ax + i % cols * (CARD_W + GAP), cy = y + i / cols * (CARD_H + GAP);
				if (cy + CARD_H < ay || cy > ay + areaH) continue;
				Sacks.Owned s = list.get(i);
				boolean hover = inside && mx >= x && my >= cy && mx < x + CARD_W && my < cy + CARD_H;
				card(g, font, s, x, cy, hover, mx, my);
				if (inside) hits.add(new SackArt.Hit(x, Math.max(cy, ay), CARD_W, Math.min(cy + CARD_H, ay + areaH) - Math.max(cy, ay), s.slots().getFirst(), 1, null));
				if (hover) hovered = s;
			}
			y += (list.size() + cols - 1) / cols * (CARD_H + GAP) + 4;
		}
		g.disableScissor();
		SackArt.scrollbar(g, ax + gridW + 3, ay, areaH, scroll, max, content);
		footer(g, font, ix, ay + areaH + 8, iw, mx, my);
		SackArt.textRight(g, font, "§8Click: open · [Tab] Hypixel menu", sw - 6, sh - 10);
		if (hovered != null && hoveredItem == null) SackArt.tooltip(g, Menus.stack(screen, hovered.slots().getFirst()), mx, my);
		else if (hoveredItem != null) SackArt.tooltip(g, hoveredItem, mx, my);
		hoveredItem = null;
	}

	private void card(GuiGraphicsExtractor g, Font font, Sacks.Owned s, int x, int y, boolean hover, int mx, int my) {
		Theme.inset(g, x, y, CARD_W, CARD_H);
		g.fill(x + 3, y + 3, x + 5, y + CARD_H - 3, SackArt.rarity(s.name()));
		if (hover) {
			int a = Theme.menuMotion() ? (int) (36 + 18 * Math.sin(System.currentTimeMillis() / 180.0)) : 40;
			g.fill(x + 3, y + 3, x + CARD_W - 3, y + CARD_H - 3, a << 24 | 0xFFD24A);
		}
		ItemStack icon = Menus.stack(screen, s.slots().getFirst());
		Theme.slot(g, x + 8, y + 6);
		g.item(icon, x + 8, y + 6);
		int tx = x + 28, tw = CARD_W - 32;
		String name = s.name().replaceFirst("(§.)*(Small|Medium|Large) ", "$1");
		String count = s.count() > 1 ? " §7×" + s.count() : "";
		g.text(font, SackArt.fit(font, RawText.fromLegacy(name + count, '§'), tw), tx, y + 6, Theme.WHITE, true);
		Contents c = contents.get(s.name());
		if (c == null) SackArt.text(g, font, "§8cap §7" + SackArt.amount(s.capacity()) + " §8each", tx, y + 16);
		else {
			SackArt.text(g, font, "§e" + SackArt.amount(c.items()) + " §7items", tx, y + 16);
			if (c.worth() > 0) SackArt.textRight(g, font, "§6" + SackArt.coins(c.worth()), x + CARD_W - 5, y + 16);
			int ix = x + 8;
			for (String id : c.top()) {
				ItemStack stack = SkyItems.stack(id);
				g.item(stack, ix, y + 27);
				if (mx >= ix && my >= y + 27 && mx < ix + 16 && my < y + 43) hoveredItem = stack;
				ix += 18;
			}
		}
	}

	private void footer(GuiGraphicsExtractor g, Font font, int x, int y, int w, int mx, int my) {
		Sacks.Nav nav = rack.nav();
		List<Object[]> buttons = new ArrayList<>();
		if (nav.insert() != null) buttons.add(new Object[] {"§aInsert inventory", nav.insert()});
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
		for (SackArt.Hit h : hits)
			if (h.contains(event.x(), event.y())) {
				Menus.click(screen, h.slot(), h.button(), ContainerInput.PICKUP);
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
		if (event.key() == InputConstants.KEY_TAB) {
			vanilla = !vanilla;
			return false;
		}
		return true;
	}

	@Override
	public void close() {}
}
