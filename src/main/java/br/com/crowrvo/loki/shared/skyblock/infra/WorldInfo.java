package br.com.crowrvo.loki.shared.skyblock.infra;

import br.com.crowrvo.loki.shared.skyblock.domain.Islands;
import br.com.crowrvo.loki.shared.skyblock.domain.Sidebar;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets.Section;
import br.com.crowrvo.loki.shared.skyblock.mixin.PlayerTabOverlayAccessor;
import br.com.crowrvo.loki.shared.text.RawText;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public final class WorldInfo {
	public record Reading(String area, boolean moved, List<String> tab, List<String> footer, List<String> sidebar) {}

	private static final List<Consumer<Reading>> LISTENERS = new CopyOnWriteArrayList<>();
	private static final long REFRESH_MS = 250, NOTIFY_MS = 1_000;
	private static final Comparator<PlayerScoreEntry> SIDEBAR_ORDER = Comparator.comparing(PlayerScoreEntry::value).reversed()
			.thenComparing(PlayerScoreEntry::owner, String.CASE_INSENSITIVE_ORDER);

	private static long readAt, notifiedAt;
	private static Map<Component, String> tabText = new IdentityHashMap<>();
	private static Component footComponent;
	private static List<String> tabLines = List.of(), footLines = List.of(), sideLines = List.of();
	private static String lastArea = "";
	private static final Logger LOG = LoggerFactory.getLogger("loki");
	private static List<Section> tab = List.of(), footer = List.of();
	private static Sidebar sidebar = Sidebar.EMPTY;
	private static final Map<String, Component> TEXT = new HashMap<>();

	public static List<Section> tab() {
		refresh();
		return tab;
	}

	public static List<Section> footer() {
		refresh();
		return footer;
	}

	public static String area() {
		refresh();
		return TabWidgets.area(tab);
	}

	public static Sidebar sidebar() {
		refresh();
		return sidebar;
	}

	public static boolean inDungeon() {
		return Islands.dungeon(area(), sidebar().location());
	}

	public static boolean skyBlockSidebar() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) return false;
		Objective sidebar = mc.level.getScoreboard().getDisplayObjective(DisplaySlot.SIDEBAR);
		return sidebar != null && ChatFormatting.stripFormatting(sidebar.getDisplayName().getString()).contains("SKYBLOCK");
	}

	public static Component text(String legacy) {
		if (TEXT.size() > 1000) TEXT.clear();
		return TEXT.computeIfAbsent(legacy, l -> RawText.fromLegacy(l, '§'));
	}

	private static void refresh() {
		long now = System.currentTimeMillis();
		if (now - readAt < REFRESH_MS) return;
		readAt = now;
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null) {
			tab = footer = List.of();
			sidebar = Sidebar.EMPTY;
			tabLines = footLines = sideLines = List.of();
			tabText = new IdentityHashMap<>();
			footComponent = null;
			return;
		}
		var overlay = (PlayerTabOverlayAccessor) mc.gui.hud.getTabList();
		List<String> lines = new ArrayList<>();
		Map<Component, String> seen = new IdentityHashMap<>();
		for (PlayerInfo info : overlay.loki$playerInfos()) {
			Component name = info.getTabListDisplayName();
			if (name == null) continue;
			String text = tabText.get(name);
			if (text == null) text = RawText.toLegacy(name);
			seen.put(name, text);
			lines.add(text);
		}
		tabText = seen;
		Component foot = overlay.loki$footer();
		List<String> foots = foot == footComponent ? footLines : foot == null ? List.of() : splitLines(foot);
		footComponent = foot;
		List<String> sides = sidebarLines(mc.level.getScoreboard());
		boolean changed = !lines.equals(tabLines) || !foots.equals(footLines) || !sides.equals(sideLines);
		if (!changed && now - notifiedAt < NOTIFY_MS) return;
		notifiedAt = now;
		if (changed) {
			tabLines = lines;
			footLines = foots;
			sideLines = sides;
			tab = TabWidgets.parse(lines);
			footer = TabWidgets.parse(foots);
			sidebar = Sidebar.parse(sides);
		}
		String area = TabWidgets.area(tab);
		boolean moved = !area.equals(lastArea);
		if (moved) {
			LOG.info("Area: '{}' (tab widgets: {})", area, tab.stream().map(Section::title).toList());
			lastArea = area;
		}
		Reading reading = new Reading(area, moved, tabLines, footLines, sideLines);
		LISTENERS.forEach(l -> l.accept(reading));
	}

	public static void listen(Consumer<Reading> listener) {
		LISTENERS.add(listener);
	}

	private static List<String> sidebarLines(Scoreboard scoreboard) {
		Objective objective = scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR);
		if (objective == null) return List.of();
		return scoreboard.listPlayerScores(objective).stream()
				.filter(e -> !e.isHidden())
				.sorted(SIDEBAR_ORDER)
				.limit(15)
				.map(e -> RawText.toLegacy(PlayerTeam.formatNameForTeam(scoreboard.getPlayersTeam(e.owner()), e.ownerName())))
				.map(l -> l.codePoints().filter(c -> c < 0x10000).collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append).toString())
				.toList();
	}

	private static List<String> splitLines(Component component) {
		List<String> lines = new ArrayList<>();
		MutableComponent[] line = {Component.empty()};
		component.visitUnbounded((style, text) -> {
			String[] parts = text.split("\n", -1);
			for (int i = 0; i < parts.length; i++) {
				if (i > 0) {
					lines.add(RawText.toLegacy(line[0]));
					line[0] = Component.empty();
				}
				if (!parts[i].isEmpty()) line[0].append(Component.literal(parts[i]).withStyle(style));
			}
			return Optional.empty();
		}, Style.EMPTY);
		lines.add(RawText.toLegacy(line[0]));
		return lines;
	}

	private WorldInfo() {}
}
