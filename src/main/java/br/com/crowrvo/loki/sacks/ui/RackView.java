package br.com.crowrvo.loki.sacks.ui;

import br.com.crowrvo.loki.shared.ui.Mouse;
import br.com.crowrvo.loki.shared.skyblock.ui.LiveSlots;
import br.com.crowrvo.loki.shared.skyblock.domain.TextSearch;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.sacks.domain.Sacks;
import br.com.crowrvo.loki.shared.skyblock.ui.MenuRedesigns;
import br.com.crowrvo.loki.shared.skyblock.infra.Menus;
import br.com.crowrvo.loki.codex.infra.SkyItems;
import br.com.crowrvo.loki.sacks.infra.SackBook;
import br.com.crowrvo.loki.shared.ui.SearchField;
import br.com.crowrvo.loki.shared.ui.Theme;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class RackView implements MenuRedesigns.View {
	private static final int CARD_W = 140, CARD_H = 38, GAP = 4, GROUP_H = 13, HEADER = 22, FOOTER = 22, TOP_ITEMS = 11, BAG_SLOTS = 45;
	private static String query = "";

	private record Contents(long items, double worth, List<String> top) {}

	private record Click(int x, int y, int w, int h, Runnable left, Runnable shift, Runnable right) {
		boolean contains(double mx, double my) {
			return mx >= x && my >= y && mx < x + w && my < y + h;
		}
	}

	private final AbstractContainerScreen<?> screen;
	private final LiveSlots live;
	private final SearchField search;
	private final List<Click> hits = new ArrayList<>();
	private final Map<String, Contents> contents = new HashMap<>();
	private final Map<String, String> haystack = new HashMap<>();
	private Sacks.Rack rack;
	private long readAt, items;
	private double worth;
	private int opened;
	private boolean vanilla;
	private int scroll;
	private ItemStack hoveredItem;

	RackView(AbstractContainerScreen<?> screen) {
		this.screen = screen;
		live = new LiveSlots(screen);
		search = new SearchField(screen, "Search sacks, skills or items…", query, s -> {
			query = s;
			scroll = 0;
		});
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
		haystack.clear();
		items = 0;
		worth = 0;
		opened = 0;
		for (Sacks.Owned s : next.sacks()) {
			StringBuilder text = new StringBuilder(s.name()).append('\n').append(s.group().label);
			SackBook.Seen seen = SackBook.seen(s.name());
			if (seen == null) {
				haystack.put(s.name(), text.toString());
				continue;
			}
			Map<String, Double> value = new HashMap<>();
			double sum = 0;
			for (SackBook.Item i : seen.items()) {
				double v = SackArt.unit(i.id()) * i.stored();
				value.put(i.id(), v);
				sum += v;
				if (i.stored() > 0) text.append('\n').append(RawText.toLegacy(SkyItems.stack(i.id()).getHoverName()));
			}
			haystack.put(s.name(), text.toString());
			List<String> top = seen.items().stream().filter(i -> i.stored() > 0)
					.sorted(Comparator.comparingDouble((SackBook.Item i) -> value.get(i.id())).reversed().thenComparing(Comparator.comparingLong(SackBook.Item::stored).reversed()))
					.limit(TOP_ITEMS).map(SackBook.Item::id).toList();
			contents.put(s.name(), new Contents(seen.total(), sum, top));
			items += seen.total();
			worth += sum;
			opened++;
		}
	}

	private Map<Sacks.Group, List<Sacks.Owned>> shown() {
		String[] words = TextSearch.words(query);
		Map<Sacks.Group, List<Sacks.Owned>> out = new LinkedHashMap<>();
		rack.groups().forEach((group, list) -> {
			List<Sacks.Owned> match = list.stream().filter(s -> TextSearch.matches(words, haystack.getOrDefault(s.name(), s.name()))).toList();
			if (!match.isEmpty()) out.put(group, match);
		});
		return out;
	}

	private int emptySlot() {
		for (Slot s : screen.getMenu().slots)
			if (!(s.container instanceof Inventory) && s.index < BAG_SLOTS && s.getItem().isEmpty()) return s.index;
		return -1;
	}

	@Override
	public void render(GuiGraphicsExtractor g, int mx, int my) {
		hits.clear();
		live.begin();
		Font font = Theme.font();
		int sw = g.guiWidth(), sh = g.guiHeight();
		g.fill(0, 0, sw, sh, 0x90000000);

		Map<Sacks.Group, List<Sacks.Owned>> groups = shown();
		int cols = Math.clamp((sw - 60) / (CARD_W + GAP), 1, 4);
		int gridW = cols * CARD_W + (cols - 1) * GAP, content = 0;
		for (List<Sacks.Owned> list : groups.values()) content += GROUP_H + (list.size() + cols - 1) / cols * (CARD_H + GAP) + 2;
		int empty = emptySlot();
		if (empty >= 0) content += CARD_H / 2 + GAP;
		int packH = LiveSlots.PACK_H + 14;
		int areaH = Math.max(CARD_H, Math.min(content, Math.min(sh / 2, sh - 70 - HEADER - FOOTER - packH)));
		int pw = Math.max(gridW, 300) + 28, ph = HEADER + areaH + FOOTER + packH + 30;
		int px = (sw - pw) / 2, py = Math.max(16, (sh - ph) / 2), ix = px + 14, iy = py + 18, iw = pw - 28;
		Theme.panel(g, px, py, pw, ph);
		SackArt.title(g, font, "Sack of Sacks", px, py, pw);

		String stats = "§e" + rack.sacks().stream().mapToInt(Sacks.Owned::count).sum() + " §7sacks";
		if (opened > 0) stats += "  §e" + SackArt.amount(items) + " §7items" + (worth > 0 ? "  §6≈" + SackArt.coins(worth) : "");
		int statsW = font.width(RawText.fromLegacy(stats, '§'));
		search.render(g, ix, iy - 1, Math.max(80, iw - statsW - 10));
		SackArt.textRight(g, font, stats, ix + iw - 2, iy + 4);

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
				g.text(font, label, ax + 2, y + 2, Theme.WHITE, true);
				g.fill(ax + font.width(label) + 8, y + 6, ax + gridW - 2, y + 7, 0x80C99A2E);
			}
			y += GROUP_H;
			List<Sacks.Owned> list = group.getValue();
			for (int i = 0; i < list.size(); i++) {
				int x = ax + i % cols * (CARD_W + GAP), cy = y + i / cols * (CARD_H + GAP);
				if (cy + CARD_H < ay || cy > ay + areaH) continue;
				Sacks.Owned s = list.get(i);
				boolean hover = inside && mx >= x && my >= cy && mx < x + CARD_W && my < cy + CARD_H;
				card(g, font, s, x, cy, hover, mx, my);
				int slot = s.slots().getFirst();
				if (inside) hits.add(new Click(x, Math.max(cy, ay), CARD_W, Math.min(cy + CARD_H, ay + areaH) - Math.max(cy, ay),
						() -> click(slot, carrying() ? 0 : 1, ContainerInput.PICKUP), () -> click(slot, 0, ContainerInput.QUICK_MOVE), () -> click(slot, 1, ContainerInput.PICKUP)));
				if (hover) hovered = s;
			}
			y += (list.size() + cols - 1) / cols * (CARD_H + GAP) + 2;
		}
		if (empty >= 0) addTile(g, font, ax, y, gridW, CARD_H / 2, inside, mx, my, ay, areaH, empty);
		g.disableScissor();
		if (groups.isEmpty()) SackArt.text(g, font, "§7No sack matches.", ax + 4, ay + 4);
		SackArt.scrollbar(g, ax + gridW + 3, ay, areaH, scroll, max, content);

		int fy = ay + areaH + 6;
		footer(g, font, ix, fy, iw, mx, my);
		int packX = px + (pw - LiveSlots.PACK_W) / 2, packY = fy + FOOTER + 12;
		g.text(font, Theme.title("§6Your pack"), packX, packY - 11, Theme.WHITE, true);
		live.pack(g, packX, packY);
		SackArt.textRight(g, font, "§8Click: open · Shift-click: take out · Shift-click a sack in your pack to add it · [Tab] Hypixel menu", sw - 6, sh - 10);
		live.slots(g);
		if (hovered != null && hoveredItem == null) SackArt.tooltip(g, Menus.stack(screen, hovered.slots().getFirst()), mx, my);
		else if (hoveredItem != null) SackArt.tooltip(g, hoveredItem, mx, my);
		hoveredItem = null;
		live.carried(g);
	}

	private boolean carrying() {
		return !screen.getMenu().getCarried().isEmpty();
	}

	private void click(int slot, int button, ContainerInput input) {
		Menus.click(screen, slot, button, input);
	}

	private void addTile(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, boolean inside, int mx, int my, int ay, int areaH, int slot) {
		if (y + h < ay || y > ay + areaH) return;
		boolean hover = inside && mx >= x && my >= y && mx < x + w && my < y + h;
		Theme.inset(g, x, y, w, h);
		if (hover && carrying()) g.fill(x + 3, y + 3, x + w - 3, y + h - 3, 0x40FFD24A);
		String text = carrying() ? "§e+ Click to put the held sack in" : "§8+ Shift-click a sack in your pack to add it";
		var c = RawText.fromLegacy(text, '§');
		g.text(font, c, x + (w - font.width(c)) / 2, y + (h - 8) / 2, Theme.WHITE, true);
		if (inside && carrying()) {
			Runnable put = () -> click(slot, 0, ContainerInput.PICKUP);
			hits.add(new Click(x, Math.max(y, ay), w, Math.min(y + h, ay + areaH) - Math.max(y, ay), put, put, put));
		}
	}

	private void card(GuiGraphicsExtractor g, Font font, Sacks.Owned s, int x, int y, boolean hover, int mx, int my) {
		Theme.inset(g, x, y, CARD_W, CARD_H);
		g.fill(x + 3, y + 3, x + 5, y + CARD_H - 3, SackArt.rarity(s.name()));
		if (hover) {
			int a = Theme.menuMotion() ? (int) (36 + 18 * Math.sin(System.currentTimeMillis() / 180.0)) : 40;
			g.fill(x + 3, y + 3, x + CARD_W - 3, y + CARD_H - 3, a << 24 | 0xFFD24A);
		}
		ItemStack icon = Menus.stack(screen, s.slots().getFirst());
		Theme.slot(g, x + 8, y + 5);
		g.item(icon, x + 8, y + 5);
		int tx = x + 28, tw = CARD_W - 32;
		String name = s.name().replaceFirst("(§.)*(Small|Medium|Large) ", "$1");
		String count = s.count() > 1 ? " §7×" + s.count() : "";
		g.text(font, SackArt.fit(font, RawText.fromLegacy(name + count, '§'), tw), tx, y + 5, Theme.WHITE, true);
		Contents c = contents.get(s.name());
		if (c == null) {
			SackArt.text(g, font, "§8cap §7" + SackArt.amount(s.capacity()) + " §8each", tx, y + 15);
			return;
		}
		SackArt.text(g, font, "§e" + SackArt.amount(c.items()) + " §7items", tx, y + 15);
		if (c.worth() > 0) SackArt.textRight(g, font, "§6" + SackArt.coins(c.worth()), x + CARD_W - 5, y + 15);
		int ix = x + 7;
		for (String id : c.top()) {
			ItemStack stack = SkyItems.stack(id);
			g.pose().pushMatrix();
			g.pose().translate(ix, y + 26);
			g.pose().scale(0.625f, 0.625f);
			g.item(stack, 0, 0);
			g.pose().popMatrix();
			if (mx >= ix && my >= y + 26 && mx < ix + 10 && my < y + 36) hoveredItem = stack;
			ix += 12;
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
			int slot = (Integer) b[1];
			Runnable press = () -> click(slot, 0, ContainerInput.PICKUP);
			hits.add(new Click(bx, y, bw, 16, press, press, press));
			bx += bw + 4;
		}
	}

	@Override
	public boolean allowClick(MouseButtonEvent event) {
		double x = event.x(), y = event.y();
		if (search.click(x, y)) return false;
		for (Click h : hits) {
			if (!h.contains(x, y)) continue;
			if (Mouse.right(event)) h.right().run();
			else if (event.hasShiftDown()) h.shift().run();
			else h.left().run();
			return false;
		}
		return live.over(x, y);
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
			if (vanilla) live.restore();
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
	public void close() {}
}
