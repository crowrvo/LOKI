package br.com.crowrvo.loki.chat.ui;

import br.com.crowrvo.loki.shared.ui.Mouse;
import br.com.crowrvo.loki.chat.infra.MessageMeta;
import br.com.crowrvo.loki.chat.domain.MessageClassifier;
import br.com.crowrvo.loki.chat.tabs.domain.ChatTab;
import br.com.crowrvo.loki.LokiConfig;
import br.com.crowrvo.loki.chat.mixin.CommandSuggestionsAccessor;
import br.com.crowrvo.loki.chat.image.infra.ImageMarkers;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.chat.mixin.ChatScreenAccessor;
import br.com.crowrvo.loki.chat.image.infra.ImageCache;
import br.com.crowrvo.loki.chat.mixin.SuggestionsListAccessor;
import br.com.crowrvo.loki.chat.dm.ui.DmToast;
import br.com.crowrvo.loki.chat.infra.LineFinder;
import br.com.crowrvo.loki.viewer.ui.ViewerScreen;
import br.com.crowrvo.loki.shared.ui.Theme;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class ChatOverlay {
	private static final int TAB_H = Theme.BUTTON_MIN;
	private static final int TAB_PAD = 6;
	private static final int ITEM_H = 13;

	private record MenuItem(String label, Runnable action) {}

	private static List<MenuItem> menu;
	private static GuiMessage selected;
	private static int menuX, menuY, menuW;
	private static String toast;
	private static long toastUntil;

	public static void attach(ChatScreen screen) {
		closeMenu();
		ScreenEvents.afterExtract(screen).register((s, g, mouseX, mouseY, delta) -> {
			Minecraft mc = Minecraft.getInstance();
			if (menu != null) {
				drawSelection(g);
				drawMenu(g, Theme.font(), mouseX, mouseY);
			}
			else drawImageHover(g, mc, mouseX, mouseY);
			drawToast(g, Theme.font(), s.height);
		});
		ScreenMouseEvents.allowMouseClick(screen).register((s, event) -> {
			int mx = (int) event.x(), my = (int) event.y();
			if (overSuggestions(s, mx, my)) return true;
			Font font = Theme.font();

			if (menu != null) {
				int idx = menuItemAt(mx, my);
				if (idx >= 0 && Mouse.left(event)) menu.get(idx).action().run();
				closeMenu();
				return false;
			}
			if (Mouse.left(event) && DmToast.click(mx, my)) return false;
			if (Mouse.left(event)) {
				int idx = tabAt(font, s.height, mx, my);
				if (idx < 0) return true;
				TabButton b = buttons().get(idx);
				if (b.dm()) LokiClient.openDms(null);
				else LokiClient.TABS.select(b.tab());
				return false;
			}
			if (Mouse.right(event) && LokiClient.CONFIG.chat.menu.enabled) {
				GuiMessage msg = LineFinder.find(mx, my);
				if (msg == null) return true;
				openMenu(font, msg, mx, my, s.width, s.height);
				return false;
			}
			return true;
		});
	}

	private static void closeMenu() {
		menu = null;
		selected = null;
	}

	private static void drawSelection(GuiGraphicsExtractor g) {
		if (selected == null) return;
		for (int[] r : LineFinder.bounds(selected)) {
			g.fill(r[0], r[1], r[2], r[3], Theme.HIGHLIGHT);
			g.fill(r[0], r[1], r[0] + 1, r[3], Theme.GOLD_FILL);
		}
	}

	private static void openMenu(Font font, GuiMessage msg, int mx, int my, int sw, int sh) {
		MessageMeta meta = LokiClient.TABS.meta(msg);
		Component original = meta.original();
		List<MenuItem> items = new ArrayList<>();
		String sender = MessageClassifier.sender(meta.text(), meta.kind());
		if (sender != null) {
			items.add(new MenuItem("View profile: " + sender, () -> {
				if (LokiClient.CONFIG.menus.viewer) ViewerScreen.open(sender);
				else LokiClient.runCommand(LokiClient.CONFIG.chat.menu.profileCommand.replace("{name}", sender));
			}));
			items.add(new MenuItem("Message " + sender, () -> LokiClient.openDms(sender)));
		}
		items.add(new MenuItem("Copy text", () -> copy(meta.text())));
		items.add(new MenuItem("Copy RAW (§ codes)", () -> copy(RawText.toLegacy(original))));
		Set<String> urls = ImageMarkers.urls(msg.content());
		if (!urls.isEmpty()) {
			items.add(new MenuItem(urls.size() > 1 ? "Copy image URLs" : "Copy image URL",
					() -> copy(String.join(" ", urls))));
		}
		int w = 0;
		for (MenuItem it : items) w = Math.max(w, font.width(it.label()));
		menuW = w + 10;
		menuX = Math.min(mx, sw - menuW - 2);
		menuY = Math.min(my, sh - items.size() * ITEM_H - 2);
		menu = items;
		selected = msg;
	}

	private static int menuItemAt(int mx, int my) {
		if (mx < menuX || mx >= menuX + menuW || my < menuY) return -1;
		int idx = (my - menuY) / ITEM_H;
		return idx < menu.size() ? idx : -1;
	}

	private static void copy(String text) {
		Minecraft.getInstance().keyboardHandler.setClipboard(text);
		toast = "Copied!";
		toastUntil = System.currentTimeMillis() + 1200;
	}

	private static void drawMenu(GuiGraphicsExtractor g, Font font, int mx, int my) {
		g.nextStratum();
		int h = menu.size() * ITEM_H;
		Theme.frame(g, menuX - 3, menuY - 3, menuW + 6, h + 6);
		int hover = menuItemAt(mx, my);
		for (int i = 0; i < menu.size(); i++) {
			int y = menuY + i * ITEM_H;
			if (i == hover) g.fill(menuX, y, menuX + menuW, y + ITEM_H, Theme.HIGHLIGHT);
			g.text(font, menu.get(i).label(), menuX + 5, y + 3, i == hover ? Theme.YELLOW : Theme.WHITE, true);
		}
	}

	private static void drawToast(GuiGraphicsExtractor g, Font font, int sh) {
		if (toast == null || System.currentTimeMillis() > toastUntil) return;
		int w = font.width(toast) + 8;
		int x = g.guiWidth() - w - 4;
		int y = sh - 40;
		Theme.frame(g, x, y, w, 15);
		g.text(font, toast, x + 4, y + 4, Theme.GREEN, true);
	}

	private static int barY(int screenHeight) {
		return screenHeight - 14 - TAB_H - 2;
	}

	private record TabButton(String name, int unread, boolean dm, int tab) {}

	private static final int MAX_NAME_W = 70;

	private static List<TabButton> buttons() {
		List<TabButton> out = new ArrayList<>();
		List<ChatTab> tabs = LokiClient.TABS.tabs();
		if (tabs.size() > 1) {
			for (int i = 0; i < tabs.size(); i++) out.add(new TabButton(tabs.get(i).name, LokiClient.TABS.unread(i), false, i));
		}
		if (LokiClient.CONFIG.chat.dms.enabled) out.add(new TabButton("DMs", LokiClient.DMS.unread(), true, -1));
		return out;
	}

	private static String shownName(Font font, String name) {
		return font.width(name) <= MAX_NAME_W ? name : font.plainSubstrByWidth(name, MAX_NAME_W - font.width("…")) + "…";
	}

	private static String badge(int unread) {
		return unread > 99 ? "99+" : String.valueOf(unread);
	}

	private static int width(Font font, TabButton b) {
		int w = font.width(shownName(font, b.name())) + TAB_PAD * 2;
		return b.unread() > 0 ? w + font.width(badge(b.unread())) + 5 : w;
	}

	private static int tabAt(Font font, int screenHeight, int mx, int my) {
		int y = barY(screenHeight);
		if (my < y || my >= y + TAB_H) return -1;
		int x = 2;
		List<TabButton> buttons = buttons();
		for (int i = 0; i < buttons.size(); i++) {
			int w = width(font, buttons.get(i));
			if (mx >= x && mx < x + w) return i;
			x += w + 2;
		}
		return -1;
	}

	public static void drawTabs(ChatScreen screen, GuiGraphicsExtractor g, int mouseX, int mouseY) {
		drawTabs(g, Theme.font(), screen.height, mouseX, mouseY);
	}

	private static boolean overSuggestions(Screen screen, int mx, int my) {
		var list = ((CommandSuggestionsAccessor) ((ChatScreenAccessor) screen).loki$suggestions()).loki$list();
		return list != null && ((SuggestionsListAccessor) list).loki$rect().contains(mx, my);
	}

	private static void drawTabs(GuiGraphicsExtractor g, Font font, int screenHeight, int mx, int my) {
		int y = barY(screenHeight);
		int x = 2;
		List<TabButton> buttons = buttons();
		int active = LokiClient.TABS.activeIndex();
		for (int i = 0; i < buttons.size(); i++) {
			TabButton b = buttons.get(i);
			int w = width(font, b);
			boolean hover = mx >= x && mx < x + w && my >= y && my < y + TAB_H;
			boolean current = !b.dm() && b.tab() == active;
			int fg = current ? Theme.YELLOW : b.dm() ? Theme.LIGHT_PURPLE : Theme.WHITE;
			Theme.button(g, x, y, w, TAB_H, hover, current);
			g.text(font, shownName(font, b.name()), x + TAB_PAD, y + 3, fg, true);
			if (b.unread() > 0) {
				String n = badge(b.unread());
				int bx = x + w - TAB_PAD - font.width(n) - 2;
				g.fill(bx - 1, y + 2, bx + font.width(n) + 2, y + TAB_H - 2, 0xFF1E1208);
				g.fill(bx, y + 3, bx + font.width(n) + 1, y + TAB_H - 3, b.dm() ? 0xFF9B59D0 : Theme.RED_FILL);
				g.text(font, n, bx + 1, y + 3, Theme.WHITE, true);
			}
			x += w + 2;
		}
	}

	private static void drawImageHover(GuiGraphicsExtractor g, Minecraft mc, int mx, int my) {
		ActiveTextCollector.ClickableStyleFinder finder = new ActiveTextCollector.ClickableStyleFinder(mc.font, mx, my);
		mc.gui.hud.getChat().captureClickableText(finder, mc.getWindow().getGuiScaledHeight(),
				mc.gui.hud.getGuiTicks(), ChatComponent.DisplayMode.FOREGROUND);
		Style style = finder.result();
		if (style == null || !(style.getClickEvent() instanceof ClickEvent.OpenUrl open)) return;
		String url = open.uri().toString();
		if (!ImageMarkers.isImageUrl(url)) return;

		LokiConfig cfg = LokiClient.CONFIG;
		ImageCache.Entry entry = ImageCache.get(url);
		g.nextStratum();

		if (entry.state != ImageCache.State.READY) {
			String msg = entry.state == ImageCache.State.LOADING ? "Loading image..." : "Failed to load image";
			int w = Theme.font().width(msg) + 8;
			int x = Math.min(mx + 10, g.guiWidth() - w - 2);
			int y = Math.max(2, my - 18);
			Theme.frame(g, x, y, w, 15);
			g.text(Theme.font(), msg, x + 4, y + 4, Theme.GRAY, true);
			return;
		}

		double scale = Math.min(1.0, Math.min((double) cfg.bridge.images.maxWidth / entry.width, (double) cfg.bridge.images.maxHeight / entry.height));
		int w = Math.max(1, (int) (entry.width * scale));
		int h = Math.max(1, (int) (entry.height * scale));
		int x = Math.min(mx + 10, g.guiWidth() - w - 4);
		int y = Math.max(4, my - h - 10);
		Theme.frame(g, x - 3, y - 3, w + 6, h + 6);
		g.blit(RenderPipelines.GUI_TEXTURED, entry.texture, x, y, 0f, 0f, w, h, entry.width, entry.height, entry.width, entry.height);
	}

	private ChatOverlay() {}
}
