package br.com.crowrvo.loki.shop.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.codex.domain.NeuData;
import br.com.crowrvo.loki.codex.infra.LearnedRecipes;
import br.com.crowrvo.loki.codex.infra.NeuRepo;
import br.com.crowrvo.loki.lock.infra.LockGuard;
import br.com.crowrvo.loki.prices.domain.Prices;
import br.com.crowrvo.loki.shared.skyblock.MenusConfig;
import br.com.crowrvo.loki.shared.skyblock.domain.Islands;
import br.com.crowrvo.loki.shared.skyblock.domain.Rarity;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;
import br.com.crowrvo.loki.shared.skyblock.infra.Menus;
import br.com.crowrvo.loki.shared.skyblock.infra.WorldInfo;
import br.com.crowrvo.loki.shared.skyblock.ui.MenuRedesigns;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.shared.ui.Theme;
import br.com.crowrvo.loki.shop.domain.Shop;
import br.com.crowrvo.loki.stash.infra.StashTracker;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

final class ShopScreen implements MenuRedesigns.View {
	private static final int LEFT_W = 96, PORTRAIT_W = 84, PORTRAIT_H = 126, CARD_W = 150, GAP = 4, NAV_W = 70, KEEPER_H = 232, PACK_W = 9 * 18, PACK_H = 4 * 18 + 16;

	private record Hit(int x, int y, int w, int h, Slot slot) {
		boolean contains(double mx, double my) {
			return mx >= x && my >= y && mx < x + w && my < y + h;
		}
	}

	private final AbstractContainerScreen<?> screen;
	private final List<Hit> hits = new ArrayList<>();
	private Shop shop;
	private String npc;
	private long readAt;
	private boolean vanilla;
	private int scroll, scrollMax;
	private int areaX, areaY, areaW, areaH, areaCols = 1;

	ShopScreen(AbstractContainerScreen<?> screen) {
		this.screen = screen;
	}

	@Override
	public boolean active() {
		if (vanilla) return false;
		long now = System.currentTimeMillis();
		if (now - readAt > 250) {
			readAt = now;
			read();
		}
		var mode = LokiClient.CONFIG.menus.shops;
		return shop != null && (mode == MenusConfig.Shops.ALL || mode == MenusConfig.Shops.GOLEMFORGE && Islands.GOLEMFORGE.contains(WorldInfo.area()));
	}

	private void read() {
		Shop next = Shop.read(Menus.title(screen), Menus.slots(screen));
		if (next == null) return;
		shop = next;
		if (npc == null) npc = NeuRepo.CODEX.shopkeeper(next.offers().stream().map(o -> LearnedRecipes.itemId(Menus.stack(screen, o.slot()))).filter(Objects::nonNull).toList());
	}

	@Override
	public void render(GuiGraphicsExtractor g, int mx, int my) {
		hits.clear();
		Font font = Theme.font();
		int sw = g.guiWidth(), sh = g.guiHeight();
		Theme.glyph(g, "planks", 0, 0, sw, sh);
		g.fill(0, 0, sw, sh, 0xA0000000);
		int n = shop.offers().size(), ch = cardHeight();
		int maxCols = Math.max(1, (sw - 54 - LEFT_W) / (CARD_W + GAP)), cols = Math.clamp(Math.min(3, n), 1, maxCols);
		int gridW = cols * CARD_W + (cols - 1) * GAP, rows = (n + cols - 1) / cols, gridH = rows * (ch + GAP) - GAP;
		int rw = Math.max(gridW, PACK_W + 10 + NAV_W), maxH = sh - 60;
		int gh = Math.max(ch, Math.min(gridH, maxH - PACK_H - 8));
		int ih = Math.max(Math.min(KEEPER_H, maxH), gh + 8 + PACK_H), iw = LEFT_W + 10 + rw;
		int pw = iw + 28, ph = ih + 30, px = (sw - pw) / 2, py = Math.max(20, (sh - ph) / 2);
		Theme.panel(g, px, py, pw, ph);
		title(g, font, shop.title(), px, py, pw);
		int ix = px + 14, iy = py + 18;
		keeper(g, font, ix, iy, ih, mx, my);
		int rx = ix + LEFT_W + 10;
		int bottom = iy + gh + 8;
		areaX = rx;
		areaY = iy;
		areaW = gridW;
		areaH = gh;
		areaCols = cols;
		offers(g, font, mx, my);
		pack(g, font, rx, bottom, mx, my);
		nav(g, font, rx + PACK_W + 10, bottom + 16, rx + rw, mx, my);
		Component hint = RawText.fromLegacy("§8Click: buy · Right-click: more options · [Tab] Hypixel menu", '§');
		g.text(font, hint, sw - font.width(hint) - 6, sh - 10, Theme.WHITE, true);
	}

	private void keeper(GuiGraphicsExtractor g, Font font, int x, int y, int h, int mx, int my) {
		Theme.inset(g, x, y, LEFT_W, PORTRAIT_H + 12);
		String portrait = npc == null ? null : "shop/npc_" + npc.toLowerCase(Locale.ROOT).replaceAll("_npc$", "");
		int bob = Theme.menuMotion() ? (int) Math.round(Math.sin(System.currentTimeMillis() / 700.0)) : 0;
		if (portrait != null && Theme.hasSprite(portrait)) Theme.glyph(g, portrait, x + (LEFT_W - PORTRAIT_W) / 2, y + 6 + bob, PORTRAIT_W, PORTRAIT_H);
		else if (Theme.hasSprite("shop/npc_merchant")) Theme.glyph(g, "shop/npc_merchant", x + (LEFT_W - PORTRAIT_W) / 2, y + 6 + bob, PORTRAIT_W, PORTRAIT_H);
		else Theme.glyph(g, "codex_npc", x + (LEFT_W - 48) / 2, y + (PORTRAIT_H + 12 - 48) / 2 + bob, 48);

		String name = npc != null ? NeuRepo.CODEX.name(npc).replace(" (NPC)", "") : shop.title();
		int ny = y + PORTRAIT_H + 16;
		Theme.nameplate(g, x, ny, LEFT_W, 1f);
		Component label = fit(font, Theme.title("§6" + name), LEFT_W - 8);
		g.text(font, label, x + (LEFT_W - font.width(label)) / 2, ny + 4, Theme.WHITE, true);

		int ly = ny + Theme.NAMEPLATE_H + 6;
		g.text(font, RawText.fromLegacy("§7Purse", '§'), x + 4, ly, Theme.WHITE, true);
		Component purse = RawText.fromLegacy("§6" + coins(StashTracker.owned(NeuData.COINS)), '§');
		g.text(font, purse, x + LEFT_W - 4 - font.width(purse), ly, Theme.WHITE, true);

		Integer sell = shop.sell();
		int sy = ly + 16;
		if (sell == null || sy + 40 > y + h) return;
		ItemStack stack = Menus.stack(screen, sell);
		boolean buyback = !TabWidgets.strip(RawText.toLegacy(stack.getHoverName())).equals("Sell Item");
		Component what = Theme.title(buyback ? "§eBuyback" : "§7Sell");
		g.text(font, what, x + (LEFT_W - font.width(what)) / 2, sy, Theme.WHITE, true);
		int bx = x + (LEFT_W - 16) / 2, by = sy + 16;
		Theme.resultSlot(g, bx, by);
		g.item(stack, bx, by);
		if (buyback) g.itemDecorations(Minecraft.getInstance().font, stack, bx, by);
		Slot slot = slot(sell);
		if (slot != null) hits.add(new Hit(bx - 4, by - 4, 24, 24, slot));
		if (mx >= bx - 4 && my >= by - 4 && mx < bx + 20 && my < by + 20) tooltip(g, stack, mx, my);
		if (!buyback && by + 30 < y + h) {
			Component tip = RawText.fromLegacy("§8click your items", '§');
			g.text(font, tip, x + (LEFT_W - font.width(tip)) / 2, by + 22, Theme.WHITE, true);
		}
	}

	private void offers(GuiGraphicsExtractor g, Font font, int mx, int my) {
		List<Shop.Offer> offers = shop.offers();
		int cols = areaCols, cw = CARD_W, ch = cardHeight();
		int rows = (offers.size() + cols - 1) / cols, content = rows * (ch + GAP) - GAP;
		scrollMax = Math.max(0, content - areaH);
		scroll = Math.clamp(scroll, 0, scrollMax);
		boolean inside = mx >= areaX && my >= areaY && mx < areaX + areaW && my < areaY + areaH;
		g.enableScissor(areaX, areaY, areaX + areaW, areaY + areaH);
		Shop.Offer hovered = null;
		for (int i = 0; i < offers.size(); i++) {
			int x = areaX + i % cols * (cw + GAP), y = areaY + i / cols * (ch + GAP) - scroll;
			if (y + ch < areaY || y > areaY + areaH) continue;
			Shop.Offer o = offers.get(i);
			boolean hover = inside && mx >= x && my >= y && mx < x + cw && my < y + ch;
			card(g, font, o, x, y, cw, ch, hover);
			Slot slot = slot(o.slot());
			if (slot != null && inside) hits.add(new Hit(x, Math.max(y, areaY), cw, Math.min(y + ch, areaY + areaH) - Math.max(y, areaY), slot));
			if (hover) hovered = o;
		}
		g.disableScissor();
		if (scrollMax > 0) {
			int track = areaH, knob = Math.max(12, track * areaH / content), ky = areaY + (track - knob) * scroll / scrollMax;
			g.fill(areaX + areaW + 2, areaY, areaX + areaW + 4, areaY + track, Theme.TRACK);
			g.fill(areaX + areaW + 2, ky, areaX + areaW + 4, ky + knob, Theme.KNOB);
		}
		if (hovered != null) tooltip(g, Menus.stack(screen, hovered.slot()), mx, my);
	}

	private int cardHeight() {
		return 20 + Math.clamp(shop.offers().stream().mapToInt(o -> o.cost().size()).max().orElse(1), 1, 4) * 10;
	}

	private static String coins(long n) {
		return n < 100_000 ? String.format(Locale.ROOT, "%,d", n) : Prices.coins(n);
	}

	private void card(GuiGraphicsExtractor g, Font font, Shop.Offer o, int x, int y, int w, int h, boolean hover) {
		ItemStack stack = Menus.stack(screen, o.slot());
		boolean afford = o.cost().stream().allMatch(p -> have(p) >= p.amount());
		Theme.inset(g, x, y, w, h);
		Rarity rarity = Rarity.of(o.about());
		if (rarity != null) g.fill(x + 3, y + 3, x + 5, y + h - 3, 0xFF000000 | rarity.rgb);
		if (hover) {
			int a = Theme.menuMotion() ? (int) (36 + 18 * Math.sin(System.currentTimeMillis() / 180.0)) : 40;
			g.fill(x + 3, y + 3, x + w - 3, y + h - 3, a << 24 | 0xFFD24A);
		}
		Theme.slot(g, x + 8, y + 5);
		g.item(stack, x + 8, y + 5);
		g.itemDecorations(Minecraft.getInstance().font, stack, x + 8, y + 5);
		int tx = x + 28, tw = w - 32;
		String stock = o.stock() != null ? "§8" + coins(o.stock()) + " left" : "";
		int sw = stock.isEmpty() ? 0 : font.width(RawText.fromLegacy(stock, '§')) + 4;
		g.text(font, fit(font, RawText.fromLegacy(o.name().replaceAll("(§r)?(§.)* ?x\\d[\\d,]*$", ""), '§'), tw - sw), tx, y + 6, Theme.WHITE, true);
		if (sw > 0) g.text(font, RawText.fromLegacy(stock, '§'), x + w - 4 - sw + 4, y + 6, Theme.WHITE, true);
		int ly = y + 17;
		for (Shop.Price p : o.cost().subList(0, Math.min(4, o.cost().size()))) {
			boolean ok = !StashTracker.enabled() && !p.coins() || have(p) >= p.amount();
			String text = p.coins()
					? (ok ? "§6" : "§c") + (p.amount() == 0 ? "Free" : coins(p.amount()) + " coins")
					: (ok ? "§a" : "§c") + coins(p.amount()) + "§8× §r" + p.label();
			g.text(font, fit(font, RawText.fromLegacy(text, '§'), tw), tx, ly, Theme.WHITE, true);
			ly += 10;
		}
		if (afford && StashTracker.enabled()) g.text(font, "✔", x + w - 11, y + h - 12, Theme.GREEN, true);
	}

	private long have(Shop.Price p) {
		if (p.coins()) return StashTracker.owned(NeuData.COINS);
		String id = NeuRepo.CODEX.idByName(p.name());
		return id == null ? 0 : StashTracker.owned(id);
	}

	private void pack(GuiGraphicsExtractor g, Font font, int x, int y, int mx, int my) {
		g.text(font, Theme.title("§6Your pack"), x, y + 2, Theme.WHITE, true);
		int top = y + 14;
		ItemStack hovered = ItemStack.EMPTY;
		for (Slot s : screen.getMenu().slots) {
			if (!(s.container instanceof Inventory) || s.getContainerSlot() >= Inventory.INVENTORY_SIZE) continue;
			int i = s.getContainerSlot(), row = i < 9 ? 3 : i / 9 - 1, col = i % 9;
			int sx = x + col * 18 + 1, sy = top + row * 18 + (row == 3 ? 2 : 0);
			Theme.slot(g, sx, sy);
			ItemStack stack = s.getItem();
			if (stack.isEmpty()) continue;
			g.item(stack, sx, sy);
			g.itemDecorations(Minecraft.getInstance().font, stack, sx, sy);
			hits.add(new Hit(sx, sy, 16, 16, s));
			if (mx >= sx && my >= sy && mx < sx + 16 && my < sy + 16) {
				g.fill(sx, sy, sx + 16, sy + 16, 0x50FFFFFF);
				hovered = stack;
			}
		}
		if (!hovered.isEmpty()) tooltip(g, hovered, mx, my);
	}

	private void nav(GuiGraphicsExtractor g, Font font, int x, int y, int right, int mx, int my) {
		Shop.Nav nav = shop.nav();
		List<Object[]> buttons = new ArrayList<>();
		if (nav.previous() != null) buttons.add(new Object[] {"< Page", nav.previous()});
		if (nav.next() != null) buttons.add(new Object[] {"Page >", nav.next()});
		if (nav.back() != null) buttons.add(new Object[] {"Back", nav.back()});
		if (nav.close() != null) buttons.add(new Object[] {"Close", nav.close()});
		int w = Math.min(70, right - x), by = y;
		for (Object[] b : buttons) {
			if (by + 16 > y + PACK_H) break;
			int slot = (Integer) b[1];
			boolean hover = mx >= x && my >= by && mx < x + w && my < by + 16;
			Theme.button(g, x, by, w, 16, hover, false);
			Component label = RawText.fromLegacy((String) b[0], '§');
			g.text(font, label, x + (w - font.width(label)) / 2, by + 4, Theme.WHITE, true);
			Slot s = slot(slot);
			if (s != null) hits.add(new Hit(x, by, w, 16, s));
			by += 20;
		}
	}

	private Slot slot(int index) {
		for (Slot s : screen.getMenu().slots) if (!(s.container instanceof Inventory) && s.index == index) return s;
		return null;
	}

	private static void tooltip(GuiGraphicsExtractor g, ItemStack stack, int mx, int my) {
		if (!stack.isEmpty()) g.setTooltipForNextFrame(Minecraft.getInstance().font, stack, mx, my);
	}

	private static void title(GuiGraphicsExtractor g, Font font, String text, int x, int y, int w) {
		Component label = Theme.title("§6" + text);
		int tw = font.width(label) + 16, tx = x + (w - tw) / 2, ty = y - Theme.NAMEPLATE_H / 2;
		Theme.nameplate(g, tx, ty, tw, 1f);
		g.text(font, label, tx + 8, ty + 4, Theme.WHITE, true);
	}

	private static Component fit(Font font, Component c, int w) {
		if (font.width(c) <= w) return c;
		String s = RawText.toLegacy(c);
		while (s.length() > 1 && font.width(RawText.fromLegacy(s + "…", '§')) > w) s = s.substring(0, s.length() - 1);
		return RawText.fromLegacy(s + "…", '§');
	}

	@Override
	public boolean allowClick(MouseButtonEvent event) {
		for (Hit h : hits) {
			if (!h.contains(event.x(), event.y())) continue;
			Slot s = h.slot();
			if (s.container instanceof Inventory && !LockGuard.allowClick(screen, s, s.index, ContainerInput.PICKUP)) break;
			Menus.click(screen, s.index, Menus.button(event), ContainerInput.PICKUP);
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
