package br.com.crowrvo.loki.quests.ui;

import br.com.crowrvo.loki.shared.ui.Mouse;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.quests.domain.Goals;
import br.com.crowrvo.loki.codex.infra.NeuRepo;
import br.com.crowrvo.loki.quests.infra.GoalBook;
import br.com.crowrvo.loki.codex.domain.Codex;
import br.com.crowrvo.loki.quests.infra.BestiaryTracker;
import br.com.crowrvo.loki.codex.infra.SkyItems;
import br.com.crowrvo.loki.quests.infra.MobBook;
import br.com.crowrvo.loki.shared.ui.Theme;
import br.com.crowrvo.loki.viewer.domain.Collections;
import br.com.crowrvo.loki.viewer.domain.Bestiary;
import br.com.crowrvo.loki.viewer.infra.CollectionsRepo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

public final class QuestScreen extends Screen {
	private enum Mode {
		ITEMS("Items", "Items", "Search items…"),
		KILLS("Kills", "Kills", "Search mobs…"),
		NOTE("Note", "Note", "Write your quest…");

		final String label, brief, hint;

		Mode(String label, String brief, String hint) {
			this.label = label;
			this.brief = brief;
			this.hint = hint;
		}
	}

	private record Pick(String id, String name, long[] tiers) {
		Pick(String id, String name) {
			this(id, name, null);
		}
	}

	private record Hit(int x, int y, int w, int h, Runnable action) {
		boolean over(double mx, double my) {
			return mx >= x && my >= y && mx < x + w && my < y + h;
		}
	}

	private static final int SIDE = 12, TOP = 30, BOTTOM = 14, ROW_H = 26, PICK_H = 18, TAB_H = 15;

	private final List<Hit> hits = new ArrayList<>();
	private Mode mode = Mode.ITEMS;
	private boolean bestiary, collection;
	private int tier;
	private EditBox search, amount;
	private List<Pick> results = List.of();
	private Pick picked;
	private int scroll, pickScroll;
	private String error;
	private ItemStack hovered;
	private int x0, y0, x1, y1, split;

	public QuestScreen() {
		super(Minecraft.getInstance(), Theme.font(), Component.literal("My Quests"));
	}

	@Override
	protected void init() {
		int w = Math.min(width - 20, 470), h = Math.min(height - 20, 280);
		x0 = (width - w) / 2;
		y0 = (height - h) / 2;
		x1 = x0 + w;
		y1 = y0 + h;
		split = x0 + w * 11 / 20;
		String typed = search != null ? search.getValue() : "", count = amount != null ? amount.getValue() : "";
		int cx = split + 8, cw = x1 - SIDE - cx;
		search = box(cx, y0 + TOP + TAB_H + 10, cw, typed, 60);
		search.setResponder(s -> refresh());
		amount = box(cx + 50, y1 - BOTTOM - 46, cw - 50, count, 12);
		amount.setResponder(s -> error = null);
		addRenderableWidget(search);
		addRenderableWidget(amount);
		setInitialFocus(search);
		refresh();
	}

	private EditBox box(int x, int y, int w, String value, int max) {
		EditBox box = new EditBox(font, x + 6, y + 5, w - 12, 10, Component.empty());
		box.setBordered(false);
		box.setTextColor(Theme.WHITE);
		box.setMaxLength(max);
		box.setValue(value);
		return box;
	}

	private void setMode(Mode m) {
		mode = m;
		pick(null);
		error = null;
		refresh();
	}

	private void refresh() {
		pickScroll = 0;
		error = null;
		String q = search.getValue().strip().toLowerCase(Locale.ROOT);
		boolean collections = collecting();
		search.setHint(Component.literal(collections ? "Search collections…" : mode.hint).withColor(Theme.DARK_GRAY_ON_WOOD));
		amount.setHint(Component.literal(mode == Mode.KILLS && bestiary ? "every tier" : mode == Mode.KILLS ? "e.g. 500" : "e.g. 1.5k").withColor(Theme.DARK_GRAY_ON_WOOD));
		amount.setVisible(mode != Mode.NOTE && !collections);
		List<Pick> out = new ArrayList<>();
		if (collections) {
			for (Collections.Category cat : CollectionsRepo.categories())
				for (Collections.Item c : cat.items())
					if (c.name().toLowerCase(Locale.ROOT).contains(q)) out.add(new Pick(c.icon(), c.name(), c.tiers()));
		} else if (mode == Mode.ITEMS && !q.isEmpty()) {
			Codex codex = NeuRepo.CODEX;
			for (String id : codex.search(q, Codex.Kind.ALL)) {
				out.add(new Pick(id, codex.name(id)));
				if (out.size() == 100) break;
			}
		} else if (mode == Mode.KILLS) {
			for (Bestiary.Family f : BestiaryTracker.families()) {
				if (!f.name().toLowerCase(Locale.ROOT).contains(q)) continue;
				out.add(new Pick(null, f.name()));
				if (out.size() == 100) break;
			}
			if (!bestiary)
				for (String name : MobBook.names().matching(q, 100)) {
					if (out.size() == 100) break;
					if (out.stream().noneMatch(p -> p.name().equalsIgnoreCase(name))) out.add(new Pick(null, name));
				}
		}
		results = out;
	}

	private boolean collecting() {
		return mode == Mode.ITEMS && collection;
	}

	private void pick(Pick p) {
		picked = p;
		tier = 0;
		error = null;
	}

	private long tierAmount() {
		return picked == null || picked.tiers() == null || tier == 0 ? 0 : picked.tiers()[tier - 1];
	}

	private Goals goals() {
		return GoalBook.get();
	}

	private void add() {
		Goals g = goals();
		if (g == null) {
			error = "Wait for your SkyBlock profile to load.";
			return;
		}
		if (g.all().size() >= Goals.MAX) {
			error = "Quest log is full (" + Goals.MAX + ").";
			return;
		}
		boolean ok;
		if (mode == Mode.NOTE) {
			ok = g.add(search.getValue());
			if (!ok) error = "Write something first.";
		} else if (mode == Mode.KILLS) {
			long n = amount.getValue().isBlank() ? 0 : Goals.amount(amount.getValue().strip());
			String mob = mob();
			if (mob == null) error = bestiary ? "Pick a family from the list." : "Pick or type a mob.";
			else if (!bestiary && n <= 0) error = "Set how many kills.";
			ok = error == null && g.trackMob(mob, n, bestiary);
		} else {
			boolean collections = collecting();
			long n = collections ? tierAmount() : amount.getValue().isBlank() ? 0 : Goals.amount(amount.getValue().strip());
			if (picked == null) error = "Pick " + (collections ? "a collection" : "an item") + " from the list.";
			else if (!collections && n <= 0) error = "Set how many you want.";
			ok = error == null && g.track(picked.id(), picked.name(), n, collections);
		}
		if (!ok) return;
		GoalBook.save();
		search.setValue("");
		amount.setValue("");
		pick(null);
		scroll = Integer.MAX_VALUE;
	}

	private String mob() {
		if (picked != null) return picked.name();
		String typed = search.getValue().strip();
		return bestiary || typed.isEmpty() ? null : typed;
	}

	private void change(Runnable action) {
		action.run();
		GoalBook.save();
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		int mx = mouseX, my = mouseY;
		hits.clear();
		Theme.panel(g, x0, y0, x1 - x0, y1 - y0);
		g.text(font, Theme.title("§6§lMy Quests"), x0 + Theme.PANEL_BORDER + 4, y0 + (Theme.PANEL_EDGE + TOP) / 2 - 6, Theme.WHITE, true);
		Theme.inset(g, x0 + SIDE, y0 + TOP, split - x0 - SIDE, y1 - BOTTOM - y0 - TOP);
		drawLog(g, mx, my);
		drawComposer(g, mx, my);
		super.extractRenderState(g, mouseX, mouseY, a);
		if (hovered != null && !hovered.isEmpty()) g.setTooltipForNextFrame(Minecraft.getInstance().font, hovered, mx, my);
		hovered = null;
	}

	private void drawLog(GuiGraphicsExtractor g, int mx, int my) {
		Goals goals = goals();
		int lx = x0 + SIDE + 6, lw = split - lx - 6, top = y0 + TOP + 6, bottom = y1 - BOTTOM - 6;
		if (goals == null) {
			g.text(font, "Waiting for your SkyBlock profile…", lx, top + 2, Theme.GRAY, false);
			return;
		}
		List<Goals.Goal> all = goals.all();
		long done = all.stream().filter(q -> q.finished(GoalQuests.TRACKER)).count();
		g.text(font, RawText.fromLegacy("§7" + done + "/" + all.size() + " done", '§'), lx, top, Theme.WHITE, false);
		if (done > 0) {
			String label = "Clear finished";
			int bw = font.width(label) + 10, bx = lx + lw - bw;
			boolean over = mx >= bx && my >= top - 3 && mx < bx + bw && my < top + 11;
			Theme.button(g, bx, top - 3, bw, 14, over, false);
			g.text(font, label, bx + 5, top, Theme.WHITE, true);
			hits.add(new Hit(bx, top - 3, bw, 14, () -> change(() -> goals.clearDone(GoalQuests.TRACKER))));
		}
		int listTop = top + 16;
		if (all.isEmpty()) {
			g.text(font, "No quests yet.", lx, listTop + 4, Theme.GRAY, false);
			g.text(font, "Create one on the right →", lx, listTop + 16, Theme.DARK_GRAY_ON_WOOD, false);
			return;
		}
		int visible = Math.max(1, (bottom - listTop) / ROW_H);
		scroll = Math.clamp(scroll, 0, Math.max(0, all.size() - visible));
		g.enableScissor(lx - 2, listTop, lx + lw + 2, bottom);
		int y = listTop;
		for (int i = scroll; i < all.size() && y + ROW_H <= bottom + 1; i++, y += ROW_H)
			drawQuest(g, goals, all.get(i), i + 1, lx, y, lw, mx, my);
		g.disableScissor();
		if (all.size() > visible) {
			int track = bottom - listTop, knob = Math.max(10, track * visible / all.size());
			int ky = listTop + (track - knob) * scroll / Math.max(1, all.size() - visible);
			g.fill(lx + lw + 1, listTop, lx + lw + 3, bottom, Theme.TRACK);
			g.fill(lx + lw + 1, ky, lx + lw + 3, ky + knob, Theme.KNOB);
		}
	}

	private void drawQuest(GuiGraphicsExtractor g, Goals goals, Goals.Goal q, int n, int x, int y, int w, int mx, int my) {
		boolean finished = q.finished(GoalQuests.TRACKER), over = mx >= x && my >= y && mx < x + w && my < y + ROW_H - 2;
		if (over) g.fill(x - 2, y, x + w, y + ROW_H - 2, Theme.HIGHLIGHT);
		int tx = x + 20;
		if (q.tracked()) {
			ItemStack stack = q.mob() != null ? mobIcon(q.bestiary()) : SkyItems.stack(q.item());
			g.item(stack, x, y + 3);
			if (mx >= x && my >= y + 3 && mx < x + 16 && my < y + 19) hovered = stack;
		} else g.text(font, finished ? "✔" : "•", x + 5, y + 7, finished ? Theme.GREEN : Theme.YELLOW, true);

		String name = q.tracked() ? Goals.title(q, GoalQuests::name) : q.text();
		int buttons = over ? 4 * (Theme.ICON_BUTTON + 1) : 0;
		String progress = q.tracked() ? Goals.progress(q, GoalQuests.TRACKER) : "";
		int pw = font.width(RawText.fromLegacy(progress, '§'));
		int room = w - 20 - buttons - (over ? 0 : pw + 4);
		g.text(font, RawText.fromLegacy((finished ? "§a§m" : "§f") + font.plainSubstrByWidth(name, room), '§'), tx, y + 3, Theme.WHITE, true);
		if (!over && !progress.isEmpty()) g.text(font, RawText.fromLegacy(progress, '§'), x + w - pw, y + 3, Theme.WHITE, false);

		int bw = w - 20 - buttons - 2;
		g.fill(tx, y + 15, tx + bw, y + 18, Theme.TRACK);
		int fill = Math.round(bw * Goals.fraction(q, GoalQuests.TRACKER));
		if (fill > 0) g.fill(tx, y + 15, tx + fill, y + 18, finished ? Theme.GREEN_FILL : Theme.GOLD_FILL);

		if (!over) return;
		int bx = x + w - buttons, by = y + (ROW_H - 2 - Theme.ICON_BUTTON) / 2;
		button(g, bx, by, q.done() ? "↺" : "✔", Theme.GREEN, mx, my, () -> change(() -> goals.toggle(n)));
		button(g, bx + 17, by, "▲", Theme.YELLOW, mx, my, () -> change(() -> goals.move(n, -1)));
		button(g, bx + 34, by, "▼", Theme.YELLOW, mx, my, () -> change(() -> goals.move(n, 1)));
		button(g, bx + 51, by, "✕", Theme.RED, mx, my, () -> change(() -> goals.remove(n)));
	}

	private void button(GuiGraphicsExtractor g, int x, int y, String icon, int color, int mx, int my, Runnable action) {
		boolean over = mx >= x && my >= y && mx < x + Theme.ICON_BUTTON && my < y + Theme.ICON_BUTTON;
		Theme.iconButton(g, font, x, y, icon, color, over);
		hits.add(new Hit(x, y, Theme.ICON_BUTTON, Theme.ICON_BUTTON, action));
	}

	private void drawComposer(GuiGraphicsExtractor g, int mx, int my) {
		int cx = split + 8, cw = x1 - SIDE - cx, y = y0 + TOP;
		g.text(font, Theme.title("§6New Quest"), cx, y, Theme.WHITE, true);
		y += 11;
		int tabs = Mode.values().length, tw = (cw - 2 * (tabs - 1)) / tabs;
		for (Mode m : Mode.values()) {
			int tx = cx + m.ordinal() * (tw + 2);
			boolean over = mx >= tx && my >= y && mx < tx + tw && my < y + TAB_H;
			String label = font.width(m.label) + 4 <= tw ? m.label : m.brief;
			Theme.button(g, tx, y, tw, TAB_H, over, m == mode);
			g.text(font, label, tx + (tw - font.width(label)) / 2, y + 4, m == mode ? Theme.YELLOW : Theme.WHITE, true);
			hits.add(new Hit(tx, y, tw, TAB_H, () -> setMode(m)));
		}
		Theme.field(g, search.getX() - 6, search.getY() - 5, search.getWidth() + 12, Theme.FIELD_H);

		boolean toggles = mode == Mode.KILLS || mode == Mode.ITEMS;
		int listTop = search.getY() + 18, listBottom = amount.getY() - (toggles ? 38 : 20);
		if (mode == Mode.KILLS) drawToggles(g, cx, amount.getY() - 33, cw, "My kills", "Bestiary", bestiary, v -> bestiary = v, mx, my);
		if (mode == Mode.ITEMS) drawToggles(g, cx, amount.getY() - 33, cw, "Owned", "Collection", collection, v -> {
			collection = v;
			pick(null);
		}, mx, my);
		if (mode == Mode.NOTE) drawNoteHelp(g, cx, listTop + 2, cw);
		else drawPicks(g, cx, listTop, cw, listBottom, mx, my);

		if (amount.isVisible()) {
			g.text(font, "Amount", cx, amount.getY() + 1, Theme.GRAY, false);
			Theme.field(g, amount.getX() - 6, amount.getY() - 5, amount.getWidth() + 12, Theme.FIELD_H);
		} else if (collecting()) drawTiers(g, cx, amount.getY() - 3, cw, mx, my);

		String preview = preview();
		int py = y1 - BOTTOM - 26;
		if (error != null) g.text(font, font.plainSubstrByWidth(error, cw), cx, py, Theme.RED, false);
		else if (preview != null) g.text(font, RawText.fromLegacy("§8→ §7" + font.plainSubstrByWidth(preview, cw - 12), '§'), cx, py, Theme.WHITE, false);

		String label = "Add Quest";
		int bw = font.width(label) + 20, bx = cx + cw - bw, by = y1 - BOTTOM - 16;
		boolean over = mx >= bx && my >= by && mx < bx + bw && my < by + 16;
		Theme.button(g, bx, by, bw, 16, over, preview != null);
		g.text(font, label, bx + 10, by + 4, preview != null ? Theme.YELLOW : Theme.GRAY, true);
		hits.add(new Hit(bx, by, bw, 16, this::add));
	}

	private void drawToggles(GuiGraphicsExtractor g, int x, int y, int w, String off, String on, boolean value, Consumer<Boolean> set, int mx, int my) {
		int bw = (w - 2) / 2;
		toggle(g, x, y, bw, off, !value, () -> set.accept(false), mx, my);
		toggle(g, x + bw + 2, y, bw, on, value, () -> set.accept(true), mx, my);
	}

	private void toggle(GuiGraphicsExtractor g, int x, int y, int w, String label, boolean on, Runnable action, int mx, int my) {
		boolean over = mx >= x && my >= y && mx < x + w && my < y + 14;
		Theme.button(g, x, y, w, 14, over, on);
		g.text(font, label, x + (w - font.width(label)) / 2, y + 3, on ? Theme.YELLOW : Theme.WHITE, true);
		hits.add(new Hit(x, y, w, 14, () -> {
			action.run();
			refresh();
		}));
	}

	private void drawTiers(GuiGraphicsExtractor g, int x, int y, int w, int mx, int my) {
		g.text(font, "Up to", x, y + 4, Theme.GRAY, false);
		int max = picked == null || picked.tiers() == null ? 0 : picked.tiers().length;
		int bx = x + 50, bw = w - 50, arrow = 16;
		String label = max == 0 ? "§8Pick a collection" : tier == 0 ? "§fEvery tier §8(" + roman(max) + ")" : String.format(Locale.ROOT, "§fTier %s §8· §e%,d", roman(tier), tierAmount());
		Theme.field(g, bx + arrow + 2, y, bw - 2 * (arrow + 2), Theme.FIELD_H);
		Component text = RawText.fromLegacy(label, '§');
		g.text(font, text, bx + (bw - font.width(text)) / 2, y + 5, Theme.WHITE, false);
		if (max == 0) return;
		toggle(g, bx, y + 1, arrow, "◀", false, () -> tier = Math.floorMod(tier - 1, max + 1), mx, my);
		toggle(g, bx + bw - arrow, y + 1, arrow, "▶", false, () -> tier = Math.floorMod(tier + 1, max + 1), mx, my);
	}

	private static String roman(int n) {
		String[] r = {"M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I"};
		int[] v = {1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1};
		StringBuilder out = new StringBuilder();
		for (int i = 0; i < v.length; i++)
			for (; n >= v[i]; n -= v[i]) out.append(r[i]);
		return out.toString();
	}

	private static ItemStack mobIcon(boolean bestiary) {
		return new ItemStack(bestiary ? Items.WRITABLE_BOOK : Items.IRON_SWORD);
	}

	private void drawNoteHelp(GuiGraphicsExtractor g, int x, int y, int w) {
		String[] lines = {"§7A free objective, ticked by hand.", "", "§7Tip: in §fItems§7 or §fKills§7 the", "§7quest follows your progress and", "§7completes itself."};
		for (String line : lines) {
			g.text(font, RawText.fromLegacy(line, '§'), x, y, Theme.WHITE, false);
			y += 10;
		}
	}

	private void drawPicks(GuiGraphicsExtractor g, int x, int top, int w, int bottom, int mx, int my) {
		Theme.inset(g, x, top, w, bottom - top);
		int ix = x + 5, iw = w - 10, it = top + 5, ib = bottom - 5;
		if (results.isEmpty()) {
			String msg = mode == Mode.ITEMS && !collection && search.getValue().isBlank() ? "Type an item name"
					: mode == Mode.KILLS && !bestiary && !search.getValue().isBlank() ? "Counts mobs named \"" + search.getValue().strip() + "\"" : "Nothing found";
			g.text(font, msg, ix + 2, it + 2, Theme.GRAY, false);
			return;
		}
		int visible = Math.max(1, (ib - it) / PICK_H);
		pickScroll = Math.clamp(pickScroll, 0, Math.max(0, results.size() - visible));
		g.enableScissor(ix, it, ix + iw, ib);
		int y = it;
		for (int i = pickScroll; i < results.size() && y < ib; i++, y += PICK_H) {
			Pick p = results.get(i);
			boolean over = mx >= ix && my >= y && mx < ix + iw && my < y + PICK_H && my < ib, sel = p.equals(picked);
			if (sel) g.fill(ix, y, ix + iw, y + PICK_H, 0x60C99A2E);
			else if (over) g.fill(ix, y, ix + iw, y + PICK_H, Theme.HIGHLIGHT);
			ItemStack stack = p.id() == null ? mobIcon(bestiary) : SkyItems.stack(p.id());
			g.item(stack, ix + 1, y + 1);
			if (over && mx < ix + 17) hovered = stack;
			g.text(font, font.plainSubstrByWidth(p.name(), iw - 22), ix + 20, y + 5, sel ? Theme.YELLOW : Theme.WHITE, true);
			if (over) hits.add(new Hit(ix, y, iw, PICK_H, () -> {
				if (!p.equals(picked)) pick(p);
			}));
		}
		g.disableScissor();
	}

	private String preview() {
		if (mode == Mode.NOTE) return search.getValue().isBlank() ? null : search.getValue().strip();
		long n = amount.getValue().isBlank() ? 0 : Goals.amount(amount.getValue().strip());
		if (mode == Mode.KILLS) {
			String mob = mob();
			if (mob == null) return null;
			if (bestiary) return mob + " bestiary " + (n > 0 ? String.format(Locale.ROOT, "to %,d kills", n) : "through every tier");
			return n > 0 ? String.format(Locale.ROOT, "Kill %,d %s", n, mob) : null;
		}
		if (picked == null) return null;
		if (collecting()) return picked.name() + " collection " + (tier > 0 ? String.format(Locale.ROOT, "to tier %s (%,d)", roman(tier), tierAmount()) : "through every tier");
		return n > 0 ? String.format(Locale.ROOT, "Own %,d %s", n, picked.name()) : null;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (Mouse.left(event))
			for (Hit h : List.copyOf(hits))
				if (h.over(event.x(), event.y())) {
					h.action().run();
					return true;
				}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		int step = (int) -Math.signum(scrollY);
		if (x < split) scroll = Math.max(0, scroll + step);
		else pickScroll = Math.max(0, pickScroll + step * 3);
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.isConfirmation() && (search.isFocused() || amount.isFocused())) {
			if (mode != Mode.NOTE && picked == null && !results.isEmpty()) {
				pick(results.getFirst());
				if (!collecting()) setFocused(amount);
				return true;
			}
			add();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
