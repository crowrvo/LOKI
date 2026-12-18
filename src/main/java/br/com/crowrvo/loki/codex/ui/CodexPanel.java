package br.com.crowrvo.loki.codex.ui;

import br.com.crowrvo.loki.shared.ui.Mouse;
import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.chronicle.domain.Chronicle;
import br.com.crowrvo.loki.chronicle.infra.ChronicleTracker;
import br.com.crowrvo.loki.chronicle.infra.JournalLog;
import br.com.crowrvo.loki.chronicle.ui.ChronicleBoard;
import br.com.crowrvo.loki.codex.domain.Codex.Kind;
import br.com.crowrvo.loki.codex.domain.Codex;
import br.com.crowrvo.loki.codex.domain.NeuData.Item;
import br.com.crowrvo.loki.codex.domain.NeuData.Recipe;
import br.com.crowrvo.loki.codex.domain.NeuData.Stack;
import br.com.crowrvo.loki.codex.domain.NeuData.Type;
import br.com.crowrvo.loki.codex.domain.NeuData;
import br.com.crowrvo.loki.codex.domain.PetLeveling;
import br.com.crowrvo.loki.codex.domain.PetStats;
import br.com.crowrvo.loki.codex.infra.NeuRepo;
import br.com.crowrvo.loki.codex.infra.SkyItems;
import br.com.crowrvo.loki.codex.infra.WikiRepo;
import br.com.crowrvo.loki.inventory.ui.RarityBackground;
import br.com.crowrvo.loki.shared.skyblock.domain.Rarity;
import br.com.crowrvo.loki.commands.ui.HypixelCommands;
import br.com.crowrvo.loki.quests.ui.ChapterQuests;
import br.com.crowrvo.loki.prices.domain.Prices;
import br.com.crowrvo.loki.prices.infra.PriceRepo;
import br.com.crowrvo.loki.shared.skyblock.ui.MenuRedesigns;
import br.com.crowrvo.loki.shared.skyblock.infra.Menus;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.shared.ui.Theme;
import br.com.crowrvo.loki.shared.ui.mixin.ContainerScreenAccessor;
import br.com.crowrvo.loki.shared.ui.Toasts;
import br.com.crowrvo.loki.waypoints.ui.NpcBeacon;
import br.com.crowrvo.loki.stash.infra.StashTracker;
import br.com.crowrvo.loki.stash.infra.Plans;
import br.com.crowrvo.loki.stash.domain.Stash;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.HashSet;
import java.util.Set;
import java.util.Locale;
import java.util.Map;
import java.util.HashMap;
import java.util.StringJoiner;

public final class CodexPanel {
	private static final int TAB = 20, CELL = 20;
	private static final String[] PET_COLORS = {"§f", "§a", "§9", "§5", "§6", "§d"};
	private static final int GAP = 6, PAD = 12, MAX_W = 220, MIN_LIST_W = 96, MIN_RECIPE_W = 150, BUTTON_H = 16;
	private static final int HANDLE_W = 14, HANDLE_H = 72;
	private static final int LIST_TABS = 34;
	private static final String[] KIND_ICONS = {"menu_skyblock_menu", "menu_slayer", "menu_wardrobe", "menu_equipment", "menu_skills", "menu_pets", "codex_npc", "menu_storage"};
	private static final String[] KIND_NAMES = {"All", "Weapons", "Armor", "Accessories", "Tools", "Pets", "NPCs", "Other"};
	private static final int[] CODES = {0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
			0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF};

	private static KeyMapping recipeKey, usesKey, favoriteKey, pinKey;
	private static boolean favorites;
	private static Recipe shownRecipe;

	private record Focus(String id, boolean uses, Type tab, int index) {
		Focus with(Type tab, int index) {
			return new Focus(id, uses, tab, index);
		}
	}

	private static String query = "";
	private static Kind kind = Kind.ALL;
	private static int page;
	private static Focus focus;
	private static final Map<String, Boolean> FOLDS = new HashMap<>();
	private static final Deque<Focus> history = new ArrayDeque<>();
	private static int petLevel = 100;
	private static int boardTab;
	private static boolean wikiTab;
	private static boolean opening;
	private static final int PIN_LINES = 6;

	private static View view;

	public static void register() {
		if (!LokiClient.CONFIG.inventory.codex && !ChronicleTracker.enabled()) return;
		recipeKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.loki.codex_recipe", InputConstants.Type.KEYBOARD, InputConstants.KEY_R, LokiClient.KEYS));
		usesKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.loki.codex_uses", InputConstants.Type.KEYBOARD, InputConstants.KEY_U, LokiClient.KEYS));
		favoriteKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.loki.codex_favorite", InputConstants.Type.KEYBOARD, InputConstants.KEY_A, LokiClient.KEYS));
		pinKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.loki.codex_pin", InputConstants.Type.KEYBOARD, InputConstants.KEY_P, LokiClient.KEYS));
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (!(screen instanceof AbstractContainerScreen<?> container) || screen instanceof CreativeModeInventoryScreen) return;
			View v = new View(container);
			view = v;
			ScreenEvents.afterBackground(screen).register((s, g, mx, my, delta) -> {
				if (v.active()) v.render(g, mx, my);
				supercraft(g, container);
			});
			ScreenMouseEvents.allowMouseClick(screen).register((s, e) -> !v.active() || v.click(e));
			ScreenMouseEvents.allowMouseScroll(screen).register((s, mx, my, hs, vs) -> !v.active() || v.scroll(mx, my, vs));
			ScreenKeyboardEvents.allowKeyPress(screen).register((s, e) -> !v.active() || v.key(e));
			ScreenKeyboardEvents.allowCharType(screen).register((s, e) -> !v.active() || !v.search.isFocused() || !v.search.charTyped(e));
			ScreenEvents.remove(screen).register(s -> { if (view == v) view = null; });
		});
	}

	private record Hit(int x, int y, int w, int h, Runnable left, Runnable right, String item) {
		boolean contains(double mx, double my) {
			return mx >= x && mx < x + w && my >= y && my < y + h;
		}
	}

	private record Box(int x, int y, int w, int h) {}

	private static final class View {
		final AbstractContainerScreen<?> screen;
		final EditBox search;
		final List<Hit> hits = new ArrayList<>();
		Box list, recipe, listHandle, recipeHandle;
		Codex results;
		String resultsQuery;
		Kind resultsKind;
		int resultsFavorites = -1;
		List<String> ids = List.of();
		int pages = 1;
		final boolean chronicle;
		int chronicleScroll;
		int obtainScroll, obtainMax, treeScroll, treeMax, pinsScroll, pinsMax, petScroll, petMax, levelScroll, levelMax;
		Box petBox, levelBox;
		Box treeBox;
		String treeFor;
		String obtainFor;
		boolean npcAbout;

		View(AbstractContainerScreen<?> screen) {
			this.screen = screen;
			search = new EditBox(Theme.font(), 0, 0, 100, 10, Component.literal("Search"));
			search.setBordered(false);
			search.setMaxLength(60);
			search.setTextColor(Theme.WHITE);
			search.setHint(Component.literal("Search…  #lore  @rarity").withColor(Theme.DARK_GRAY_ON_WOOD));
			search.setValue(query);
			chronicle = screen instanceof InventoryScreen && ChronicleTracker.enabled();
			if ((chronicle || Menus.title(screen).equals("Craft Item")) && !opening) {
				focus = null;
				history.clear();
			}
			opening = false;
			search.setResponder(s -> {
				query = s;
				page = 0;
			});
		}

		boolean active() {
			return (codex() || chronicle || StashTracker.enabled() && workbench()) && !MenuRedesigns.owns(screen);
		}

		private boolean workbench() {
			return !chronicle && (Menus.title(screen).equals("Craft Item") || Menus.title(screen).startsWith("Bazaar") || screen.getMenu().slots.stream().anyMatch(s -> !(s.container instanceof net.minecraft.world.entity.player.Inventory)
					&& !s.getItem().isEmpty() && NeuData.strip(RawText.toLegacy(s.getItem().getHoverName())).contains("Supercraft")));
		}

		private ContainerScreenAccessor acc() {
			return (ContainerScreenAccessor) screen;
		}

		private void layout(int sw, int sh) {
			int left = acc().loki$left(), right = left + acc().loki$width();
			var cfg = LokiClient.CONFIG.inventory;
			int hy = (sh - HANDLE_H) / 2;
			int lw = Math.min(MAX_W, sw - right - GAP - 4 - HANDLE_W);
			boolean listFits = codex() && lw >= MIN_LIST_W;
			list = listFits && !cfg.hideCodex ? new Box(sw - 4 - lw, 4, lw, sh - 8) : null;
			listHandle = !listFits ? null : new Box(list == null ? sw - 4 - HANDLE_W : list.x - HANDLE_W, hy, HANDLE_W, HANDLE_H);
			int rw = Math.min(MAX_W, left - GAP - 4 - HANDLE_W);
			boolean recipeFits = rw >= MIN_RECIPE_W;
			recipe = recipeFits && !cfg.hideChronicle ? new Box(4, 4, rw, sh - 8) : null;
			recipeHandle = !recipeFits ? null : new Box(recipe == null ? 4 : 4 + rw, hy, HANDLE_W, HANDLE_H);
		}

		String prompt;
		Runnable promptYes;
		final List<Hit> promptHits = new ArrayList<>();

		void ask(String question, Runnable yes) {
			prompt = question;
			promptYes = yes;
		}

		void closePrompt() {
			prompt = null;
			promptYes = null;
			promptHits.clear();
		}

		private void renderPrompt(GuiGraphicsExtractor g, Font font, int mx, int my) {
			g.nextStratum();
			g.fill(0, 0, g.guiWidth(), g.guiHeight(), 0x90000000);
			Component title = Theme.title(Component.literal(prompt));
			int bw = 66, w = Math.max(font.width(title) + 24, bw * 2 + 30), h = 52;
			int x = (g.guiWidth() - w) / 2, y = (g.guiHeight() - h) / 2;
			Theme.panel(g, x, y, w, h);
			g.centeredText(font, title, x + w / 2, y + 10, Theme.YELLOW);
			Runnable yes = promptYes;
			promptHits.clear();
			promptButton(g, font, x + w / 2 - bw - 4, y + h - 22, bw, "§aWarp", mx, my, () -> {
				closePrompt();
				yes.run();
			});
			promptButton(g, font, x + w / 2 + 4, y + h - 22, bw, "Cancel", mx, my, this::closePrompt);
		}

		private void promptButton(GuiGraphicsExtractor g, Font font, int x, int y, int w, String label, int mx, int my, Runnable action) {
			boolean hover = mx >= x && mx < x + w && my >= y && my < y + 14;
			Theme.button(g, x, y, w, 14, hover, false);
			g.centeredText(font, RawText.fromLegacy(label, '§'), x + w / 2, y + 3, Theme.WHITE);
			promptHits.add(new Hit(x, y, w, 14, action, null, null));
		}

		void render(GuiGraphicsExtractor g, int mouseX, int mouseY) {
			int mx = prompt == null ? mouseX : -10000, my = prompt == null ? mouseY : -10000;
			hits.clear();
			layout(g.guiWidth(), g.guiHeight());
			Font font = Theme.font();
			if (list != null) renderList(g, font, mx, my);
			if (recipe != null) renderRecipe(g, font, mx, my);
			String side = chronicle && focus == null ? "Chronicle" : "Recipes";
			handle(g, font, recipeHandle, recipe == null, true, side, mx, my, () -> {
				LokiClient.CONFIG.inventory.hideChronicle = recipe != null;
				LokiClient.CONFIG.save();
			});
			handle(g, font, listHandle, list == null, false, "Codex", mx, my, () -> {
				LokiClient.CONFIG.inventory.hideCodex = list != null;
				if (list != null) search.setFocused(false);
				LokiClient.CONFIG.save();
			});
			for (Hit h : hits) {
				if (h.item != null && h.contains(mx, my)) {
					g.fill(h.x, h.y, h.x + 16, h.y + 16, 0x50FFD24A);
					tooltip(g, font, h.item, mx, my);
				}
			}
			if (prompt != null) renderPrompt(g, font, mouseX, mouseY);
		}

		private void handle(GuiGraphicsExtractor g, Font font, Box b, boolean hidden, boolean leftSide, String name, int mx, int my, Runnable toggle) {
			if (b == null) return;
			boolean hover = inside(b, mx, my);
			if (Theme.saga()) Theme.handle(g, b.x, b.y, b.w, b.h, leftSide, hidden == leftSide, hover);
			else {
				Theme.button(g, b.x, b.y, b.w, b.h, hover, false);
				Theme.glyph(g, hidden == leftSide ? "codex_next" : "codex_prev", b.x + (b.w - 12) / 2, b.y + (b.h - 10) / 2, 12, 10);
			}
			hits.add(new Hit(b.x, b.y, b.w, b.h, toggle, null, null));
			if (hover) g.setTooltipForNextFrame(font, Component.literal((hidden ? "Show " : "Hide ") + name), mx, my);
		}

		private void renderList(GuiGraphicsExtractor g, Font font, int mx, int my) {
			Codex codex = NeuRepo.CODEX;
			int favs = favorites ? favorites().hashCode() : 0;
			if (codex != results || !query.equals(resultsQuery) || kind != resultsKind || favs != resultsFavorites) {
				results = codex;
				resultsQuery = query;
				resultsKind = kind;
				resultsFavorites = favs;
				ids = favorites ? codex.search(query, Kind.ALL, Set.copyOf(favorites())) : codex.search(query, kind);
			}
			Box b = list;
			Theme.panel(g, b.x, b.y, b.w, b.h, opacity());
			int ix = b.x + PAD, iw = b.w - 2 * PAD;

			Kind[] kinds = Kind.values();
			int tabCount = kinds.length + 1;
			int tabW = Math.min(TAB, (iw + 2) / tabCount - 2), icon = Math.min(16, tabW - 4);
			int tabsX = ix + (iw - tabCount * (tabW + 2) + 2) / 2;
			for (int i = 0; i < kinds.length; i++) {
				Kind k = kinds[i];
				int x = tabsX + i * (tabW + 2), y = b.y + LIST_TABS;
				boolean hover = mx >= x && mx < x + tabW && my >= y && my < y + TAB;
				Theme.tab(g, x, y, tabW, TAB, hover, !favorites && k == kind);
				int ox = x + (tabW - icon) / 2, oy = y + (TAB - icon) / 2;
				Theme.glyph(g, KIND_ICONS[i], ox, oy, icon, icon);
				if ((favorites || k != kind) && !hover) g.fill(ox, oy, ox + icon, oy + icon, 0x70201008);
				int idx = i;
				hits.add(new Hit(x, y, tabW, TAB, () -> {
					kind = k;
					favorites = false;
					page = 0;
				}, null, null));
				if (hover) g.setTooltipForNextFrame(font, Component.literal(KIND_NAMES[idx]), mx, my);
			}
			int fx = tabsX + kinds.length * (tabW + 2), fy0 = b.y + LIST_TABS;
			boolean favHover = mx >= fx && mx < fx + tabW && my >= fy0 && my < fy0 + TAB;
			Theme.tab(g, fx, fy0, tabW, TAB, favHover, favorites);
			g.centeredText(font, "★", fx + tabW / 2 + 1, fy0 + (TAB - 8) / 2, favorites || favHover ? Theme.GOLD : Theme.DARK_GRAY_ON_WOOD);
			hits.add(new Hit(fx, fy0, tabW, TAB, () -> {
				favorites = true;
				page = 0;
			}, null, null));
			if (favHover) g.setTooltipForNextFrame(font, Component.literal("Favorites (" + favoriteKey.getTranslatedKeyMessage().getString() + " over an item)"), mx, my);

			int cols = Math.max(1, (iw - 6) / CELL), gridW = cols * CELL + 6;
			int gx = b.x + (b.w - gridW) / 2, gy = b.y + LIST_TABS + TAB + 2;
			int rows = Math.max(1, (b.y + b.h - 28 - gy - 6) / CELL);
			int per = cols * rows;
			pages = Math.max(1, (ids.size() + per - 1) / per);
			page = Math.clamp(page, 0, pages - 1);
			boolean saga = Theme.saga();
			int shown = Math.min(per, ids.size() - page * per);
			if (saga && shown > 0) g.fill(gx + 3, gy + 3, gx + 3 + cols * CELL + 2, gy + 3 + ((shown + cols - 1) / cols) * CELL + 2, 0x40000000);
			for (int i = 0; i < (saga ? shown : per); i++) {
				int x = gx + 3 + i % cols * CELL + 2, y = gy + 3 + i / cols * CELL + 2;
				if (!saga) Theme.slot(g, x, y);
				if (page * per + i >= ids.size()) continue;
				String id = ids.get(page * per + i);
				ItemStack stack = SkyItems.shown(id);
				g.item(stack, x, y);
				Rarity rarity = RarityBackground.rarity(stack);
				if (rarity != null) Theme.slotCorners(g, x, y, rarity.rgb);
				itemHit(x, y, id);
			}
			if (ids.isEmpty()) g.centeredText(font, favorites && favorites().isEmpty() ? "No favorites yet" : "Nothing found", gx + gridW / 2, gy + 10, Theme.GRAY);

			int fy = b.y + 10;
			Theme.field(g, ix, fy, iw, 18);
			search.setX(ix + 6);
			search.setY(fy + 5);
			search.setWidth(iw - 12);
			search.extractRenderState(g, Mouse.x(), Mouse.y(), 0f);
			hits.add(new Hit(ix, fy, iw, 18, () -> search.setFocused(true), () -> {
				search.setValue("");
				search.setFocused(true);
			}, null));

			int py = b.y + b.h - 24;
			pageButton(g, ix, py, "codex_prev", -1, mx, my);
			pageButton(g, ix + iw - 16, py, "codex_next", 1, mx, my);
			g.centeredText(font, (page + 1) + " / " + pages, ix + iw / 2, py + 4, Theme.GOLD);
		}

		private void pageButton(GuiGraphicsExtractor g, int x, int y, String icon, int delta, int mx, int my) {
			boolean hover = mx >= x && mx < x + 16 && my >= y && my < y + 14;
			Theme.button(g, x, y, 16, 14, hover, false);
			Theme.glyph(g, icon, x + 2, y + 2, 12, 10);
			hits.add(new Hit(x, y, 16, 14, () -> turn(delta), () -> turn(delta * 10), null));
		}

		private void turn(int delta) {
			page = Math.floorMod(page + delta, pages);
		}

		private static List<Chronicle.Group> journalPages() {
			List<Chronicle.Group> pages = JournalLog.pages();
			return !pages.isEmpty() ? pages : List.of(new Chronicle.Group("Empty pages", List.of(
					new Chronicle.Line("Rare drops, level ups,", ""), new Chronicle.Line("slayer levels, sea creatures", ""), new Chronicle.Line("and fairy souls land here.", ""))));
		}

		private void renderRecipe(GuiGraphicsExtractor g, Font font, int mx, int my) {
			Box b = recipe;
			Theme.panel(g, b.x, b.y, b.w, b.h, opacity());
			int ix = b.x + PAD, iw = b.w - 2 * PAD;
			Codex codex = NeuRepo.CODEX;
			if (focus == null && chronicle) {
				int e = Theme.PANEL_EDGE, top = b.y + e;
				boolean crafts = StashTracker.enabled(), journal = LokiClient.CONFIG.inventory.journal, quests = ChapterQuests.enabled();
				if (boardTab == 1 && !crafts || boardTab == 2 && !journal || boardTab == 3 && !quests) boardTab = 0;
				List<String> names = new ArrayList<>(List.of("Chronicle"));
				List<Integer> ids = new ArrayList<>(List.of(0));
				if (crafts) {
					names.add("Crafts (" + StashTracker.pins().size() + ")");
					ids.add(1);
				}
				if (journal) {
					names.add("Journal");
					ids.add(2);
				}
				if (quests) {
					names.add("Quests");
					ids.add(3);
				}
				if (names.size() > 1) {
					int n = names.size(), span = b.w - 2 * e, tw = (span - 2 * (n - 1)) / n;
					for (int i = 0; i < n; i++) {
						int id = ids.get(i), tx = b.x + e + i * (tw + 2);
						sideTab(g, font, tx, top, i == n - 1 ? b.x + e + span - tx : tw, names.get(i), boardTab == id, mx, my, () -> {
							if (boardTab != id) chronicleScroll = 0;
							boardTab = id;
						});
					}
					top += BUTTON_H + 2;
				}
				if (boardTab == 3) {
					int max = ChapterQuests.board(g, font, b.x + e, top, b.w - 2 * e, b.y + b.h - e - top, chronicleScroll, mx, my,
							(hx, hy, hw, hh, action) -> hits.add(new Hit(hx, hy, hw, hh, action, null, null)));
					chronicleScroll = Math.clamp(chronicleScroll, 0, max);
					return;
				}
				if (boardTab == 2) {
					int max = ChronicleBoard.render(g, font, b.x + e, top, b.w - 2 * e, b.y + b.h - e - top, chronicleScroll, "Journal", journalPages());
					chronicleScroll = Math.clamp(chronicleScroll, 0, max);
					return;
				}
				if (boardTab == 1) {
					pins(g, font, codex, b.x + e, top, b.w - 2 * e, b.y + b.h - e - top, mx, my);
					return;
				}
				int max = ChronicleBoard.render(g, font, b.x + e, top, b.w - 2 * e, b.y + b.h - e - top, chronicleScroll);
				chronicleScroll = Math.clamp(chronicleScroll, 0, max);
				return;
			}
			if (focus == null && StashTracker.enabled() && workbench()) {
				int e = Theme.PANEL_EDGE;
				pins(g, font, codex, b.x + e, b.y + e, b.w - 2 * e, b.h - 2 * e, mx, my);
				return;
			}
			if (focus == null) {
				hint(g, font, b, "Hover an item and press", "§eR§7 for its recipe, §eU§7 for its uses.", "§8Or click one in the list.");
				return;
			}

			int y = b.y + 8;
			Component heading = Theme.title(Component.literal("CODEX"));
			Theme.neon(g, font, heading, ix + (iw - font.width(heading)) / 2, y, Theme.Glow.GOLD);
			y += 12;
			Theme.divider(g, ix, y, iw);
			y += Theme.DIVIDER_H + 5;

			Item focused = codex.item(focus.id);
			String wiki = focused == null ? "" : focused.wiki();
			boolean hasWiki = !wiki.isEmpty() && (WikiRepo.obtaining(wiki) != null || !WikiRepo.fetched(wiki));
			if (!hasWiki) wikiTab = false;
			boolean backHover = mx >= ix && mx < ix + 14 && my >= y && my < y + 14;
			Theme.button(g, ix, y, 14, 14, backHover, false);
			Theme.glyph(g, "codex_back", ix + 1, y + 2, 12, 11);
			hits.add(new Hit(ix, y, 14, 14, CodexPanel::back, null, null));
			int tx = ix + 18;
			tx = textTab(g, font, tx, y, "Recipe", !focus.uses && !wikiTab, mx, my, () -> {
				wikiTab = false;
				show(focus.id, false);
			});
			tx = textTab(g, font, tx, y, "Uses", focus.uses && !wikiTab, mx, my, () -> {
				wikiTab = false;
				show(focus.id, true);
			});
			if (hasWiki) tx = textTab(g, font, tx, y, "Wiki", wikiTab, mx, my, () -> wikiTab = true);
			if (tx < ix + iw) Theme.tab(g, tx, y, ix + iw - tx, 14, false, false);
			y += 20;

			petBox = null;
			levelBox = null;
			obtainMax = 0;
			if (wikiTab) {
				itemHeader(g, font, codex, ix, iw, y);
				obtaining(g, font, wiki, ix, iw, y + 26, b.y + b.h - 10);
				return;
			}
			if (!focus.uses && Codex.isPet(focused)) {
				petView(g, font, codex, ix, iw, y - 2, b.y + b.h - 10, mx, my);
				return;
			}
			if (!focus.uses && Codex.isNpc(focus.id) && focused != null) {
				npcView(g, font, codex, ix, iw, y - 2, b.y + b.h - 10, mx, my);
				return;
			}

			y = itemHeader(g, font, codex, ix, iw, y);
			List<Recipe> all = focus.uses ? codex.uses(focus.id) : codex.recipes(focus.id);
			LinkedHashSet<Type> types = new LinkedHashSet<>();
			all.forEach(r -> types.add(r.type()));
			Type tab = focus.tab != null && types.contains(focus.tab) ? focus.tab : types.stream().findFirst().orElse(null);
			List<Recipe> flat = new ArrayList<>();
			for (Type t : types) all.stream().filter(r -> r.type() == t).forEach(flat::add);
			List<Recipe> shown = all.stream().filter(r -> r.type() == tab).toList();
			if (shown.isEmpty()) {
				if (!focus.uses && hasWiki) obtaining(g, font, wiki, ix, iw, y, b.y + b.h - 30);
				else g.centeredText(font, focus.uses ? "Not used in any recipe" : "No known recipe", ix + iw / 2, y + 10, Theme.GRAY);
				if (PetStats.isPet(focus.id)) petLevels(g, font, ix, iw, y + 26, mx, my);
				if (!focus.uses && !PetStats.isPet(focus.id)) {
					String id = focus.id;
					modeButton(g, font, ix, b.y + b.h - 26, iw, "§aRecipe on Hypixel", false, mx, my, () -> viewRecipe(id));
				}
				return;
			}
			int index = Math.clamp(focus.index, 0, shown.size() - 1);
			Recipe r = shown.get(index);
			shownRecipe = r;
			int at = flat.indexOf(r);
			if (flat.size() > 1) {
				recipeStep(g, ix, y, "codex_prev", flat, at, -1, mx, my);
				recipeStep(g, ix + iw - 16, y, "codex_next", flat, at, 1, mx, my);
			}
			Component type = Theme.title(Component.literal(typeName(tab).toUpperCase(Locale.ROOT)));
			String count = flat.size() > 1 ? "  " + (at + 1) + " / " + flat.size() : "";
			int lw = 14 + font.width(type) + font.width(count), lx = ix + (iw - lw) / 2;
			Theme.glyph(g, typeIcon(tab), lx, y + 1, 12);
			Theme.neon(g, font, type, lx + 14, y + 3, Theme.Glow.GOLD);
			g.text(font, count, lx + 14 + font.width(type), y + 3, Theme.GRAY, false);
			y += 18;
			y = drawRecipe(g, font, r, ix, iw, y, mx, my);
			if (PetStats.isPet(r.output().id())) y = petLevels(g, font, ix, iw, y, mx, my);
			if (Codex.plannable(r)) breakdown(g, font, codex, r, ix, iw, y, b.y + b.h - 10, mx, my);
		}

		private int textTab(GuiGraphicsExtractor g, Font font, int x, int y, String label, boolean on, int mx, int my, Runnable action) {
			int w = font.width(label) + 12;
			boolean hover = mx >= x && mx < x + w && my >= y && my < y + 14;
			Theme.tab(g, x, y, w, 14, hover, on);
			if (on) Theme.neon(g, font, Component.literal(label), x + 6, y + 3, Theme.Glow.FIRE);
			else g.text(font, label, x + 6, y + 3, hover ? Theme.WHITE : Theme.GRAY, false);
			hits.add(new Hit(x, y, w, 14, action, null, null));
			return x + w + 2;
		}

		private int itemHeader(GuiGraphicsExtractor g, Font font, Codex codex, int ix, int iw, int y) {
			ItemStack stack = SkyItems.shown(focus.id);
			Theme.slot(g, ix + 1, y + 1);
			g.item(stack, ix + 1, y + 1);
			Rarity rarity = RarityBackground.rarity(stack);
			if (rarity != null) Theme.slotCorners(g, ix + 1, y + 1, rarity.rgb);
			itemHit(ix + 1, y + 1, focus.id);
			int tx = ix + 24, tw = iw - 24, color = nameColor(focus.id);
			g.text(font, Theme.title(Component.literal(font.plainSubstrByWidth(codex.name(focus.id), tw))), tx, y + 1, color, true);
			if (rarity != null) g.text(font, rarity.name().replace('_', ' '), tx, y + 11, 0xFF000000 | rarity.rgb, false);
			return y + 24;
		}

		private void recipeStep(GuiGraphicsExtractor g, int x, int y, String icon, List<Recipe> flat, int at, int delta, int mx, int my) {
			boolean hover = mx >= x && mx < x + 16 && my >= y && my < y + 14;
			Theme.button(g, x, y, 16, 14, hover, false);
			Theme.glyph(g, icon, x + 2, y + 2, 12, 10);
			hits.add(new Hit(x, y, 16, 14, () -> {
				Recipe next = flat.get(Math.floorMod(at + delta, flat.size()));
				List<Recipe> same = flat.stream().filter(o -> o.type() == next.type()).toList();
				focus = focus.with(next.type(), same.indexOf(next));
			}, null, null));
		}

		private void sideTab(GuiGraphicsExtractor g, Font font, int x, int y, int w, String label, boolean on, int mx, int my, Runnable action) {
			boolean hover = mx >= x && mx < x + w && my >= y && my < y + BUTTON_H;
			Theme.button(g, x, y, w, BUTTON_H, hover, on);
			g.centeredText(font, label, x + w / 2 + 1, y + 4, on ? Theme.GOLD : Theme.GRAY);
			hits.add(new Hit(x, y, w, BUTTON_H, action, null, null));
		}

		private void pins(GuiGraphicsExtractor g, Font font, Codex codex, int x, int y, int w, int h, int mx, int my) {
			Theme.board(g, x, y, w, h);
			List<String> keys = List.copyOf(StashTracker.pins());
			if (keys.isEmpty()) {
				hint(g, font, new Box(x, y, w, h), "No pinned crafts.", "Open a recipe and press §ePin§7, or §e" + pinKey.getTranslatedKeyMessage().getString() + "§7 over any item.");
				return;
			}
			int cx = x + 6, cw = w - 12, cy = y + 6 - pinsScroll, total = 0;
			g.enableScissor(x, y, x + w, y + h);
			List<String> shared = sharedLines(codex, keys);
			if (!shared.isEmpty()) {
				int ch = 26 + shared.size() * 10;
				totalCard(g, font, shared, cx, cy, cw, ch, y, h);
				cy += ch + 4;
				total += ch + 4;
			}
			for (String key : keys) {
				Recipe r = codex.pinned(key);
				List<String> lines = new ArrayList<>();
				Map<Integer, Codex.Need> buys = new HashMap<>();
				if (r != null) {
					if (r.type() == Type.NPC_SHOP) lines.add("§7from " + codex.name(r.extra()));
					List<String> unlocks = UnlockLines.of(r);
					lines.addAll(unlocks);
					long times = Codex.times(r, StashTracker.wanted(key, r));
					Codex.Plan plan = Plans.plan(codex, r, times);
					List<Codex.Need> missing = plan.raw().stream().filter(n -> !n.done()).toList();
					if (plan.complete() && UnlockLines.locked(unlocks)) lines.add("§e✔ Materials ready, unlock it first");
					else if (plan.complete()) lines.add(r.type() == Type.CRAFTING || r.type() == Type.FORGE ? "§a✔ Ready to craft" : "§a✔ Ready to buy");
					else if (missing.isEmpty()) lines.add("§a✔ All materials owned");
					for (int i = 0; i < Math.min(PIN_LINES, missing.size()); i++) {
						Codex.Need n = missing.get(i);
						buys.put(lines.size(), n);
						lines.add((n.have() > 0 ? "§e" : "§c") + amount(n.have()) + "/" + amount(n.need()) + " §f" + codex.name(n.id()));
					}
					if (missing.size() > PIN_LINES) lines.add("§8+" + (missing.size() - PIN_LINES) + " more");
					double finish = costs() && !missing.isEmpty() ? Plans.finish(codex, r, times, true) : Codex.Choice.UNKNOWN;
					if (finish > 0) lines.add("§7To finish: §6" + Prices.coins(finish));
					subcrafts(codex, plan, lines);
				} else lines.add("§8Recipe no longer in the repo");
				int ch = 26 + lines.size() * 10;
				pinCard(g, font, codex, key, r, lines, buys, cx, cy, cw, ch, y, h, mx, my);
				cy += ch + 4;
				total += ch + 4;
			}
			g.disableScissor();
			pinsMax = Math.max(0, total + 8 - h);
			pinsScroll = Math.clamp(pinsScroll, 0, pinsMax);
		}

		private static void subcrafts(Codex codex, Codex.Plan plan, List<String> lines) {
			if (plan.steps().isEmpty()) return;
			Set<String> made = new HashSet<>();
			plan.steps().forEach(s -> made.add(s.id()));
			lines.add("");
			lines.add("§6Subcrafts §8(in order)");
			for (Codex.Step s : plan.steps()) {
				lines.add("§e⚒ §f" + amount(s.make()) + " " + codex.name(s.id()) + " §8(craft " + amount(s.crafts()) + "×)" + UnlockLines.stepLock(s.id()));
				for (Codex.Need in : s.inputs()) {
					String color = in.done() ? "§a" : made.contains(in.id()) ? "§b" : in.have() > 0 ? "§e" : "§c";
					String from = !in.done() && made.contains(in.id()) ? " §8+" + amount(in.need() - in.have()) + " crafted" : "";
					lines.add("   " + color + amount(in.have()) + "/" + amount(in.need()) + " §7" + codex.name(in.id()) + from);
				}
			}
		}

		private static List<String> sharedLines(Codex codex, List<String> keys) {
			List<String> lines = new ArrayList<>();
			for (Codex.Need n : Plans.shared(codex)) {
				lines.add((n.done() ? "§a" : n.have() > 0 ? "§e" : "§c") + amount(n.have()) + "/" + amount(n.need()) + " §f" + codex.name(n.id()));
			}
			return lines;
		}

		private void totalCard(GuiGraphicsExtractor g, Font font, List<String> lines, int x, int y, int w, int h, int top, int view) {
			if (y + h < top || y > top + view) return;
			Theme.inset(g, x, y, w, h);
			Theme.glyph(g, "codex_crafting", x + 6, y + 5, 16);
			g.text(font, "Total", x + 26, y + 9, Theme.GOLD, true);
			g.text(font, "§8shared by your crafts", x + 26 + font.width("Total "), y + 9, Theme.GRAY, true);
			int ly = y + 24;
			for (String line : lines) {
				g.text(font, font.split(RawText.fromLegacy(line, '§'), w - 16).getFirst(), x + 10, ly, Theme.WHITE, true);
				ly += 10;
			}
		}

		private void pinCard(GuiGraphicsExtractor g, Font font, Codex codex, String key, Recipe r, List<String> lines, Map<Integer, Codex.Need> buys,
				int x, int y, int w, int h, int top, int view, int mx, int my) {
			if (y + h < top || y > top + view) return;
			boolean visible = my >= top && my < top + view;
			String id = r != null ? r.output().id() : key.split("\\|")[0];
			int bx = x + w - 18, by = y + 5;
			boolean overX = visible && mx >= bx && mx < bx + 14 && my >= by && my < by + 14;
			boolean hover = visible && !overX && mx >= x && mx < x + w && my >= y && my < y + h;
			Theme.inset(g, x, y, w, h);
			if (hover) g.fill(x + 3, y + 3, x + w - 3, y + h - 3, 0x20FFD24A);
			g.item(SkyItems.shown(id), x + 6, y + 5);
			long want = r != null ? StashTracker.wanted(key, r) : 1, step = r != null ? Math.max(1, (long) r.output().amount()) : 1;
			String count = "§e×" + amount(want);
						String name = font.plainSubstrByWidth(codex.name(id), w -  86 - font.width(count));
			g.text(font, name, x + 26, y + 9, Theme.GOLD, true);
			g.text(font, RawText.fromLegacy(count, '§'), x + 28 + font.width(name), y + 9, Theme.WHITE, true);
			Theme.button(g, bx, by, 14, 14, overX, false);
			g.centeredText(font, "✕", bx + 7, by + 3, overX ? Theme.RED : Theme.GRAY);
			int px = bx - 16, mxb = bx - 32;
			boolean overPlus = visible && r != null && mx >= px && mx < px + 14 && my >= by && my < by + 14;
			boolean overMinus = visible && r != null && mx >= mxb && mx < mxb + 14 && my >= by && my < by + 14;
			if (r != null) {
				Theme.button(g, px, by, 14, 14, overPlus, false);
				g.centeredText(font, "+", px + 7, by + 3, overPlus ? Theme.GREEN : Theme.GRAY);
				Theme.button(g, mxb, by, 14, 14, overMinus, false);
				g.centeredText(font, "−", mxb + 7, by + 3, overMinus ? Theme.YELLOW : Theme.GRAY);
			}
			if (overPlus || overMinus) hover = false;
			int ly = y + 24;
			List<Hit> lineHits = new ArrayList<>();
			for (int i = 0; i < lines.size(); i++) {
				String line = lines.get(i);
				Codex.Need need = buys.get(i);
				int room = need == null ? 16 : 52;
				if (!line.isEmpty()) g.text(font, font.split(RawText.fromLegacy(line, '§'), w - room).getFirst(), x + 10, ly, Theme.WHITE, true);
				if (need != null) {
					long left = need.need() - need.have();
					String item = NeuData.strip(codex.name(need.id()));
					boolean bazaar = PriceRepo.quote(need.id()) instanceof Prices.Quote q && q.source() == Prices.Source.BAZAAR;
					int cpx = x + w - 22, bzx = x + w - 40;
					boolean overCopy = visible && mx >= cpx && mx < cpx + 16 && my >= ly - 1 && my < ly + 9;
					Theme.button(g, cpx, ly - 1, 16, 10, overCopy, false);
					g.centeredText(font, "⧉", cpx + 8, ly, overCopy ? Theme.GOLD : Theme.GRAY);
					lineHits.add(new Hit(cpx, ly - 1, 16, 10, () -> copy(left, item), null, null));
					if (overCopy) g.setTooltipForNextFrame(font, Component.literal("Copy " + left + " (" + item + ")"), mx, my);
					if (bazaar) {
						boolean overBz = visible && mx >= bzx && mx < bzx + 16 && my >= ly - 1 && my < ly + 9;
						Theme.button(g, bzx, ly - 1, 16, 10, overBz, false);
						g.centeredText(font, "BZ", bzx + 8, ly, overBz ? Theme.GOLD : Theme.GRAY);
						lineHits.add(new Hit(bzx, ly - 1, 16, 10, () -> HypixelCommands.sendToServer("bz " + item), null, null));
						if (overBz) g.setTooltipForNextFrame(font, Component.literal("Open " + name + " on the Bazaar"), mx, my);
					}
					if (overCopy || mx >= bzx && mx < bzx + 16 && my >= ly - 1 && my < ly + 9) hover = false;
				}
				ly += 10;
			}
			if (!visible) return;
			hits.addAll(lineHits);
			hits.add(new Hit(bx, by, 14, 14, () -> StashTracker.togglePin(key), null, null));
			if (r != null) {
				hits.add(new Hit(bx - 16, by, 14, 14, () -> StashTracker.want(key, want + step), () -> StashTracker.want(key, want + 10 * step), null));
				hits.add(new Hit(bx - 32, by, 14, 14, () -> StashTracker.want(key, want - step), () -> StashTracker.want(key, want - 10 * step), null));
				String[] p = key.split("\\|");
				int index = p.length == 3 ? Integer.parseInt(p[2]) : 0;
				hits.add(new Hit(x, y, w, h, () -> {
					show(id, false);
					focus = focus.with(r.type(), index);
				}, null, null));
			}
		}

		private void obtaining(GuiGraphicsExtractor g, Font font, String wiki, int ix, int iw, int y, int bottom) {
			obtaining(g, font, "How to obtain", wiki, ix, iw, y, bottom);
		}

		private void obtaining(GuiGraphicsExtractor g, Font font, String header, String wiki, int ix, int iw, int y, int bottom) {
			if (!focus.id.equals(obtainFor)) {
				obtainFor = focus.id;
				obtainScroll = 0;
			}
			g.centeredText(font, header, ix + iw / 2, y, Theme.GOLD);
			y += 12;
			String text = WikiRepo.obtaining(wiki);
			if (text == null) {
				g.centeredText(font, "§8Not fetched from the wiki yet", ix + iw / 2, y + 6, Theme.GRAY);
				return;
			}
			int top = y, height = bottom - 10 - top;
			Theme.inset(g, ix, top, iw, height);
			List<FormattedCharSequence> lines = new ArrayList<>();
			for (String para : text.split("\n")) lines.addAll(font.split(RawText.fromLegacy("§7" + para, '§'), iw - 12));
			int view = height - 10, content = lines.size() * 10;
			obtainMax = Math.max(0, content - view);
			obtainScroll = Math.clamp(obtainScroll, 0, obtainMax);
			g.enableScissor(ix + 3, top + 4, ix + iw - 3, top + height - 4);
			int ly = top + 6 - obtainScroll;
			for (FormattedCharSequence line : lines) {
				if (ly > top - 10 && ly < top + height) g.text(font, line, ix + 6, ly, Theme.GRAY, true);
				ly += 10;
			}
			g.disableScissor();
			g.centeredText(font, "§8Hypixel SkyBlock Wiki · CC BY-NC-SA", ix + iw / 2, top + height + 1, Theme.DARK_GRAY);
		}

		private void npcButton(GuiGraphicsExtractor g, Font font, String npc, int x, int y, int mx, int my) {
			Item item = NeuRepo.CODEX.item(npc);
			NeuData.Location at = item == null ? null : item.location();
			if (at == null) return;
			x = Math.min(x, recipe.x + recipe.w - 20);
			boolean hover = mx >= x && mx < x + 14 && my >= y && my < y + 14;
			String name = Codex.npcName(item);
			Theme.button(g, x, y, 14, 14, hover, beaconOn(item));
			Theme.glyph(g, "menu_fast_travel", x + 2, y + 2, 10);
			hits.add(new Hit(x, y, 14, 14, () -> markNpc(item), null, null));
			if (!hover) return;
			List<Component> lines = new ArrayList<>();
			lines.add(RawText.fromLegacy("§6Waypoint to " + name, '§'));
			NpcBeacon.describe(at.island(), at.x(), at.y(), at.z()).forEach(l -> lines.add(RawText.fromLegacy(l, '§')));
			lines.add(RawText.fromLegacy("§eClick §7to mark it with a beacon.", '§'));
			g.setComponentTooltipForNextFrame(font, lines, mx, my);
		}

		private static boolean beaconOn(Item npc) {
			NpcBeacon.Target current = NpcBeacon.target();
			return current != null && current.name().equals(Codex.npcName(npc));
		}

		private void markNpc(Item npc) {
			NeuData.Location at = npc.location();
			NpcBeacon.set(new NpcBeacon.Target(Codex.npcName(npc), at.island(), at.x(), at.y(), at.z()));
			String warp = NpcBeacon.warpTo(at.island());
			if (warp != null) ask("Warp to " + NpcBeacon.islandName(at.island()) + "?", () -> LokiClient.runCommand("warp " + warp));
		}

		private void npcView(GuiGraphicsExtractor g, Font font, Codex codex, int ix, int iw, int y, int bottom, int mx, int my) {
			Item npc = codex.item(focus.id);
			y += 22;
			Theme.nameplate(g, ix, y, iw, 1f);
			g.centeredText(font, Theme.title(Component.literal(font.plainSubstrByWidth(Codex.npcName(npc), iw - 10))), ix + iw / 2, y + 4, nameColor(focus.id));
			y += 22;

			NeuData.Location at = npc.location();
			if (at != null) {
				List<String> where = NpcBeacon.describe(at.island(), at.x(), at.y(), at.z());
				g.centeredText(font, RawText.fromLegacy(font.plainSubstrByWidth(where.getFirst(), iw), '§'), ix + iw / 2, y, Theme.GRAY);
				y += 12;
				boolean on = beaconOn(npc);
				modeButton(g, font, ix, y, iw, on ? "§aLocation highlighted" : "§eShow location", on, mx, my, () -> markNpc(npc));
				if (mx >= ix && mx < ix + iw && my >= y && my < y + BUTTON_H)
					g.setComponentTooltipForNextFrame(font, where.stream().map(l -> (Component) RawText.fromLegacy(l, '§')).toList(), mx, my);
				y += BUTTON_H + 6;
			} else {
				g.centeredText(font, "§8Location unknown", ix + iw / 2, y, Theme.DARK_GRAY);
				y += 14;
			}

			List<Recipe> offers = codex.offers(focus.id);
			String wiki = npc.wiki();
			boolean about = !wiki.isEmpty() && (WikiRepo.obtaining(wiki) != null || !WikiRepo.fetched(wiki));
			if (!offers.isEmpty() && about) {
				int tw = (iw - 2) / 2;
				sideTab(g, font, ix, y, tw, "Shop (" + offers.size() + ")", !npcAbout, mx, my, () -> npcAbout = false);
				sideTab(g, font, ix + tw + 2, y, iw - tw - 2, "About", npcAbout, mx, my, () -> npcAbout = true);
				y += BUTTON_H + 4;
			}
			obtainMax = 0;
			if (!offers.isEmpty() && (!npcAbout || !about)) offers(g, font, codex, offers, ix, iw, y, bottom, mx, my);
			else if (about) obtaining(g, font, "About", wiki, ix, iw, y, bottom);
			else g.centeredText(font, "Sells nothing the Codex knows of", ix + iw / 2, y + 10, Theme.GRAY);
		}

		private void offers(GuiGraphicsExtractor g, Font font, Codex codex, List<Recipe> offers, int ix, int iw, int y, int bottom, int mx, int my) {
			if (!focus.id.equals(obtainFor)) {
				obtainFor = focus.id;
				obtainScroll = 0;
			}
			int height = bottom - y, row = 20;
			Theme.inset(g, ix, y, iw, height);
			obtainMax = Math.max(0, offers.size() * row + 6 - height);
			obtainScroll = Math.clamp(obtainScroll, 0, obtainMax);
			int top = y + 3, end = y + height - 3;
			g.enableScissor(ix + 2, top, ix + iw - 2, end);
			for (int i = 0; i < offers.size(); i++) {
				int ry = top + i * row - obtainScroll;
				if (ry + row <= top || ry >= end) continue;
				Recipe r = offers.get(i);
				String id = r.output().id();
				List<Recipe> sources = codex.recipes(id).stream().filter(o -> o.type() == Type.NPC_SHOP).toList();
				Runnable open = () -> {
					history.push(focus);
					focus = new Focus(id, false, Type.NPC_SHOP, Math.max(0, sources.indexOf(r)));
				};
				boolean whole = ry >= top && ry + row <= end;
				boolean hover = whole && mx >= ix + 2 && mx < ix + iw - 2 && my >= ry && my < ry + row;
				if (hover) g.fill(ix + 2, ry, ix + iw - 2, ry + row, 0x30FFD070);
				Theme.slot(g, ix + 5, ry + 2);
				ItemStack stack = SkyItems.shown(id);
				g.item(stack, ix + 5, ry + 2);
				if (r.output().amount() != 1) g.itemDecorations(Minecraft.getInstance().font, stack, ix + 5, ry + 2, amount(r.output().amount()));
				int tx = ix + 26, tw = iw - 30;
				g.text(font, font.plainSubstrByWidth(codex.name(id), tw), tx, ry + 2, nameColor(id), true);
				g.text(font, font.plainSubstrByWidth(cost(codex, r), tw), tx, ry + 11, Theme.GRAY, false);
				if (!whole) continue;
				hits.add(new Hit(ix + 5, ry + 2, 16, 16, open, () -> show(id, true), id));
				hits.add(new Hit(ix + 2, ry, iw - 4, row, open, () -> show(id, true), null));
			}
			g.disableScissor();
		}

		private static String cost(Codex codex, Recipe r) {
			List<String> parts = new ArrayList<>();
			for (Stack s : r.inputs()) {
				if (s == null) continue;
				parts.add(s.id().equals(NeuData.COINS) ? amount(s.amount()) + " coins" : codex.name(s.id()) + (s.amount() != 1 ? " x" + amount(s.amount()) : ""));
			}
			return parts.isEmpty() ? "Free" : String.join(", ", parts);
		}

		private int drawRecipe(GuiGraphicsExtractor g, Font font, Recipe r, int ix, int iw, int y, int mx, int my) {
			int gridX = ix + (iw - 54 - 30 - 26) / 2, gridY = y + 4;
			List<Stack> in = r.inputs();
			if (r.type() == Type.DROPS) {
				int cols = Math.max(1, (iw - 6) / 18), rows = (r.outputs().size() + cols - 1) / cols;
				int gx = ix + (iw - cols * 18) / 2;
				Component source = r.extra().isEmpty() ? Component.literal(NeuRepo.CODEX.name(in.getFirst().id())) : RawText.fromLegacy(r.extra(), '§');
				g.centeredText(font, source, ix + iw / 2, y + 2, Theme.WHITE);
				for (int i = 0; i < r.outputs().size(); i++) {
					int x = gx + i % cols * 18 + 1, sy = y + 14 + i / cols * 18 + 1;
					Theme.slot(g, x, sy);
					stackAt(g, font, r.outputs().get(i), x, sy);
				}
				y += 16 + rows * 18;
				for (String note : r.notes()) {
					if (y > recipe.y + recipe.h - 70) break;
					g.text(font, font.plainSubstrByWidth(note, iw), ix, y, Theme.GRAY);
					y += 10;
				}
				return y + 4;
			}
			Map<String, Codex.Need> owned = new HashMap<>();
			if (StashTracker.enabled() && Codex.plannable(r))
				Plans.plan(NeuRepo.CODEX, r, 1).direct().forEach(n -> owned.put(n.id(), n));
			for (int i = 0; i < 9; i++) {
				int x = gridX + i % 3 * 18 + 1, sy = gridY + i / 3 * 18 + 1;
				Theme.slot(g, x, sy);
				Stack s = i < in.size() ? in.get(i) : null;
				if (s == null) continue;
				stackAt(g, font, s, x, sy);
				Codex.Need n = owned.get(s.id());
				if (n != null) g.fill(x, sy + 16, x + 16, sy + 17, n.done() ? 0xFF55FF55 : n.have() > 0 ? 0xFFFFAA00 : 0xFFFF5555);
			}
			Theme.runeArrow(g, gridX + 58, gridY + 21);
			int rx = gridX + 54 + 30 + 5, ry = gridY + 19;
			Theme.resultSlot(g, rx, ry);
			Stack out = r.output();
			if (PetStats.isPet(out.id())) {
				g.item(SkyItems.pet(out.id(), clampLevel(out.id())), rx, ry);
				itemHit(rx, ry, out.id());
			} else stackAt(g, font, out, rx, ry);
			if (StashTracker.enabled() && !focus.uses && Codex.plannable(r)) pinButton(g, font, r, rx + 1, ry - 22, mx, my);
			if (r.type() == Type.CRAFTING) craftButton(g, font, out.id(), rx + 1, ry + 24, mx, my);
			y = gridY + 58;
			String extra = switch (r.type()) {
				case FORGE -> r.extra().isEmpty() ? "" : "§7Forge time: §e" + r.extra();
				case KAT -> r.extra().isEmpty() ? "§7Kat upgrade" : "§7Kat upgrade: §e" + r.extra();
				case NPC_SHOP -> "§7Sold by " + NeuRepo.CODEX.name(r.extra());
				case TRADE -> "§7Trade";
				default -> r.extra().isEmpty() ? "" : "§7" + NeuData.strip(r.extra());
			};
			if (in.size() > 9) extra = "§c+" + (in.size() - 9) + " more  " + extra;
			if (!extra.isEmpty()) {
				Component c = RawText.fromLegacy(extra, '§');
				g.centeredText(font, c, ix + iw / 2, y, Theme.GRAY);
				if (r.type() == Type.NPC_SHOP) npcButton(g, font, r.extra(), ix + iw / 2 + font.width(c) / 2 + 3, y - 3, mx, my);
				y += 12;
			}
			return y + 2;
		}

		private void petView(GuiGraphicsExtractor g, Font font, Codex codex, int ix, int iw, int y, int bottom, int mx, int my) {
			String type = Codex.petType(focus.id);
			int rarity = PetStats.rarity(focus.id);
			int bx = ix + 20;
			for (int i = 0; i < PetLeveling.RARITIES.length; i++) {
				String id = type + ";" + i;
				if (codex.item(id) == null) continue;
				boolean hover = mx >= bx && mx < bx + 18 && my >= y && my < y + 16, on = i == rarity;
				Theme.button(g, bx, y, 18, 16, hover, on);
				g.centeredText(font, RawText.fromLegacy(PET_COLORS[i] + PetLeveling.RARITIES[i].charAt(0), '§'), bx + 10, y + 4, Theme.WHITE);
				hits.add(new Hit(bx, y, 18, 16, () -> focus = new Focus(id, false, null, 0), null, null));
				if (hover) g.setTooltipForNextFrame(font, RawText.fromLegacy(PET_COLORS[i] + PetLeveling.RARITIES[i], '§'), mx, my);
				bx += 20;
			}
			y += 22;
			Theme.nameplate(g, ix, y, iw, 1f);
			g.centeredText(font, Theme.title(PET_COLORS[Math.max(0, rarity)] + codex.name(focus.id).replaceFirst("^\\[Lvl \\{LVL}] ", "")),
					ix + iw / 2, y + 4, Theme.WHITE);
			y = petLevels(g, font, ix, iw, y + 22, mx, my);
			int level = clampLevel(focus.id);
			Recipe craft = codex.recipes(focus.id).stream().filter(r -> r.type() != Type.KAT && Codex.plannable(r)).findFirst().orElse(null);
			if (craft != null) {
				y = drawRecipe(g, font, craft, ix, iw, y, mx, my);
				bottom = recipe.y + recipe.h - 10;
			}

			List<String> leveling = leveling(codex, type, rarity, level);
			int space = bottom - y - 4, lh = Math.min(leveling.size() * 10 + 8, Math.max(space / 2, space - 70));
			if (space - lh > 24) petStats(g, font, ix, iw, y, space - lh, level);
			int ly = bottom - lh;
			Theme.inset(g, ix, ly, iw, lh);
			levelBox = new Box(ix, ly, iw, lh);
			levelMax = Math.max(0, leveling.size() * 10 + 8 - lh);
			levelScroll = Math.clamp(levelScroll, 0, levelMax);
			g.enableScissor(ix + 2, ly + 2, ix + iw - 2, ly + lh - 2);
			int ty = ly + 5 - levelScroll;
			for (String line : leveling) {
				if (!line.isEmpty()) g.text(font, font.split(RawText.fromLegacy(line, '§'), iw - 10).getFirst(), ix + 5, ty, Theme.WHITE, true);
				ty += 10;
			}
			g.disableScissor();
		}

		private void petStats(GuiGraphicsExtractor g, Font font, int ix, int iw, int y, int h, int level) {
			Theme.inset(g, ix, y, iw, h);
			List<FormattedCharSequence> lines = new ArrayList<>();
			List<Component> tooltip = SkyItems.petTooltip(focus.id, level);
			for (Component c : tooltip.subList(1, tooltip.size())) lines.addAll(c.getString().isEmpty() ? List.of(FormattedCharSequence.EMPTY) : font.split(c, iw - 10));
			petBox = new Box(ix, y, iw, h);
			petMax = Math.max(0, lines.size() * 10 + 8 - h);
			petScroll = Math.clamp(petScroll, 0, petMax);
			g.enableScissor(ix + 2, y + 2, ix + iw - 2, y + h - 2);
			int ty = y + 5 - petScroll;
			for (FormattedCharSequence line : lines) {
				g.text(font, line, ix + 5, ty, Theme.WHITE, true);
				ty += 10;
			}
			g.disableScissor();
		}

		private static List<String> leveling(Codex codex, String type, int rarity, int level) {
			List<String> out = new ArrayList<>();
			if (!PetLeveling.loaded() || rarity < 0) return out;
			int max = PetLeveling.maxLevel(type);
			long have = PetLeveling.xp(type, rarity, level);
			out.add("§6Leveling");
			out.add("§7XP at Lvl " + level + ": §e" + amount(have));
			if (level < max) {
				out.add("§7Next level: §e" + amount(PetLeveling.xp(type, rarity, level + 1) - have) + " XP");
				out.add("§7To Lvl " + max + ": §e" + amount(PetLeveling.xp(type, rarity, max) - have) + " XP");
			} else out.add("§aMax level");
			int r = rarity + 1;
			Recipe kat = r >= PetLeveling.RARITIES.length ? null : codex.recipes(type + ";" + r).stream()
					.filter(x -> x.type() == Type.KAT && x.inputs().getFirst().id().equals(type + ";" + rarity)).findFirst().orElse(null);
			if (kat != null) {
				int after = PetLeveling.level(type, r, have);
				out.add("");
				out.add("§7Kat → " + PET_COLORS[r] + cap(PetLeveling.RARITIES[r]) + (kat.extra().isEmpty() ? "" : " §8(" + kat.extra() + ")"));
				out.add("§7  Lvl " + level + " → §c" + after + (after < level ? " §8(-" + (level - after) + ")" : ""));
				List<String> cost = new ArrayList<>();
				for (Stack s : kat.inputs().subList(1, kat.inputs().size())) {
					if (s.amount() > 0) cost.add(amount(s.amount()) + " " + codex.name(s.id()));
				}
				if (!cost.isEmpty()) out.add("§7  Cost: §f" + String.join(", ", cost));
				out.add("§7  Then to Lvl " + max + ": §e" + amount(PetLeveling.xp(type, r, max) - have) + " XP");
			}
			String skill = PetLeveling.skill(type);
			if (skill != null) out.add("§8Full XP from " + cap(skill));
			if (PetLeveling.xpMultiplier(type) != 1) out.add("§8Gains " + amount(PetLeveling.xpMultiplier(type)) + "× XP");
			return out;
		}

		private static String cap(String s) {
			return s.charAt(0) + s.substring(1).toLowerCase(Locale.ROOT);
		}

		private int petLevels(GuiGraphicsExtractor g, Font font, int ix, int iw, int y, int mx, int my) {
			int[] steps = {-10, -1, 1, 10};
			int bw = font.width("-10") + 12, bh = 16, gap = 3, mid = font.width("Lvl 999") + 12;
			int x = ix + (iw - (4 * bw + 2 * gap + mid)) / 2;
			for (int i = 0; i < 4; i++) {
				int s = steps[i], bx = x + i * (bw + gap) + (i >= 2 ? mid - gap : 0);
				boolean hover = mx >= bx && mx < bx + bw && my >= y && my < y + bh;
				Theme.button(g, bx, y, bw, bh, hover, false);
				g.centeredText(font, s > 0 ? "+" + s : String.valueOf(s), bx + bw / 2 + 1, y + 4, Theme.YELLOW);
				hits.add(new Hit(bx, y, bw, bh, () -> petLevel = petLevel + s, null, null));
			}
			g.centeredText(font, "Lvl " + clampLevel(focus.id), x + 2 * bw + gap + mid / 2, y + 4, Theme.WHITE);
			return y + bh + 4;
		}

		private static final int ROW = 11, INDENT = 8;

		private record Row(Codex.Node node, int depth, String key) {}

		private void breakdown(GuiGraphicsExtractor g, Font font, Codex codex, Recipe r, int ix, int iw, int y, int bottom, int mx, int my) {
			treeBox = null;
			treeMax = 0;
			if (bottom - y < 30) return;
			boolean counting = StashTracker.enabled();
			List<Codex.Node> roots = Plans.tree(codex, r, 1, counting);
			List<Row> rows = new ArrayList<>();
			String base = focus.id + "/" + focus.tab + "/" + focus.index;
			if (!base.equals(treeFor)) {
				treeFor = base;
				treeScroll = 0;
			}
			for (int i = 0; i < roots.size(); i++) flatten(roots.get(i), 0, base + "/" + i, counting, rows);

			int h = Math.min(bottom - y, 18 + rows.size() * ROW);
			if (Theme.saga()) {
				Component label = Theme.title(Component.literal("BREAKDOWN"));
				Theme.neon(g, font, label, ix, y + 5, Theme.Glow.GOLD);
				int dx = ix + font.width(label) + 4;
				Theme.divider(g, dx, y + 6, ix + iw - dx);
			} else {
				Theme.frame(g, ix, y, iw, h);
				g.text(font, "Breakdown", ix + 6, y + 5, Theme.GOLD);
			}
			double finish = counting && costs() ? Plans.finish(codex, r, 1, true) : Codex.Choice.UNKNOWN;
			if (finish > 0) g.text(font, RawText.fromLegacy("§8· §6" + Prices.coins(finish) + " §7to finish", '§'), ix + 10 + font.width("Breakdown"), y + 5, Theme.WHITE);
			if (counting && !StashTracker.stash().sacksSynced) {
				String hint = "open /sacks to count them";
				g.text(font, hint, ix + iw - 6 - font.width(hint), y + 5, Theme.DARK_GRAY);
			}
			int top = y + 16, view = h - 20;
			treeBox = new Box(ix, top, iw, view);
			treeMax = Math.max(0, rows.size() * ROW - view);
			treeScroll = Math.clamp(treeScroll, 0, treeMax);
			g.enableScissor(ix + 3, top, ix + iw - 3, top + view);
			int ry = top - treeScroll;
			for (Row row : rows) {
				if (ry + ROW > top && ry < top + view) drawRow(g, font, codex, row, ix, iw, ry, counting, mx, my, top, view);
				ry += ROW;
			}
			g.disableScissor();
		}

		private void flatten(Codex.Node node, int depth, String key, boolean counting, List<Row> out) {
			out.add(new Row(node, depth, key));
			if (node.children().isEmpty() || !unfolded(node, key, counting)) return;
			for (int i = 0; i < node.children().size(); i++) flatten(node.children().get(i), depth + 1, key + "/" + i, counting, out);
		}

		private static boolean unfolded(Codex.Node node, String key, boolean counting) {
			return FOLDS.getOrDefault(key, counting ? !node.done() : false);
		}

		private void drawRow(GuiGraphicsExtractor g, Font font, Codex codex, Row row, int ix, int iw, int ry, boolean counting,
				int mx, int my, int top, int view) {
			Codex.Node n = row.node;
			int x = ix + 6 + row.depth * INDENT;
			boolean hover = mx >= ix + 3 && mx < ix + iw - 3 && my >= ry && my < ry + ROW && my >= top && my < top + view;
			if (hover) g.fill(ix + 3, ry, ix + iw - 3, ry + ROW, 0x30FFD24A);
			boolean fold = !n.children().isEmpty();
			if (fold) g.text(font, unfolded(n, row.key, counting) ? "▾" : "▸", x, ry + 1, Theme.GOLD);
			String count;
			if (n.covered()) count = "§8✔ " + amount(n.need()) + " ";
			else if (counting) count = (n.done() ? "§a" : n.have() > 0 ? "§6" : "§c") + amount(n.have()) + "§7/" + amount(n.need()) + " ";
			else count = "§f" + amount(n.need()) + " ";
			String name = (n.covered() ? "§8" : "§f") + codex.name(n.id());
			String times = row.depth > 0 && n.crafts() > 1 ? " §8(" + amount(n.per()) + "×" + amount(n.crafts()) + ")" : "";
			Component line = RawText.fromLegacy(count + name + times, '§');
			int tx = x + (fold ? 8 : 0);
			int right = ix + iw - 6;
			String cost = counting && costs() && !n.done() ? costLabel(Codex.choice(n, PriceRepo::cost), fold) : "";
			if (!cost.isEmpty()) {
				Component c = RawText.fromLegacy(cost, '§');
				right -= font.width(c);
				g.text(font, c, right, ry + 1, Theme.WHITE);
				right -= 4;
			}
			g.text(font, font.split(line, right - tx).getFirst(), tx, ry + 1, Theme.WHITE);
			if (!hover) return;
			String key = row.key;
			hits.add(new Hit(ix + 3, ry, iw - 6, ROW, fold ? () -> FOLDS.put(key, !unfolded(n, key, counting)) : () -> show(n.id(), false),
					() -> show(n.id(), false), null));
			tooltip(g, font, n.id(), mx, my);
		}

		private static boolean costs() {
			return LokiClient.CONFIG.prices.craftCosts;
		}

		private static String costLabel(Codex.Choice choice, boolean craftable) {
			if (craftable && choice.craftCheaper()) return choice.craft() == 0 ? "§acraft" : "§8craft §6" + Prices.coins(choice.craft());
			return choice.buy() >= 0 ? "§8buy §6" + Prices.coins(choice.buy()) : "";
		}

		private void craftButton(GuiGraphicsExtractor g, Font font, String id, int x, int y, int mx, int my) {
			boolean hover = mx >= x && mx < x + 14 && my >= y && my < y + 14;
			Theme.button(g, x, y, 14, 14, hover, true);
			int c = 0xFFFFF1C2;
			g.fill(x + 6, y + 3, x + 8, y + 11, c);
			g.fill(x + 3, y + 6, x + 11, y + 8, c);
			hits.add(new Hit(x, y, 14, 14, () -> viewRecipe(id), null, null));
			if (hover) g.setTooltipForNextFrame(font, Component.literal("Open " + NeuRepo.CODEX.name(id) + " on Hypixel"), mx, my);
		}

		private void pinButton(GuiGraphicsExtractor g, Font font, Recipe r, int x, int y, int mx, int my) {
			String key = NeuRepo.CODEX.pinKey(r);
			boolean on = StashTracker.pinned(key), hover = mx >= x && mx < x + 14 && my >= y && my < y + 14;
			Theme.button(g, x, y, 14, 14, hover, on);
			pinGlyph(g, x + 4, y + 2, on);
			hits.add(new Hit(x, y, 14, 14, () -> StashTracker.togglePin(key), null, null));
			if (hover) g.setTooltipForNextFrame(font, Component.literal((on ? "Remove from" : "Add to") + " the craft list (" + pinKey.getTranslatedKeyMessage().getString() + " over any item)"), mx, my);
		}

		private static void pinGlyph(GuiGraphicsExtractor g, int x, int y, boolean on) {
			int gold = 0xFFE8C060, head = on ? 0xFFFF7A2A : 0xFFC99A2E;
			g.fill(x + 1, y, x + 6, y + 1, gold);
			g.fill(x + 2, y + 1, x + 5, y + 4, head);
			g.fill(x + 2, y + 1, x + 3, y + 3, 0xFFFFF1C2);
			g.fill(x, y + 4, x + 7, y + 5, gold);
			g.fill(x + 3, y + 5, x + 4, y + 8, 0xFFC99A2E);
			g.fill(x + 3, y + 8, x + 4, y + 9, 0xFF7A5A1A);
		}

		private void modeButton(GuiGraphicsExtractor g, Font font, int x, int y, int w, String label, boolean on, int mx, int my, Runnable action) {
			boolean hover = mx >= x && mx < x + w && my >= y && my < y + BUTTON_H;
			Theme.button(g, x, y, w, BUTTON_H, hover, on);
			g.centeredText(font, RawText.fromLegacy(label, '§'), x + w / 2 + 1, y + 4, Theme.YELLOW);
			hits.add(new Hit(x, y, w, BUTTON_H, action, null, null));
		}

		private void hint(GuiGraphicsExtractor g, Font font, Box b, String... lines) {
			int y = b.y + b.h / 2 - lines.length * 6;
			for (String line : lines) {
				g.centeredText(font, RawText.fromLegacy("§7" + line, '§'), b.x + b.w / 2, y, Theme.GRAY);
				y += 12;
			}
		}

		private void stackAt(GuiGraphicsExtractor g, Font font, Stack s, int x, int y) {
			ItemStack stack = SkyItems.shown(s.id());
			g.item(stack, x, y);
			if (s.amount() != 1) g.itemDecorations(Minecraft.getInstance().font, stack, x, y, amount(s.amount()));
			itemHit(x, y, s.id(), s.chance());
		}

		private void itemHit(int x, int y, String id) {
			itemHit(x, y, id, "");
		}

		private void itemHit(int x, int y, String id, String chance) {
			String key = chance.isEmpty() ? id : id + "\u0000" + chance;
			hits.add(new Hit(x, y, 16, 16, () -> show(id, false), () -> show(id, true), key));
		}

		private void tooltip(GuiGraphicsExtractor g, Font font, String key, int mx, int my) {
			int sep = key.indexOf('\u0000');
			String id = sep < 0 ? key : key.substring(0, sep);
			ItemStack stack = PetStats.isPet(id) ? SkyItems.pet(id, clampLevel(id)) : SkyItems.stack(id);
			List<Component> lines = new ArrayList<>(Screen.getTooltipFromItem(Minecraft.getInstance(), stack));
			if (sep >= 0) lines.add(RawText.fromLegacy("§8Chance: §e" + key.substring(sep + 1), '§'));
			if (StashTracker.enabled()) lines.add(RawText.fromLegacy(owned(id), '§'));
			lines.add(RawText.fromLegacy("§8R recipe · U uses", '§'));
			g.setComponentTooltipForNextFrame(Minecraft.getInstance().font, lines, mx, my);
		}

		private static String owned(String id) {
			if (id.equals(NeuData.COINS)) return "§7Purse: §6" + String.format("%,d", StashTracker.owned(id));
			var where = StashTracker.stash().where(id);
			if (where.isEmpty()) return "§7Owned: §c0";
			StringBuilder out = new StringBuilder("§7Owned: §e").append(String.format("%,d", StashTracker.owned(id)));
			if (where.size() > 1 || !where.containsKey(Stash.INVENTORY)) {
				StringJoiner parts = new StringJoiner(" · ", " §8(", ")");
				where.forEach((source, n) -> parts.add(source + " " + String.format("%,d", n)));
				out.append(parts);
			}
			return out.toString();
		}

		private String hoveredItem(double mx, double my) {
			for (Hit h : hits) if (h.item != null && h.contains(mx, my)) return h.item.split("\u0000")[0];
			Slot slot = acc().loki$slotAt(mx, my);
			if (slot == null || slot.getItem().isEmpty()) return null;
			ItemStack stack = slot.getItem();
			String id = SkyItems.idOf(stack);
			if ("PET".equals(id)) id = ownPet(stack);
			if (id == null) id = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().toUpperCase(Locale.ROOT);
			return NeuRepo.CODEX.item(id) != null ? id : null;
		}

		private static String ownPet(ItemStack stack) {
			try {
				var info = JsonParser.parseString(stack.get(DataComponents.CUSTOM_DATA).copyTag().getStringOr("petInfo", "{}")).getAsJsonObject();
				String type = info.get("type").getAsString();
				int rarity = List.of(PetLeveling.RARITIES).indexOf(info.get("tier").getAsString());
				if (rarity < 0) return null;
				petLevel = PetLeveling.level(type, rarity, info.has("exp") ? info.get("exp").getAsDouble() : 0);
				return type + ";" + rarity;
			} catch (RuntimeException e) {
				return null;
			}
		}

		boolean click(MouseButtonEvent e) {
			double mx = e.x(), my = e.y();
			if (prompt != null) {
				if (Mouse.left(e)) for (Hit h : promptHits) if (h.contains(mx, my)) h.left.run();
				return false;
			}
			boolean onField = list != null && search.isMouseOver(mx, my);
			if (!onField) search.setFocused(false);
			for (Hit h : hits) {
				if (!h.contains(mx, my)) continue;
				Runnable action = Mouse.right(e) && h.right != null ? h.right : h.left;
				if (action != null && (Mouse.left(e) || Mouse.right(e))) action.run();
				return false;
			}
			return !inside(list, mx, my) && !inside(recipe, mx, my);
		}

		boolean scroll(double mx, double my, double amount) {
			if (amount == 0) return true;
			if (inside(list, mx, my)) {
				turn(amount > 0 ? -1 : 1);
				return false;
			}
			if (inside(recipe, mx, my) && focus == null && StashTracker.enabled() && (chronicle && boardTab == 1 || workbench())) {
				pinsScroll += amount > 0 ? -20 : 20;
				return false;
			}
			if (inside(recipe, mx, my) && focus == null && chronicle) {
				chronicleScroll += amount > 0 ? -20 : 20;
				return false;
			}
			if (focus != null && petBox != null && inside(petBox, mx, my)) {
				petScroll += amount > 0 ? -20 : 20;
				return false;
			}
			if (focus != null && levelBox != null && inside(levelBox, mx, my)) {
				levelScroll += amount > 0 ? -20 : 20;
				return false;
			}
			if (focus != null && treeMax > 0 && inside(treeBox, mx, my)) {
				treeScroll += amount > 0 ? -ROW * 2 : ROW * 2;
				return false;
			}
			if (inside(recipe, mx, my) && focus != null && obtainMax > 0) {
				obtainScroll += amount > 0 ? -20 : 20;
				return false;
			}
			if (inside(recipe, mx, my) && focus != null) {
				focus = focus.with(focus.tab, focus.index + (amount > 0 ? -1 : 1));
				if (focus.index < 0) focus = focus.with(focus.tab, 0);
				return false;
			}
			return true;
		}

		boolean key(KeyEvent e) {
			if (prompt != null) {
				Runnable yes = promptYes;
				if (e.isEscape() || e.isConfirmation()) closePrompt();
				if (e.isConfirmation()) yes.run();
				return false;
			}
			if (search.isFocused()) {
				if (e.isEscape() || e.isConfirmation()) {
					search.setFocused(false);
					return false;
				}
				search.keyPressed(e);
				return false;
			}
			boolean recipeKey = CodexPanel.recipeKey.matches(e), usesKey = CodexPanel.usesKey.matches(e), favoriteKey = CodexPanel.favoriteKey.matches(e);
			boolean pinKey = StashTracker.enabled() && CodexPanel.pinKey.matches(e);
			if (!recipeKey && !usesKey && !favoriteKey && !pinKey) return true;
			Minecraft mc = Minecraft.getInstance();
			double mx = mc.mouseHandler.getScaledXPos(mc.getWindow()), my = mc.mouseHandler.getScaledYPos(mc.getWindow());
			String id = hoveredItem(mx, my);
			if (id == null) return true;
			if (pinKey) return !togglePinOf(id);
			if (favoriteKey) toggleFavorite(id);
			else show(id, usesKey);
			return false;
		}

		private static boolean inside(Box b, double mx, double my) {
			return b != null && mx >= b.x && mx < b.x + b.w && my >= b.y && my < b.y + b.h;
		}
	}

	private static float opacity() {
		return LokiClient.CONFIG.inventory.codexOpacity / 100f;
	}

	private static void copy(long amount, String name) {
		Minecraft.getInstance().keyboardHandler.setClipboard(Long.toString(amount));
		Toasts.show("§7Copied §e" + amount + " §7for §f" + name, false);
	}

	private static List<String> favorites() {
		return LokiClient.CONFIG.inventory.codexFavorites;
	}

	private static boolean togglePinOf(String id) {
		Codex codex = NeuRepo.CODEX;
		Recipe r = focus != null && !focus.uses && id.equals(focus.id) ? shownRecipe : null;
		if (r == null) r = codex.recipes(id).stream().filter(Codex::plannable).findFirst().orElse(null);
		if (r == null) {
			Toasts.show("§7No recipe to pin for §f" + codex.name(id), false);
			return true;
		}
		String key = codex.pinKey(r);
		StashTracker.togglePin(key);
		boolean on = StashTracker.pinned(key);
		Toasts.show((on ? "§6Pinned §f" : "§7Unpinned §f") + codex.name(id) + (on && r.type() != Type.CRAFTING ? " §8(" + typeName(r.type()) + ")" : ""), SkyItems.stack(id), on ? Toasts.Sound.CHIME : Toasts.Sound.NONE);
		return true;
	}

	private static void toggleFavorite(String id) {
		if (!favorites().remove(id)) favorites().add(id);
		LokiClient.CONFIG.save();
	}

	private static boolean codex() {
		return LokiClient.CONFIG.inventory.codex && !NeuRepo.CODEX.isEmpty();
	}

	private static void show(String id, boolean uses) {
		wikiTab = false;
		LokiClient.CONFIG.inventory.hideChronicle = false;
		if (focus != null && focus.id.equals(id) && focus.uses == uses) return;
		if (focus != null) history.push(focus);
		while (history.size() > 50) history.removeLast();
		focus = new Focus(id, uses, null, 0);
	}

	private static void back() {
		focus = history.isEmpty() ? null : history.pop();
	}

	private static int clampLevel(String petId) {
		petLevel = Math.clamp(petLevel, PetStats.minLevel(petId), PetStats.maxLevel(petId));
		return petLevel;
	}

	private static final Map<ItemStack, Boolean> SUPERCRAFT = new java.util.WeakHashMap<>();

	private static void supercraft(GuiGraphicsExtractor g, AbstractContainerScreen<?> screen) {
		ContainerScreenAccessor acc = (ContainerScreenAccessor) screen;
		for (Slot slot : screen.getMenu().slots) {
			if (slot.container instanceof net.minecraft.world.entity.player.Inventory || slot.getItem().isEmpty()) continue;
			if (!SUPERCRAFT.computeIfAbsent(slot.getItem(), s -> NeuData.strip(RawText.toLegacy(s.getHoverName())).contains("Supercraft"))) continue;
			int x = acc.loki$left() + slot.x, y = acc.loki$top() + slot.y;
			int alpha = Theme.menuMotion() ? (int) (110 + 110 * Math.sin(System.currentTimeMillis() / 250.0)) : 180;
			int gold = alpha << 24 | 0xFFC94C;
			g.fill(x - 2, y - 2, x + 18, y, gold);
			g.fill(x - 2, y + 16, x + 18, y + 18, gold);
			g.fill(x - 2, y, x, y + 16, gold);
			g.fill(x + 16, y, x + 18, y + 16, gold);
			g.fill(x, y, x + 16, y + 16, alpha / 3 << 24 | 0xFFD24A);
		}
	}

	private static void viewRecipe(String id) {
		if (id.matches("[A-Za-z0-9_;:\\-]{1,64}")) HypixelCommands.sendToServer("viewrecipe " + NeuData.hypixelId(id));
	}

	public static boolean available() {
		return codex();
	}

	public static void open(String id) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return;
		show(id, false);
		opening = true;
		if (!(mc.gui.screen() instanceof AbstractContainerScreen<?>)) mc.gui.setScreen(new InventoryScreen(mc.player));
		else opening = false;
	}

	public static void openBoard(boolean crafts) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return;
		boardTab = crafts ? 1 : 0;
		LokiClient.CONFIG.inventory.hideChronicle = false;
		LokiClient.CONFIG.inventory.hideCodex = false;
		if (mc.gui.screen() instanceof AbstractContainerScreen<?> && !(mc.gui.screen() instanceof InventoryScreen)) mc.player.closeContainer();
		mc.gui.setScreen(new InventoryScreen(mc.player));
	}

	private static String typeIcon(Type t) {
		return switch (t) {
			case CRAFTING -> "codex_crafting";
			case FORGE -> "codex_forge";
			case NPC_SHOP -> "codex_npc";
			case TRADE -> "menu_trades";
			case KAT -> "menu_pets";
			case DROPS -> "codex_drops";
		};
	}

	private static String typeName(Type t) {
		return switch (t) {
			case CRAFTING -> "Crafting";
			case FORGE -> "Forge";
			case NPC_SHOP -> "NPC Shop";
			case TRADE -> "Trade";
			case KAT -> "Kat (pet upgrade)";
			case DROPS -> "Drops";
		};
	}

	private static int nameColor(String id) {
		NeuData.Item item = NeuRepo.CODEX.item(id);
		if (item == null) return Theme.WHITE;
		String n = item.name();
		for (int i = 0; i + 1 < n.length(); i++) {
			int code = n.charAt(i) == '§' ? Character.digit(n.charAt(i + 1), 16) : -1;
			if (code >= 0) return 0xFF000000 | CODES[code];
		}
		return Theme.WHITE;
	}

	static String amount(double v) {
		if (v >= 1_000_000) return trim(v / 1_000_000) + "M";
		if (v >= 10_000) return trim(v / 1000) + "k";
		if (v == Math.rint(v)) return String.valueOf((long) v);
		return trim(v);
	}

	private static String trim(double v) {
		String s = String.format(Locale.ROOT, "%.1f", v);
		return s.endsWith(".0") ? s.substring(0, s.length() - 2) : s;
	}

	private CodexPanel() {}
}
