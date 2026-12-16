package br.com.crowrvo.loki.shared.config.gui;

import br.com.crowrvo.loki.shared.ui.Mouse;
import br.com.crowrvo.loki.LokiConfig;
import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.shared.config.Category;
import br.com.crowrvo.loki.shared.ui.Theme;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class ConfigScreen extends Screen {
	private static final int SIDEBAR_W = 108;
	private static final int TITLE_Y = Theme.PANEL_BORDER;
	private static final int HEADER_H = TITLE_Y + Theme.FIELD_H + 4;
	private static final int SEARCH_W = 150;
	private static final int CATEGORY_H = 18;
	private static final int FRAME = 10;

	private record Page(String name, String desc, String group, Field field) {}

	private record Entry(String group, int page) {}

	private static final Set<String> openGroups = new HashSet<>();

	private final Screen parent;
	private final LokiConfig config;
	private final LokiConfig defaults = new LokiConfig();
	private final List<Page> pages = new ArrayList<>();
	private final Map<String, Boolean> expandedChoice = new HashMap<>();
	private final Map<String, Boolean> expandedNow = new HashMap<>();

	private int page;
	private List<Row> rows = List.of();
	private int scroll, contentHeight, sideScroll, sideHeight;
	private int x0, y0, x1, y1;

	private EditBox search;
	private EditBox editor;
	private Rows.Text editing;
	private Row dragging;
	private String focusAfterRebuild;
	private String status;
	private long statusUntil, resetArmedUntil;

	public ConfigScreen(Screen parent) {
		super(Minecraft.getInstance(), Theme.font(), Component.literal("LOKI"));
		this.parent = parent;
		this.config = LokiClient.CONFIG;
		for (Field f : LokiConfig.class.getFields()) {
			Category c = f.getAnnotation(Category.class);
			if (c != null) pages.add(new Page(c.name(), c.desc(), c.group(), f));
		}
	}

	@Override
	protected void init() {
		int w = Math.min(width - 20, 560);
		int h = height - 20;
		x0 = (width - w) / 2;
		y0 = (height - h) / 2;
		x1 = x0 + w;
		y1 = y0 + h;

		String query = search != null ? search.getValue() : "";
		search = new EditBox(font, contentRight() + 8 - SEARCH_W + 6, y0 + TITLE_Y + 5, SEARCH_W - 12, 10, Component.literal("Search"));
		search.setBordered(false);
		search.setHint(Component.literal("Search...").withStyle(ChatFormatting.DARK_GRAY));
		search.setValue(query);
		search.setResponder(q -> {
			scroll = 0;
			rebuild();
		});
		addRenderableWidget(search);

		editor = new EditBox(font, 0, 0, 100, 12, Component.literal("Value"));
		editor.setMaxLength(2048);
		editor.setBordered(false);
		editor.setVisible(false);
		addRenderableWidget(editor);
		editing = null;
		rebuild();
	}

	private int contentX() {
		return x0 + FRAME + SIDEBAR_W + 12;
	}

	private int contentTop() {
		return y0 + HEADER_H + 6;
	}

	private int contentBottom() {
		return y1 - Theme.PANEL_BORDER - 6;
	}

	private int viewTop() {
		return contentTop() + (searching() ? 0 : 12);
	}

	private String query() {
		return search == null ? "" : search.getValue().trim().toLowerCase(Locale.ROOT);
	}

	private boolean searching() {
		return !query().isEmpty();
	}

	void rebuild() {
		stopEdit();
		expandedNow.clear();
		List<Row> all = new ArrayList<>();
		RowBuilder builder = new RowBuilder(all, this);
		if (searching()) {
			for (Page p : pages) builder.object(value(p, config), value(p, defaults), 0, p.field.getName(), p.name, null);
			String q = query();
			rows = all.stream().filter(r -> matchesWithParents(r, q)).toList();
			rows.forEach(r -> r.showCrumb = true);
		} else {
			Page p = pages.get(page);
			builder.object(value(p, config), value(p, defaults), 0, p.field.getName(), p.name, null);
			rows = all;
		}
		layout();
		if (focusAfterRebuild != null) {
			for (Row r : rows) if (r instanceof Rows.Text t && focusAfterRebuild.equals(t.key)) startEdit(t);
			focusAfterRebuild = null;
		}
	}

	private static boolean matchesWithParents(Row row, String query) {
		for (Row r = row; r != null; r = r.parent) if (r.matches(query)) return true;
		return false;
	}

	private void layout() {
		int y = 0;
		int w = contentRight() - contentX() - 4;
		for (Row r : rows) {
			r.layout(font, contentX(), w);
			r.top = y;
			y += r.height;
		}
		contentHeight = y + 12;
		clampScroll();
	}

	private void clampScroll() {
		scroll = Math.clamp(scroll, 0, Math.max(0, contentHeight - (contentBottom() - viewTop())));
	}

	private static Object value(Page p, LokiConfig cfg) {
		try {
			return p.field.get(cfg);
		} catch (IllegalAccessException e) {
			throw new IllegalStateException(e);
		}
	}

	boolean expanded(String key, boolean byDefault) {
		boolean open = searching() || expandedChoice.getOrDefault(key, byDefault);
		expandedNow.put(key, open);
		return open;
	}

	void setExpanded(String key, boolean open) {
		expandedChoice.put(key, open);
	}

	boolean isExpanded(Rows.Header header) {
		return expandedNow.getOrDefault(header.key, false);
	}

	void toggle(Rows.Header header) {
		setExpanded(header.key, !isExpanded(header));
		rebuild();
	}

	void focusAfterRebuild(String key) {
		focusAfterRebuild = key;
	}

	void changed(boolean structure) {
		if (structure) rebuild();
		else layout();
	}

	boolean isEditing(Rows.Text row) {
		return editing == row;
	}

	void startEdit(Rows.Text row) {
		stopEdit();
		editing = row;
		editor.setValue(String.valueOf(row.ref.get()));
		editor.setResponder(v -> row.ref.set(v));
		editor.moveCursorToEnd(false);
		editor.setVisible(true);
		setFocused(editor);
	}

	private void stopEdit() {
		if (editor == null) return;
		editing = null;
		editor.setResponder(v -> {});
		editor.setVisible(false);
		if (getFocused() == editor) setFocused(null);
	}

	void startDrag(Row row) {
		dragging = row;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		Theme.panel(g, x0, y0, x1 - x0, y1 - y0);
		int ty = y0 + TITLE_Y + 5;
		int subX = Theme.logo(g, x0 + FRAME + 2, y0 + TITLE_Y) + 8;
		String subtitle = "Lots Of Kinda-Irrelevant Improvements";
		if (subX + font.width(subtitle) < search.getX() - 10) g.text(font, subtitle, subX, ty, Theme.GRAY, true);
		Theme.field(g, search.getX() - 6, y0 + TITLE_Y, search.getWidth() + 12, Theme.FIELD_H);

		drawSidebar(g, mouseX, mouseY);
		drawRows(g, mouseX, mouseY);
		placeEditor();
		super.extractRenderState(g, mouseX, mouseY, a);
	}

	private static final int RESET_W = 62;

	private int resetX() {
		return contentRight() - RESET_W - 2;
	}

	private int sideBottom() {
		return sidebarButtonY(0) - 4;
	}

	private List<Entry> entries() {
		if (openGroups.isEmpty()) openGroups.add(pages.get(page).group);
		List<Entry> out = new ArrayList<>();
		List<String> groups = new ArrayList<>();
		for (Page p : pages) if (!groups.contains(p.group)) groups.add(p.group);
		for (String group : groups) {
			out.add(new Entry(group, -1));
			if (!openGroups.contains(group)) continue;
			for (int i = 0; i < pages.size(); i++) if (pages.get(i).group.equals(group)) out.add(new Entry(group, i));
		}
		return out;
	}

	private void clampSide() {
		sideScroll = Math.clamp(sideScroll, 0, Math.max(0, sideHeight - (sideBottom() - contentTop())));
	}

	private int sidebarButtonY(int i) {
		return contentBottom() - (2 - i) * CATEGORY_H + 2;
	}

	private void flash(String text) {
		status = text;
		statusUntil = System.currentTimeMillis() + 3000;
	}

	private void resetPage() {
		if (System.currentTimeMillis() >= resetArmedUntil) {
			resetArmedUntil = System.currentTimeMillis() + 3000;
			return;
		}
		resetArmedUntil = 0;
		config.reset(pages.get(page).field);
		rebuild();
		flash(pages.get(page).name + " is back to the defaults");
	}

	private int contentRight() {
		return x1 - FRAME - 10;
	}

	private void drawSidebar(GuiGraphicsExtractor g, int mx, int my) {
		Theme.inset(g, x0 + FRAME, contentTop() - 6, SIDEBAR_W, contentBottom() + 6 - (contentTop() - 6));
		List<Entry> entries = entries();
		int top = contentTop() + 1, bottom = sideBottom(), bx = x0 + FRAME + 6, bw = SIDEBAR_W - 12;
		sideHeight = entries.size() * CATEGORY_H;
		clampSide();
		boolean mouseIn = my >= top && my < bottom;
		g.enableScissor(x0 + FRAME, top - 1, x0 + FRAME + SIDEBAR_W, bottom);
		int y = top - sideScroll;
		for (Entry e : entries) {
			if (y + CATEGORY_H > top - CATEGORY_H && y < bottom) {
				boolean hover = mouseIn && Row.inside(mx, my, bx, y, bw, CATEGORY_H - 2);
				if (e.page < 0) {
					boolean open = openGroups.contains(e.group);
					boolean holds = !searching() && pages.get(page).group.equals(e.group);
					if (hover) g.fill(bx, y, bx + bw, y + CATEGORY_H - 2, Theme.HIGHLIGHT);
					g.text(font, open ? "▾" : "▸", bx + 2, y + 4, Theme.GOLD, true);
					g.text(font, Theme.title(Component.literal(e.group)), bx + 12, y + 4, holds ? Theme.YELLOW : Theme.GOLD, true);
					g.fill(bx + 12, y + CATEGORY_H - 3, bx + bw, y + CATEGORY_H - 2, 0x40C99A2E);
				} else {
					boolean current = e.page == page && !searching();
					int ix = bx + 6, iw = bw - 6;
					Theme.button(g, ix, y, iw, CATEGORY_H - 2, hover, current);
					if (current) Theme.gem(g, ix + 5, y + 4, Theme.EMERALD);
					String name = font.plainSubstrByWidth(pages.get(e.page).name, iw - (current ? 18 : 8));
					g.text(font, Theme.title(Component.literal(name)), ix + (current ? 16 : 6), y + 4, current ? Theme.YELLOW : Theme.WHITE, true);
				}
			}
			y += CATEGORY_H;
		}
		g.disableScissor();
		int view = bottom - top;
		if (sideHeight > view) {
			int barH = Math.max(12, view * view / sideHeight);
			int barY = top + (int) ((long) (view - barH) * sideScroll / (sideHeight - view));
			g.fill(x0 + FRAME + SIDEBAR_W - 4, barY, x0 + FRAME + SIDEBAR_W - 2, barY + barH, Theme.GOLD_FILL);
		}
		for (int i = 0; i < 2; i++) {
			int by = sidebarButtonY(i);
			boolean hover = Row.inside(mx, my, bx, by, bw, CATEGORY_H - 2);
			Theme.button(g, bx, by, bw, CATEGORY_H - 2, hover, false);
			String label = i == 0 ? "Export to clipboard" : "Import from clipboard";
			label = font.plainSubstrByWidth(label, SIDEBAR_W - 18);
			g.text(font, label, x0 + FRAME + (SIDEBAR_W - font.width(label)) / 2, by + 4, hover ? Theme.YELLOW : Theme.GRAY, true);
		}
	}

	private void drawRows(GuiGraphicsExtractor g, int mx, int my) {
		int top = contentTop(), bottom = contentBottom();
		Theme.inset(g, contentX() - 8, top - 6, contentRight() + 8 - (contentX() - 8), bottom + 6 - (top - 6));
		if (!searching()) {
			Page p = pages.get(page);
			boolean flash = System.currentTimeMillis() < statusUntil;
			int rx = resetX();
			String line = flash ? status : p.desc;
			g.text(font, font.plainSubstrByWidth(line, rx - contentX() - 8), contentX() + 4, top, flash ? Theme.YELLOW : Theme.GRAY, false);
			boolean armed = System.currentTimeMillis() < resetArmedUntil, hover = Row.inside(mx, my, rx, top - 3, RESET_W, 13);
			Theme.button(g, rx, top - 3, RESET_W, 13, hover, armed);
			String label = armed ? "Sure?" : "Reset page";
			g.text(font, label, rx + (RESET_W - font.width(label)) / 2 + 1, top, armed ? Theme.RED : hover ? Theme.YELLOW : Theme.WHITE, true);
		}
		int viewTop = viewTop();
		g.enableScissor(contentX(), viewTop, contentRight(), bottom);
		boolean mouseIn = my >= viewTop && my < bottom;
		for (Row r : rows) {
			r.y = viewTop + r.top - scroll;
			if (r.y + r.height < viewTop || r.y > bottom) continue;
			r.render(this, g, font, mouseIn ? mx : -1, mouseIn ? my : -1);
			g.fill(r.x + r.indent(), r.y + r.height - 1, r.x + r.width, r.y + r.height, 0x28C99A2E);
		}
		if (rows.isEmpty()) g.text(font, "Nothing found.", contentX() + 4, viewTop + 4, Theme.GRAY, false);
		g.disableScissor();

		int view = bottom - viewTop;
		if (contentHeight > view) {
			int barH = Math.max(16, view * view / contentHeight);
			int barY = viewTop + (int) ((long) (view - barH) * scroll / (contentHeight - view));
			g.fill(contentRight() + 2, barY, contentRight() + 4, barY + barH, Theme.GOLD_FILL);
		}
	}

	private void placeEditor() {
		if (editing == null) return;
		int sy = editing.controlY();
		boolean visible = sy >= viewTop() && sy + Theme.FIELD_H <= contentBottom();
		editor.setVisible(visible);
		editor.setX(editing.controlX() + 6);
		editor.setY(sy + 5);
		editor.setWidth(editing.boxW() - 12);
	}

	private Row rowAt(double mx, double my) {
		if (mx < contentX() || mx >= contentRight() || my < viewTop() || my >= contentBottom()) return null;
		for (Row r : rows) {
			r.y = viewTop() + r.top - scroll;
			if (my >= r.y && my < r.y + r.height) return r;
		}
		return null;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x(), my = event.y();
		if (search.isMouseOver(mx, my) || (editor.isVisible() && editor.isMouseOver(mx, my))) {
			return super.mouseClicked(event, doubleClick);
		}
		stopEdit();
		setFocused(null);

		if (!searching() && Row.inside(mx, my, resetX(), contentTop() - 3, RESET_W, 13)) {
			resetPage();
			return true;
		}
		for (int i = 0; i < 2; i++) {
			if (!Row.inside(mx, my, x0 + FRAME + 6, sidebarButtonY(i), SIDEBAR_W - 12, CATEGORY_H - 2)) continue;
			if (i == 0) {
				minecraft.keyboardHandler.setClipboard(config.export());
				flash("Config copied to the clipboard");
			} else if (config.importFrom(minecraft.keyboardHandler.getClipboard())) {
				rebuild();
				flash("Config imported from the clipboard");
			} else flash("The clipboard has no LOKI config");
			return true;
		}
		if (mx >= x0 + FRAME && mx < x0 + FRAME + SIDEBAR_W && my >= contentTop() && my < sideBottom()) {
			List<Entry> entries = entries();
			int i = (int) (my - contentTop() - 1 + sideScroll) / CATEGORY_H;
			if (i >= 0 && i < entries.size()) {
				Entry e = entries.get(i);
				if (e.page < 0) {
					if (!openGroups.remove(e.group)) openGroups.add(e.group);
					clampSide();
					return true;
				}
				page = e.page;
				scroll = 0;
				search.setValue("");
				rebuild();
				return true;
			}
		}
		Row r = rowAt(mx, my);
		if (r != null && r.click(this, mx, my, Mouse.right(event) ? 1 : Mouse.left(event) ? 0 : event.button())) return true;
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (dragging != null) {
			dragging.drag(this, event.x());
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		dragging = null;
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		if (x >= x0 + FRAME && x < x0 + FRAME + SIDEBAR_W) {
			sideScroll -= (int) (scrollY * CATEGORY_H);
			clampSide();
			return true;
		}
		scroll -= (int) (scrollY * 24);
		clampScroll();
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (editing != null && (event.isConfirmation() || event.isEscape())) {
			stopEdit();
			layout();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void tick() {
		if (font == Theme.font()) return;
		ConfigScreen again = new ConfigScreen(parent);
		again.page = page;
		again.scroll = scroll;
		minecraft.gui.setScreen(again);
	}

	@Override
	public void removed() {
		config.save();
		LokiClient.applyConfig();
	}

	@Override
	public void onClose() {
		minecraft.gui.setScreen(parent);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
