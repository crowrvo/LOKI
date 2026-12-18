package br.com.crowrvo.loki.stash.ui;

import br.com.crowrvo.loki.codex.domain.Codex;
import br.com.crowrvo.loki.codex.infra.NeuRepo;
import br.com.crowrvo.loki.codex.infra.SkyItems;
import br.com.crowrvo.loki.commands.ui.HypixelCommands;
import br.com.crowrvo.loki.shared.ui.Mouse;
import br.com.crowrvo.loki.shared.ui.SearchField;
import br.com.crowrvo.loki.shared.ui.Theme;
import br.com.crowrvo.loki.shared.ui.UiSounds;
import br.com.crowrvo.loki.stash.domain.Stash;
import br.com.crowrvo.loki.stash.infra.StashTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class FindScreen extends Screen {
	private static final int W = 300, ROW = 22, MAX = 60;
	private static String last = "";

	private record Chip(int x, int y, int w, String command) {}

	private final SearchField search;
	private final List<Chip> chips = new ArrayList<>();
	private List<String> results = List.of();
	private int scroll, max, x0, y0, h;

	public FindScreen() {
		super(Minecraft.getInstance(), Theme.font(), Component.literal("Find"));
		search = new SearchField(this, "Search everything you own…", last, s -> {
			last = s;
			scroll = 0;
			refresh();
		});
	}

	@Override
	protected void init() {
		h = Math.min(height - 40, 280);
		x0 = (width - W) / 2;
		y0 = (height - h) / 2;
		refresh();
		search.focus();
	}

	private void refresh() {
		Stash stash = StashTracker.stash();
		Codex codex = NeuRepo.CODEX;
		if (stash == null || codex.isEmpty()) {
			results = List.of();
			return;
		}
		List<String> found = new ArrayList<>();
		if (last.isBlank()) {
			java.util.Set<String> ids = new java.util.HashSet<>();
			stash.sources.values().forEach(m -> m.forEach((id, n) -> { if (n > 0) ids.add(id); }));
			found.addAll(ids);
			found.sort(Comparator.comparingLong(stash::count).reversed());
		} else {
			for (String id : codex.search(last, Codex.Kind.ALL)) if (stash.count(id) > 0) found.add(id);
		}
		results = found.subList(0, Math.min(MAX, found.size()));
		StorageSearch.highlight(last.isBlank() ? List.of() : results);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
		Theme.panel(g, x0, y0, W, h);
		g.centeredText(font, Theme.title("§6Find"), x0 + W / 2, y0 + 8, Theme.GOLD);
		search.render(g, x0 + 10, y0 + 22, W - 20);
		int top = y0 + 46, bottom = y0 + h - 10;
		chips.clear();
		Stash stash = StashTracker.stash();
		Codex codex = NeuRepo.CODEX;
		if (stash == null) {
			g.centeredText(font, Component.literal("Join a SkyBlock profile first."), x0 + W / 2, top + 10, Theme.GRAY);
		} else if (results.isEmpty()) {
			g.centeredText(font, Component.literal("Nothing stored matches."), x0 + W / 2, top + 10, Theme.GRAY);
			g.centeredText(font, Component.literal("Open each ender chest page, backpack and /sacks once."), x0 + W / 2, top + 22, Theme.DARK_GRAY);
		}
		g.enableScissor(x0 + 4, top, x0 + W - 4, bottom);
		int y = top - scroll;
		String hoverItem = null;
		for (String id : results) {
			List<Stash.Spot> spots = stash.spots(id);
			int lines = 1 + (spots.size() + 2) / 3;
			int rh = ROW + (lines - 1) * 12;
			if (y + rh >= top && y < bottom) {
				Theme.inset(g, x0 + 8, y, W - 16, rh - 2);
				g.item(SkyItems.shown(id), x0 + 12, y + 2);
				if (mx >= x0 + 12 && mx < x0 + 28 && my >= y + 2 && my < y + 18 && my >= top && my < bottom) hoverItem = id;
				g.text(font, font.plainSubstrByWidth(codex.name(id), W - 110), x0 + 32, y + 6, Theme.GOLD, true);
				String total = "×" + String.format("%,d", stash.count(id));
				g.text(font, total, x0 + W - 14 - font.width(total), y + 6, Theme.WHITE, true);
				int cx = x0 + 32, cy = y + 18;
				for (int i = 0; i < spots.size(); i++) {
					if (i > 0 && i % 3 == 0) {
						cx = x0 + 32;
						cy += 12;
					}
					Stash.Spot s = spots.get(i);
					String label = s.label() + " " + String.format("%,d", s.count());
					int cw = Math.min(font.width(label) + 8, (W - 48) / 3);
					boolean hover = s.command() != null && mx >= cx && mx < cx + cw && my >= cy && my < cy + 11 && my >= top && my < bottom;
					if (s.command() != null) Theme.button(g, cx, cy, cw, 11, hover, false);
					g.text(font, font.plainSubstrByWidth(label, cw - 6), cx + 4, cy + 2, s.command() != null ? (hover ? Theme.YELLOW : Theme.WHITE) : Theme.GRAY, false);
					if (s.command() != null) chips.add(new Chip(cx, cy, cw, s.command()));
					cx += cw + 3;
				}
			}
			y += rh;
		}
		g.disableScissor();
		max = Math.max(0, y + scroll - bottom);
		super.extractRenderState(g, mx, my, a);
		if (hoverItem != null) g.setComponentTooltipForNextFrame(font, Screen.getTooltipFromItem(minecraft, SkyItems.shown(hoverItem)), mx, my);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
		if (search.click(e.x(), e.y())) return true;
		if (!Mouse.left(e)) return super.mouseClicked(e, doubleClick);
		for (Chip c : chips) {
			if (e.x() < c.x || e.x() >= c.x + c.w || e.y() < c.y || e.y() >= c.y + 11) continue;
			UiSounds.click();
			onClose();
			HypixelCommands.sendToServer(c.command.substring(1));
			return true;
		}
		return super.mouseClicked(e, doubleClick);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double dx, double dy) {
		scroll = (int) Math.clamp(scroll - dy * ROW, 0, max);
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		if (e.isEscape()) {
			onClose();
			return true;
		}
		return search.key(e) || super.keyPressed(e);
	}

	@Override
	public boolean charTyped(CharacterEvent e) {
		return search.character(e) || super.charTyped(e);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
