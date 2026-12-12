package br.com.crowrvo.loki.wardrobe.ui;

import com.mojang.blaze3d.platform.InputConstants;
import br.com.crowrvo.loki.shared.skyblock.infra.Menus;
import br.com.crowrvo.loki.shared.skyblock.ui.MenuRedesigns;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.shared.ui.Theme;
import br.com.crowrvo.loki.wardrobe.domain.Outfits;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

abstract class DressingView implements MenuRedesigns.View {
	static final int BUTTON_H = 16;

	record Hit(int x, int y, int w, int h, int slot, Runnable action) {
		boolean contains(double mx, double my) {
			return mx >= x && my >= y && mx < x + w && my < y + h;
		}
	}

	final AbstractContainerScreen<?> screen;
	final List<Hit> hits = new ArrayList<>();
	private boolean vanilla, ready;
	private long readAt;

	DressingView(AbstractContainerScreen<?> screen) {
		this.screen = screen;
	}

	abstract boolean read();

	abstract void draw(GuiGraphicsExtractor g, Font font, int mx, int my);

	@Override
	public final void render(GuiGraphicsExtractor g, int mx, int my) {
		long now = System.currentTimeMillis();
		if (now - readAt > 250) {
			readAt = now;
			ready = read();
		}
		if (!ready) return;
		hits.clear();
		int sw = g.guiWidth(), sh = g.guiHeight();
		Theme.glyph(g, "planks", 0, 0, sw, sh);
		g.fill(0, 0, sw, sh, 0xA0000000);
		draw(g, Theme.font(), mx, my);
		Font font = Theme.font();
		Component hint = RawText.fromLegacy("§8[Tab] edit in the Hypixel menu", '§');
		g.text(font, hint, sw - font.width(hint) - 6, sh - 12, Theme.WHITE, true);
	}

	void item(GuiGraphicsExtractor g, int slot, String marker, int x, int y, int mx, int my, boolean clickable) {
		ItemStack stack = Menus.stack(screen, slot);
		boolean empty = stack.isEmpty() || BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().endsWith("glass_pane");
		if (empty && marker != null) Theme.markedSlot(g, marker, x, y);
		else Theme.slot(g, x, y);
		boolean hover = mx >= x && my >= y && mx < x + 16 && my < y + 16;
		if (!empty) {
			g.item(stack, x, y);
			if (hover) {
				g.fill(x, y, x + 16, y + 16, 0x50FFFFFF);
				tooltip(g, slot, mx, my);
			}
		}
		if (clickable && !empty) hits.add(new Hit(x, y, 16, 16, slot, null));
	}

	void tooltip(GuiGraphicsExtractor g, int slot, int mx, int my) {
		ItemStack stack = Menus.stack(screen, slot);
		if (!stack.isEmpty()) g.setTooltipForNextFrame(Minecraft.getInstance().font, stack, mx, my);
	}

	boolean button(GuiGraphicsExtractor g, Font font, int x, int y, int w, String label, Integer slot, int mx, int my) {
		boolean hover = slot != null && mx >= x && my >= y && mx < x + w && my < y + BUTTON_H;
		Theme.button(g, x, y, w, BUTTON_H, hover, false);
		Component text = RawText.fromLegacy(slot == null ? "§8" + label.replaceAll("§.", "") : label, '§');
		g.text(font, text, x + (w - font.width(text)) / 2, y + (BUTTON_H - 8) / 2, Theme.WHITE, true);
		if (slot != null) hits.add(new Hit(x, y, w, BUTTON_H, slot, null));
		return hover;
	}

	void nav(GuiGraphicsExtractor g, Font font, Outfits.Nav nav, int page, int pages, int cx, int y, int mx, int my) {
		int w = 60, gap = 6;
		button(g, font, cx - w * 2 - gap * 3 / 2, y, w, "< Page", nav.previous(), mx, my);
		button(g, font, cx - w - gap / 2, y, w, nav.back() != null ? "Back" : "Close", nav.back() != null ? nav.back() : nav.close(), mx, my);
		Component label = RawText.fromLegacy("§7Page §e" + page + "§7/§e" + pages, '§');
		g.text(font, label, cx + gap / 2 + (w - font.width(label)) / 2, y + 4, Theme.WHITE, true);
		button(g, font, cx + w + gap * 3 / 2, y, w, "Page >", nav.next(), mx, my);
	}

	static void title(GuiGraphicsExtractor g, Font font, String text, int x, int y, int w) {
		Component label = Theme.title("§6" + text);
		int tw = font.width(label) + 16, tx = x + (w - tw) / 2, ty = y - Theme.NAMEPLATE_H / 2;
		Theme.nameplate(g, tx, ty, tw, 1f);
		g.text(font, label, tx + 8, ty + 4, Theme.WHITE, true);
	}

	static void centered(GuiGraphicsExtractor g, Font font, Component c, int cx, int y) {
		g.text(font, c, cx - font.width(c) / 2, y, Theme.WHITE, true);
	}

	static Component fit(Font font, String legacy, int w) {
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
			if (h.action() != null) h.action().run();
			else Menus.click(screen, h.slot(), Menus.button(event), ContainerInput.PICKUP);
			break;
		}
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
	public boolean allowScroll(double amount) {
		return false;
	}

	@Override
	public void close() {}
}
