package br.com.crowrvo.loki.profiles.ui;

import br.com.crowrvo.loki.shared.ui.Mouse;
import br.com.crowrvo.loki.shared.skyblock.ui.MenuRedesigns;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.shared.skyblock.domain.MenuSlot;
import br.com.crowrvo.loki.shared.skyblock.infra.Menus;
import br.com.crowrvo.loki.shared.ui.Theme;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ContainerInput;

final class ProfileDeleteScreen implements MenuRedesigns.View {
	private static final long HOLD_MS = 2000;
	private static final int W = 240, H = 120;

	private final AbstractContainerScreen<?> screen;
	private final String profile = ProfileDetailScreen.last;
	private MenuSlot cancel, confirm;
	private long holdFrom, readAt;
	private boolean holding;
	private final int countdown;
	private boolean sent;
	private int cancelX, confirmX, by, bw;

	ProfileDeleteScreen(AbstractContainerScreen<?> screen, String title) {
		ScreenMouseEvents.afterMouseRelease(screen).register((s, e, consumed) -> {
			holding = false;
			return consumed;
		});
		this.screen = screen;
		String digits = title.replaceAll("\\D", "");
		countdown = digits.isEmpty() ? 0 : Integer.parseInt(digits);
	}

	private void read() {
		long now = System.currentTimeMillis();
		if (now - readAt < 250) return;
		readAt = now;
		cancel = confirm = null;
		for (MenuSlot s : Menus.slots(screen)) {
			String name = TabWidgets.strip(s.name()).strip();
			if (name.equals("Cancel") || name.equals("Close") || name.equals("Go Back")) cancel = s;
			else if (!name.isEmpty() && !s.item().endsWith("glass_pane")) confirm = s;
		}
	}

	@Override
	public void render(GuiGraphicsExtractor g, int mx, int my) {
		read();
		Font font = Theme.font();
		int sw = g.guiWidth(), sh = g.guiHeight();
		g.fill(0, 0, sw, sh, 0xE0200608);
		int x = (sw - W) / 2, y = (sh - H) / 2;
		Theme.glyph(g, "hall/card", x, y, W, H);
		g.fill(x + 8, y + 8, x + W - 8, y + H - 8, 0x50A01020);
		Component title = Theme.title("§c§lDelete Profile");
		g.text(font, title, (sw - font.width(title)) / 2, y + 14, Theme.WHITE, true);
		Component name = RawText.fromLegacy("§f" + (profile == null ? "this profile" : profile) + "§c?", '§');
		g.text(font, name, (sw - font.width(name)) / 2, y + 30, Theme.WHITE, true);
		Component warn = RawText.fromLegacy("§7Everything on it is lost forever.", '§');
		g.text(font, warn, (sw - font.width(warn)) / 2, y + 46, Theme.WHITE, true);

		bw = 96;
		by = y + H - ProfilesScreen.BUTTON_H - 14;
		cancelX = x + W / 2 - bw - 4;
		confirmX = x + W / 2 + 4;
		if (cancel != null) {
			boolean hover = ProfilesScreen.button(g, font, "button_back", cancelX, by, bw, "Cancel", mx, my, true);
			if (hover) g.setTooltipForNextFrame(Minecraft.getInstance().font, Menus.stack(screen, cancel.slot()), mx, my);
		}
		boolean ready = confirm != null && !sent && countdown == 0;
		boolean over = ready && mx >= confirmX && my >= by && mx < confirmX + bw && my < by + ProfilesScreen.BUTTON_H;
		boolean pressed = holding;
		if (!over || !pressed) holdFrom = 0;
		else if (holdFrom == 0) holdFrom = System.currentTimeMillis();
		double progress = holdFrom == 0 ? 0 : Math.min(1, (System.currentTimeMillis() - holdFrom) / (double) HOLD_MS);
		ProfilesScreen.button(g, font, "button_delete", confirmX, by, bw, ready ? "§cHold to delete" : countdown > 0 ? "§8Wait " + countdown + "…" : "§8Wait…", mx, my, ready);
		if (progress > 0) g.fill(confirmX + 3, by + ProfilesScreen.BUTTON_H - 5, confirmX + 3 + (int) ((bw - 6) * progress), by + ProfilesScreen.BUTTON_H - 3, 0xFFFF4040);
		if (progress >= 1) {
			sent = true;
			Menus.click(screen, confirm.slot(), 0, ContainerInput.PICKUP);
		}
	}

	@Override
	public boolean allowClick(MouseButtonEvent event) {
		if (Mouse.left(event)) holding = true;
		if (cancel != null && event.x() >= cancelX && event.x() < cancelX + bw && event.y() >= by && event.y() < by + ProfilesScreen.BUTTON_H) {
			Menus.click(screen, cancel.slot(), 0, ContainerInput.PICKUP);
		}
		return false;
	}

	@Override
	public boolean allowScroll(double amount) {
		return false;
	}

	@Override
	public void close() {}
}
