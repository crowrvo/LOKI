package br.com.crowrvo.loki.storage.ui;

import br.com.crowrvo.loki.commands.ui.HypixelCommands;
import br.com.crowrvo.loki.shared.skyblock.domain.MenuSlot;
import br.com.crowrvo.loki.shared.skyblock.domain.TextSearch;
import br.com.crowrvo.loki.shared.skyblock.infra.Menus;
import br.com.crowrvo.loki.shared.skyblock.ui.LiveSlots;
import br.com.crowrvo.loki.shared.skyblock.ui.MenuRedesigns;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.shared.ui.SearchField;
import br.com.crowrvo.loki.shared.ui.Theme;
import br.com.crowrvo.loki.storage.domain.Storage;
import br.com.crowrvo.loki.storage.infra.StorageBook;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

final class StorageView implements MenuRedesigns.View {
	private static final int S = Theme.SLOT, PAD = 5, HEAD = 16, CARD_W = Storage.COLUMNS * S + PAD * 2, GAP = 6, TOP = 32;
	private static final long RESEND_MS = 1500;
	private static String query = "";
	private static int scroll;
	private static String sentKey;
	private static long sentAt;

	private record Hit(int x, int y, int w, int h, Runnable action) {
		boolean contains(double mx, double my) {
			return mx >= x && my >= y && mx < x + w && my < y + h;
		}
	}

	private record Card(StorageBook.Known known, boolean live) {
		int height() {
			return HEAD + known.rows() * S + PAD;
		}
	}

	private final AbstractContainerScreen<?> screen;
	private final Storage.Opened opened;
	private final int size;
	private final LiveSlots live;
	private final SearchField search;
	private final List<Hit> hits = new ArrayList<>();
	private Map<Storage.Page, Storage.Entry> entries = Map.of();
	private Storage.Nav nav = new Storage.Nav(null, null, null);
	private boolean vanilla, placed;

	StorageView(AbstractContainerScreen<?> screen, Storage.Opened opened) {
		this.screen = screen;
		this.opened = opened;
		this.size = (int) screen.getMenu().slots.stream().filter(s -> !(s.container instanceof Inventory)).count();
		live = new LiveSlots(screen);
		search = new SearchField(screen, "Search every page…", query, s -> query = s);
		Menus.onChange(screen, this::read);
	}

	private void read() {
		List<MenuSlot> slots = Menus.slots(screen);
		nav = Storage.nav(slots);
		if (opened == null) {
			List<Storage.Entry> list = Storage.entries(slots);
			Map<Storage.Page, Storage.Entry> byPage = new LinkedHashMap<>();
			Map<Integer, ItemStack> icons = new HashMap<>();
			for (Storage.Entry e : list) {
				byPage.put(e.page(), e);
				icons.put(e.slot(), Menus.stack(screen, e.slot()).copy());
			}
			entries = byPage;
			StorageBook.overview(list, icons);
			return;
		}
		if (slots.isEmpty()) return;
		ItemStack[] content = new ItemStack[size - Storage.FIRST];
		for (int i = 0; i < content.length; i++) content[i] = Menus.stack(screen, Storage.FIRST + i).copy();
		StorageBook.page(opened, content);
	}

	@Override
	public boolean active() {
		return !vanilla;
	}

	private List<Card> cards() {
		List<Card> out = new ArrayList<>();
		boolean liveSeen = false;
		for (StorageBook.Known k : StorageBook.known()) {
			boolean isLive = opened != null && k.page().equals(opened.page());
			liveSeen |= isLive;
			out.add(new Card(isLive ? new StorageBook.Known(k.page(), k.name(), Storage.rows(size), true, true) : k, isLive));
		}
		if (opened != null && !liveSeen) {
			out.add(new Card(new StorageBook.Known(opened.page(), "", Storage.rows(size), true, true), true));
			out.sort((a, b) -> Storage.Page.ORDER.compare(a.known().page(), b.known().page()));
		}
		return out;
	}

	@Override
	public void render(GuiGraphicsExtractor g, int mx, int my) {
		hits.clear();
		live.begin();
		Font font = Theme.font();
		int sw = g.guiWidth(), sh = g.guiHeight();
		Theme.glyph(g, "planks", 0, 0, sw, sh);
		g.fill(0, 0, sw, sh, 0xA0000000);
		String[] words = TextSearch.words(query);

		int invY = sh - LiveSlots.PACK_H - 10, gridTop = TOP, gridBottom = invY - 18;
		int cols = Math.clamp((sw - 24) / (CARD_W + GAP), 1, 4);
		int gridW = cols * CARD_W + (cols - 1) * GAP, gx = (sw - gridW) / 2;

		List<Card> cards = cards();
		int[] heights = cards.stream().mapToInt(Card::height).toArray();
		int[][] at = Storage.masonry(heights, cols, GAP);
		int content = 0;
		for (int i = 0; i < cards.size(); i++) content = Math.max(content, at[i][1] + heights[i]);
		int viewH = gridBottom - gridTop, max = Math.max(0, content - viewH);
		if (!placed) {
			placed = true;
			for (int i = 0; i < cards.size(); i++) {
				if (!cards.get(i).live()) continue;
				int top = at[i][1], bottom = top + heights[i];
				if (top < scroll || bottom > scroll + viewH) scroll = top - 4;
			}
		}
		scroll = Math.clamp(scroll, 0, max);

		ItemStack hovered = ItemStack.EMPTY;
		header(g, font, gx, gridW, mx, my);
		boolean inGrid = my >= gridTop && my < gridBottom;
		g.enableScissor(0, gridTop, sw, gridBottom);
		for (int i = 0; i < cards.size(); i++) {
			Card card = cards.get(i);
			int x = gx + at[i][0] * (CARD_W + GAP), y = gridTop + at[i][1] - scroll, h = heights[i];
			if (y > gridBottom || y + h < gridTop) continue;
			ItemStack over = card(g, font, card, x, y, h, words, mx, my, inGrid, gridTop, gridBottom);
			if (!over.isEmpty()) hovered = over;
		}
		g.disableScissor();
		scrollbar(g, gx + gridW + 4, gridTop, viewH, max, content);
		if (cards.isEmpty()) text(g, font, "§7Open your ender chest and backpacks once and they show up here.", gx, gridTop + 4);

		int ix = (sw - LiveSlots.PACK_W) / 2;
		Theme.inset(g, ix - PAD, invY - 14, LiveSlots.PACK_W + PAD * 2, LiveSlots.PACK_H + 14 + PAD);
		g.text(font, Theme.title("§6Your pack"), ix, invY - 10, Theme.WHITE, true);
		live.pack(g, ix, invY);

		text(g, font, "§8Click a page to open it · Shift-click moves items · [Tab] Hypixel menu", 6, sh - 9);
		live.slots(g);
		if (words.length > 0) live.dim(g, stack -> !matches(words, stack));
		if (!hovered.isEmpty()) g.setTooltipForNextFrame(Minecraft.getInstance().font, hovered, mx, my);
		live.carried(g);
	}

	private void header(GuiGraphicsExtractor g, Font font, int gx, int gridW, int mx, int my) {
		Component title = Theme.title("§6Storage");
		int tw = font.width(title) + 16;
		Theme.nameplate(g, gx, 6, tw, 1f);
		g.text(font, title, gx + 8, 10, Theme.WHITE, true);

		List<Object[]> buttons = new ArrayList<>();
		if (nav.toolkits() != null) buttons.add(new Object[] {"Toolkits", nav.toolkits()});
		if (nav.back() != null) buttons.add(new Object[] {"Back", nav.back()});
		if (nav.close() != null) buttons.add(new Object[] {"Close", nav.close()});
		int bx = gx + gridW;
		for (int i = buttons.size() - 1; i >= 0; i--) {
			String label = (String) buttons.get(i)[0];
			int slot = (Integer) buttons.get(i)[1], bw = font.width(label) + 14;
			bx -= bw;
			boolean hover = mx >= bx && my >= 6 && mx < bx + bw && my < 22;
			Theme.button(g, bx, 6, bw, 16, hover, false);
			g.text(font, label, bx + 7, 10, Theme.WHITE, true);
			hits.add(new Hit(bx, 6, bw, 16, () -> Menus.click(screen, slot, 0, ContainerInput.PICKUP)));
			bx -= 4;
		}
		int fx = gx + tw + 8;
		search.render(g, fx, 5, Math.max(60, Math.min(200, bx - 6 - fx)));
	}

	private ItemStack card(GuiGraphicsExtractor g, Font font, Card card, int x, int y, int h, String[] words, int mx, int my,
			boolean inGrid, int gridTop, int gridBottom) {
		StorageBook.Known k = card.known();
		boolean hover = inGrid && mx >= x && my >= y && mx < x + CARD_W && my < y + h;
		if (card.live()) Theme.frame(g, x - 2, y - 2, CARD_W + 4, h + 4);
		Theme.inset(g, x, y, CARD_W, h);
		if (hover && !card.live() && k.usable()) {
			int a = Theme.menuMotion() ? (int) (30 + 16 * Math.sin(System.currentTimeMillis() / 180.0)) : 34;
			g.fill(x + 3, y + 3, x + CARD_W - 3, y + h - 3, a << 24 | 0xFFD24A);
		}
		ItemStack icon = StorageBook.icon(k.page());
		int tx = x + PAD;
		if (!icon.isEmpty()) {
			g.pose().pushMatrix();
			g.pose().translate(tx, y + 3);
			g.pose().scale(0.625f, 0.625f);
			g.item(icon, 0, 0);
			g.pose().popMatrix();
			tx += 12;
		}
		g.text(font, Theme.title((card.live() ? "§e" : "§6") + k.page().label()), tx, y + 5, Theme.WHITE, true);
		if (!k.name().isEmpty() && k.page().kind() == Storage.Kind.BACKPACK) {
			Component type = fit(font, RawText.fromLegacy(k.name().replace("Backpack", "").trim(), '§'), CARD_W - (tx - x) - 70);
			g.text(font, type, x + CARD_W - PAD - font.width(type), y + 5, Theme.WHITE, true);
		}

		ItemStack hovered = ItemStack.EMPTY;
		int top = y + HEAD;
		ItemStack[] cached = card.live() ? new ItemStack[0] : StorageBook.items(k.page());
		boolean any = false;
		for (int i = 0; i < k.rows() * Storage.COLUMNS; i++) {
			int sx = x + PAD + 1 + i % Storage.COLUMNS * S, sy = top + 1 + i / Storage.COLUMNS * S;
			Theme.slot(g, sx, sy);
			if (card.live()) {
				if (sy - 1 >= gridTop && sy + S - 1 <= gridBottom) live.place(live.container(Storage.FIRST + i), sx, sy);
				continue;
			}
			ItemStack stack = i < cached.length ? cached[i] : ItemStack.EMPTY;
			if (stack.isEmpty()) continue;
			any = true;
			boolean match = matches(words, stack);
			if (words.length > 0 && match) g.fill(sx, sy, sx + 16, sy + 16, 0x80FFD24A);
			g.item(stack, sx, sy);
			g.itemDecorations(Minecraft.getInstance().font, stack, sx, sy);
			if (!match) g.fill(sx, sy, sx + 16, sy + 16, 0xB0000000);
			if (hover && mx >= sx && my >= sy && mx < sx + 16 && my < sy + 16) hovered = stack;
		}
		if (!card.live() && !k.seen()) centered(g, font, k.usable() ? "§7Not seen yet · click to open" : "§8Empty slot", x, top + k.rows() * S / 2 - 4);
		else if (!card.live() && !any) centered(g, font, "§8Empty", x, top + k.rows() * S / 2 - 4);
		if (inGrid && !card.live() && k.usable()) {
			int cy = Math.max(y, gridTop), ch = Math.min(y + h, gridBottom) - cy;
			hits.add(new Hit(x, cy, CARD_W, ch, () -> open(k.page())));
		}
		return hovered;
	}

	private static boolean matches(String[] words, ItemStack stack) {
		if (words.length == 0) return true;
		Searchable s = SEARCHABLE.computeIfAbsent(stack, k -> {
			List<String> lore = new ArrayList<>();
			ItemLore l = k.get(DataComponents.LORE);
			if (l != null) l.lines().forEach(line -> lore.add(RawText.toLegacy(line)));
			return new Searchable(RawText.toLegacy(k.getHoverName()), lore);
		});
		return TextSearch.matches(words, s.name(), s.lore());
	}

	private record Searchable(String name, List<String> lore) {}

	private static final Map<ItemStack, Searchable> SEARCHABLE = new WeakHashMap<>();

	private void open(Storage.Page page) {
		Storage.Entry entry = entries.get(page);
		if (entry != null) {
			if (entry.usable()) Menus.click(screen, entry.slot(), 0, ContainerInput.PICKUP);
			return;
		}
		long now = System.currentTimeMillis();
		if (page.key().equals(sentKey) && now - sentAt < RESEND_MS) return;
		sentKey = page.key();
		sentAt = now;
		HypixelCommands.sendToServer(page.command());
	}

	private static void centered(GuiGraphicsExtractor g, Font font, String legacy, int x, int y) {
		Component c = RawText.fromLegacy(legacy, '§');
		g.text(font, c, x + (CARD_W - font.width(c)) / 2, y, Theme.WHITE, true);
	}

	private static void text(GuiGraphicsExtractor g, Font font, String legacy, int x, int y) {
		g.text(font, RawText.fromLegacy(legacy, '§'), x, y, Theme.WHITE, true);
	}

	private static Component fit(Font font, Component c, int w) {
		if (w <= 0) return Component.empty();
		if (font.width(c) <= w) return c;
		String s = RawText.toLegacy(c);
		while (s.length() > 1 && font.width(RawText.fromLegacy(s + "…", '§')) > w) s = s.substring(0, s.length() - 1);
		return RawText.fromLegacy(s + "…", '§');
	}

	private static void scrollbar(GuiGraphicsExtractor g, int x, int top, int h, int max, int content) {
		if (max <= 0) return;
		int knob = Math.max(12, h * h / content), ky = top + (h - knob) * scroll / max;
		g.fill(x, top, x + 2, top + h, Theme.TRACK);
		g.fill(x, ky, x + 2, ky + knob, Theme.KNOB);
	}

	@Override
	public boolean allowClick(MouseButtonEvent event) {
		double x = event.x(), y = event.y();
		if (search.click(x, y)) return false;
		for (Hit h : hits) {
			if (!h.contains(x, y)) continue;
			h.action().run();
			return false;
		}
		return live.over(x, y);
	}

	@Override
	public boolean allowScroll(double amount) {
		scroll -= (int) Math.signum(amount) * 24;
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
	public void close() {
		read();
	}
}
