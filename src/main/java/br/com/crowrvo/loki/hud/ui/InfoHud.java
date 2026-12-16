package br.com.crowrvo.loki.hud.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.hud.HudConfig;
import br.com.crowrvo.loki.hud.domain.HudElement;
import br.com.crowrvo.loki.hud.infra.HudLayouts;
import br.com.crowrvo.loki.shared.skyblock.domain.Sidebar;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets.Section;
import br.com.crowrvo.loki.shared.skyblock.infra.WorldInfo;
import br.com.crowrvo.loki.shared.ui.Theme;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

public final class InfoHud {
	enum Panel {
		CHARACTER("Character"), JOURNAL("Journal"), SOCIAL("Social");

		final String title;

		Panel(String title) {
			this.title = title;
		}
	}

	private static final Map<Panel, List<String>> WIDGETS = Map.of(
			Panel.CHARACTER, List.of("Profile", "SB Level", "Bank", "Interest", "Stats", "Pet", "Skills", "Dungeons",
					"Essence", "Fairy Souls", "Gems", "Slayer", "Museum"),
			Panel.SOCIAL, List.of("Players", "Party", "Coop", "Guests", "Island", "Guild", "Friends"));

	private static final List<String> HIDDEN = List.of("Bestiary", "Collection");

	private static final int PAD = 7, LINE = 10, COLUMN_MAX = 170, COLUMN_GAP = 10, MARGIN = 4;
	private static final Set<Panel> open = EnumSet.noneOf(Panel.class);
	private static final List<Supplier<List<List<String>>>> quests = new ArrayList<>();
	private static final long REBUILD_MS = 250;

	private record Tracked(List<List<String>> groups, int width) {}

	private record Built(int maxH, Layout layout) {}

	private static final Map<Panel, Built> built = new EnumMap<>(Panel.class);
	private static Tracked tracked;
	private static long builtAt;

	public static void addQuests(Supplier<List<List<String>>> source) {
		quests.add(source);
	}

	static void toggle(Panel p) {
		if (!open.remove(p) && LokiClient.CONFIG.hud.panels) open.add(p);
	}

	static boolean isOpen(Panel p) {
		return open.contains(p) && LokiClient.CONFIG.hud.panels;
	}

	public static void register() {
		HudElementRegistry.attachElementAfter(VanillaHudElements.SCOREBOARD, Identifier.fromNamespaceAndPath("loki", "info"),
				(g, delta) -> render(g));
		HudElementRegistry.replaceElement(VanillaHudElements.SCOREBOARD, original -> (g, delta) -> {
			HudConfig c = LokiClient.CONFIG.hud;
			if (c.enabled && c.hideSidebar && (c.tracker || c.infoFrame) && WorldInfo.skyBlockSidebar()) return;
			original.extractRenderState(g, delta);
		});
	}

	private static void render(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		HudConfig c = LokiClient.CONFIG.hud;
		if (!c.enabled || mc.player == null) return;
		Font font = Theme.font();
		long now = System.currentTimeMillis();
		if (now - builtAt >= REBUILD_MS) {
			tracked = null;
			built.clear();
			builtAt = now;
		}
		boolean sky = WorldInfo.skyBlockSidebar();
		int top = MARGIN;
		int frameBottom = c.infoFrame && sky ? characterFrame(g, font, WorldInfo.sidebar()) : -1;
		if (frameBottom < 0) HudLayouts.forget(HudElement.CHARACTER);
		else if (frameBottom < g.guiHeight() / 3) top = frameBottom + 4;
		if (c.tracker && sky && !open.contains(Panel.JOURNAL)) tracker(g, font, tracked(font));
		else HudLayouts.forget(HudElement.QUESTS);
		if (!c.panels || open.isEmpty()) return;

		int left = MARGIN, right = g.guiWidth() - MARGIN, panelTop = top + Theme.NAMEPLATE_H / 2;
		int maxH = g.guiHeight() - 64 - MenuBar.lift() - panelTop;
		for (Panel p : List.of(Panel.CHARACTER, Panel.SOCIAL, Panel.JOURNAL)) {
			if (!open.contains(p)) continue;
			Built b = built.get(p);
			if (b == null || b.maxH() != maxH) built.put(p, b = new Built(maxH, layout(font, sections(p), maxH)));
			Layout layout = b.layout();
			int x = p == Panel.JOURNAL ? right - layout.width : left;
			drawPanel(g, font, p, layout, x, panelTop);
			if (p == Panel.JOURNAL) right = x - 4;
			else left = x + layout.width + 4;
		}
	}

	private static int characterFrame(GuiGraphicsExtractor g, Font font, Sidebar s) {
		boolean bar = MenuBar.lift() > 0;
		List<Component> lines = new ArrayList<>();
		if (!bar && !s.location().isEmpty()) lines.add(Component.literal(s.location()).withStyle(ChatFormatting.AQUA));
		String when = bar ? "" : (s.date() + "  " + s.time()).strip();
		if (!when.isEmpty()) lines.add(Component.literal(when).withStyle(ChatFormatting.GRAY));
		s.currencies().forEach((label, value) -> {
			if (bar && List.of("Purse", "Piggy", "Bits", "Gems", "Brass", "Copper", "Sowdust", "Motes").contains(label)) return;
			lines.add(Component.literal(label + " ").withStyle(ChatFormatting.GRAY).append(WorldInfo.text(value)));
		});
		if (lines.isEmpty()) return -1;
		int w = lines.stream().mapToInt(font::width).max().orElse(0) + 2 * PAD, h = lines.size() * LINE + 2 * PAD - 2;
		int[] at = HudPiece.begin(g, HudElement.CHARACTER, w, h);
		Theme.inset(g, at[0], at[1], w, h);
		int y = at[1] + PAD;
		for (Component line : lines) {
			g.text(font, line, at[0] + PAD, y, Theme.WHITE, true);
			y += LINE;
		}
		HudPiece.end(g);
		return at[1] + Math.round(h * HudLayouts.scale(HudElement.CHARACTER));
	}

	private static final String NO_QUESTS = "\u00a77No active quests \u00a78- \u00a7e/loki quest";

	private static List<List<String>> questGroups() {
		List<List<String>> out = new ArrayList<>(WorldInfo.sidebar().groups());
		for (Supplier<List<List<String>>> s : quests) out.addAll(s.get());
		if (out.isEmpty()) out.add(List.of(NO_QUESTS));
		return out;
	}

	private static Tracked tracked(Font font) {
		if (tracked == null) {
			List<List<String>> groups = questGroups();
			tracked = new Tracked(groups, Math.max(80, groups.stream().flatMap(List::stream).mapToInt(l -> font.width(WorldInfo.text(l))).max().orElse(0)) + 2 * PAD);
		}
		return tracked;
	}

	private static void tracker(GuiGraphicsExtractor g, Font font, Tracked t) {
		List<List<String>> groups = t.groups();
		if (groups.isEmpty()) {
			HudLayouts.forget(HudElement.QUESTS);
			return;
		}
		int lines = groups.stream().mapToInt(List::size).sum();
		int w = t.width();
		int h = lines * LINE + (groups.size() - 1) * 5 + 2 * PAD + 4;
		int[] at = HudPiece.begin(g, HudElement.QUESTS, w, h);
		int x = at[0], y = at[1];
		Theme.inset(g, x, y, w, h);
		title(g, font, "Quests", x, y, w);
		int ty = y + PAD + 4;
		for (int i = 0; i < groups.size(); i++) {
			if (i > 0) {
				g.fill(x + PAD, ty, x + w - PAD, ty + 1, 0x60C99A2E);
				ty += 5;
			}
			for (String line : groups.get(i)) {
				g.text(font, WorldInfo.text(line), x + PAD, ty, Theme.WHITE, true);
				ty += LINE;
			}
		}
		HudPiece.end(g);
	}

	private static List<Section> sections(Panel panel) {
		List<Section> out = new ArrayList<>();
		if (panel == Panel.JOURNAL) {
			for (List<String> group : WorldInfo.sidebar().groups()) {
				out.add(new Section(TabWidgets.strip(group.getFirst()), "", group.subList(1, group.size())));
			}
		}
		for (Section s : WorldInfo.tab()) {
			if (HIDDEN.stream().anyMatch(h -> s.title().regionMatches(true, 0, h, 0, h.length()))) continue;
			if (panelOf(s.title()) == panel) out.add(s);
		}
		if (panel == Panel.JOURNAL) out.addAll(WorldInfo.footer());
		return out;
	}

	private static Panel panelOf(String title) {
		for (var e : WIDGETS.entrySet()) {
			for (String name : e.getValue()) {
				if (title.regionMatches(true, 0, name, 0, name.length())) return e.getKey();
			}
		}
		return Panel.JOURNAL;
	}

	private record Row(FormattedCharSequence text, int indent) {}

	private record Layout(List<List<Row>> columns, int columnW, int width, int height) {}

	private static Layout layout(Font font, List<Section> sections, int maxH) {
		int natural = 60;
		for (Section s : sections) {
			natural = Math.max(natural, font.width(s.title()));
			for (String l : s.lines()) natural = Math.max(natural, font.width(WorldInfo.text(l)) + 4);
		}
		int colW = Math.min(COLUMN_MAX, natural), rowsMax = Math.max(4, (maxH - 2 * PAD) / LINE);
		List<List<Row>> columns = new ArrayList<>();
		List<Row> column = new ArrayList<>();
		if (sections.isEmpty()) column.add(new Row(Component.literal("Nothing here yet").withStyle(ChatFormatting.DARK_GRAY).getVisualOrderText(), 0));
		for (Section s : sections) {
			List<Row> rows = new ArrayList<>();
			rows.add(new Row(Component.literal(s.title()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD).getVisualOrderText(), 0));
			for (String l : s.lines()) {
				for (FormattedCharSequence part : font.split(WorldInfo.text(l), colW - 4)) rows.add(new Row(part, 4));
			}
			int needed = rows.size() + (column.isEmpty() ? 0 : 1);
			if (!column.isEmpty() && column.size() + needed > rowsMax) {
				columns.add(column);
				column = new ArrayList<>();
			} else if (!column.isEmpty()) {
				column.add(null);
			}
			column.addAll(rows);
		}
		columns.add(column);
		int tallest = columns.stream().mapToInt(List::size).max().orElse(1);
		int width = columns.size() * colW + (columns.size() - 1) * COLUMN_GAP + 2 * PAD;
		return new Layout(columns, colW, width, Math.min(tallest, rowsMax) * LINE + 2 * PAD + 4);
	}

	private static void drawPanel(GuiGraphicsExtractor g, Font font, Panel p, Layout layout, int x, int y) {
		Theme.inset(g, x, y, layout.width, layout.height);
		String key = MenuBar.keyName(MenuButton.valueOf(p.name()));
		title(g, font, key.isEmpty() ? p.title : p.title + "  [" + key + "]", x, y, layout.width);
		int cx = x + PAD;
		for (List<Row> column : layout.columns) {
			int ty = y + PAD + 4;
			for (Row row : column) {
				if (row != null) g.text(font, row.text, cx + row.indent, ty, Theme.WHITE, true);
				ty += LINE;
				if (ty > y + layout.height - PAD - LINE + 1) break;
			}
			cx += layout.columnW + COLUMN_GAP;
		}
	}

	public static void title(GuiGraphicsExtractor g, Font font, String text, int x, int y, int w) {
		Component label = Theme.title(Component.literal(text).withStyle(ChatFormatting.GOLD));
		int tw = font.width(label) + 16, tx = x + (w - tw) / 2, ty = y - Theme.NAMEPLATE_H / 2;
		Theme.nameplate(g, tx, ty, tw, 1f);
		g.text(font, label, tx + 8, ty + 4, Theme.WHITE, true);
	}

	private InfoHud() {}
}
