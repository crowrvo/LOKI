package br.com.crowrvo.loki.viewer.ui;

import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.prices.domain.Prices;
import br.com.crowrvo.loki.codex.domain.Codex;
import br.com.crowrvo.loki.prices.infra.PriceRepo;
import br.com.crowrvo.loki.codex.domain.PetLeveling;
import br.com.crowrvo.loki.profiles.ui.ProfilesScreen;
import br.com.crowrvo.loki.codex.infra.NeuRepo;
import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.codex.infra.SkyItems;
import br.com.crowrvo.loki.viewer.domain.Bestiary;
import br.com.crowrvo.loki.viewer.domain.Collections;
import br.com.crowrvo.loki.viewer.domain.MissingAccessories;
import br.com.crowrvo.loki.shared.ui.Theme;
import br.com.crowrvo.loki.viewer.domain.SkyLevels.Level;
import br.com.crowrvo.loki.viewer.domain.PvWorth;
import br.com.crowrvo.loki.viewer.domain.SkyPlayer.Floor;
import br.com.crowrvo.loki.viewer.domain.SkyPlayer;
import br.com.crowrvo.loki.viewer.infra.PvItems;
import br.com.crowrvo.loki.viewer.infra.PvApi;
import br.com.crowrvo.loki.viewer.infra.CollectionsRepo;
import br.com.crowrvo.loki.viewer.domain.SkyPlayer.Stat;
import br.com.crowrvo.loki.viewer.domain.SkyPlayer.Profile;
import br.com.crowrvo.loki.viewer.domain.SkyPlayer.Pet;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletionException;
import java.util.function.Consumer;

public final class ViewerScreen extends Screen {
	private static final int MAX_W = 580, MAX_H = 330, LEFT_W = 112, TAB_H = 16, CELL = 20;
	private static final int GREEN = 0xFF55FF55, RED = 0xFFFF5555;

	private enum Page {
		OVERVIEW("Overview"), NETWORTH("Networth"), GEAR("Gear"), INVENTORIES("Inventories"), ACCESSORIES("Accessories"), PETS("Pets"), SKILLS("Skills"),
		DUNGEONS("Dungeons"), SLAYERS("Slayers"), COLLECTIONS("Collections"), BESTIARY("Bestiary"), MISC("Other");

		final String label;

		Page(String label) {
			this.label = label;
		}
	}

	private static final class Side {
		final String query;
		PvApi.Result result;
		String error;
		int profile = -1;
		ResolvableProfile face;
		final Map<String, List<PvItems.Item>> bags = new HashMap<>();

		Side(String query) {
			this.query = query;
		}

		Profile current() {
			if (result == null || profile < 0 || profile >= result.player().profiles().size()) return null;
			return result.player().profiles().get(profile);
		}

		List<PvItems.Item> bag(String name, String data) {
			return bags.computeIfAbsent(profile + "/" + name, k -> PvItems.decode(data));
		}

		void select(int index) {
			profile = index;
		}

		Doll doll;
		int dollProfile = -2;

		Doll doll() {
			Profile p = current();
			if (p == null || result == null) return null;
			if (dollProfile != profile) {
				dollProfile = profile;
				doll = Doll.of(result.uuid(), result.name(), bag("armor", p.armor()).stream().map(PvItems.Item::stack).toList());
			}
			return doll;
		}

		final Map<String, List<PvWorth.Named>> pieces = new HashMap<>();
		PvWorth worth;
		Object worthKey;

		PvWorth worth() {
			Profile p = current();
			if (p == null) return null;
			Prices prices = PriceRepo.prices();
			if (prices.bazaarAt() == 0 && prices.binAt() == 0) return null;
			Object key = List.of(profile, prices.bazaarAt(), prices.binAt());
			if (!key.equals(worthKey)) {
				worthKey = key;
				worth = PvWorth.of(p, prices, PvItems.upgrades(), data -> data == null ? List.of() : pieces.computeIfAbsent(data, d -> PvItems.decode(d).stream()
						.filter(i -> !i.empty()).map(i -> new PvWorth.Named(RawText.fromLegacy(i.name(), '§').getString(), i.piece())).toList()), 12);
			}
			return worth;
		}
	}

	private record Hit(int x, int y, int w, int h, Runnable action) {
		boolean contains(double mx, double my) {
			return mx >= x && my >= y && mx < x + w && my < y + h;
		}
	}

	private final Side main;
	private Side other;
	private Page page = Page.OVERVIEW;
	private String bag = "Inventory";
	private final Map<Page, Integer> scrolls = new HashMap<>();
	private final List<Hit> hits = new ArrayList<>();
	private EditBox compare;
	private int contentTop, contentBottom, contentH;
	private boolean clipping;
	private int[] dollBox;
	private boolean turning;

	private ViewerScreen(String query) {
		super(Minecraft.getInstance(), Theme.font(), Component.literal("Profile Viewer"));
		main = load(query, null);
	}

	public static void open(String player) {
		LokiClient.openScreen(new ViewerScreen(player));
	}

	private Side load(String query, Consumer<Side> done) {
		Side side = new Side(query);
		PvApi.load(query).whenComplete((r, e) -> Minecraft.getInstance().execute(() -> {
			if (e != null) {
				Throwable cause = e instanceof CompletionException && e.getCause() != null ? e.getCause() : e;
				side.error = cause instanceof IllegalStateException ? cause.getMessage() : "Could not reach the runes (" + cause.getClass().getSimpleName() + ")";
				return;
			}
			side.result = r;
			side.face = ResolvableProfile.createUnresolved(r.uuid());
			Profile selected = r.player().selected();
			side.select(selected == null ? -1 : r.player().profiles().indexOf(selected));
			if (done != null) done.accept(side);
		}));
		return side;
	}

	@Override
	protected void init() {
		String value = compare != null ? compare.getValue() : "";
		compare = new EditBox(font, 0, 0, 80, 10, Component.literal("Compare"));
		compare.setBordered(false);
		compare.setMaxLength(16);
		compare.setHint(Component.literal("Compare with…").withStyle(ChatFormatting.DARK_GRAY));
		compare.setValue(value);
		compare.setVisible(false);
		addRenderableWidget(compare);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		int mx = mouseX, my = mouseY;
		hits.clear();
		Font font = Theme.font();
		int sw = g.guiWidth(), sh = g.guiHeight();
		g.fill(0, 0, sw, sh, 0xA0000000);
		int w = Math.min(MAX_W, sw - 8), h = Math.min(MAX_H, sh - 8), x = (sw - w) / 2, y = (sh - h) / 2;
		Theme.panel(g, x, y, w, h);
		int e = Theme.PANEL_BORDER;
		Component notice = legacy("§8Data: Hypixel Public API. LOKI is not affiliated with or endorsed by Hypixel.");
		if (y + h + 10 <= sh) g.text(font, notice, (sw - font.width(notice)) / 2, y + h + 1, Theme.WHITE, true);

		if (main.result == null) {
			compare.setVisible(false);
			String text = main.error != null ? "§c" + main.error : "§7Reading the sagas of §e" + main.query + "§7…";
			centered(g, font, legacy(text), x + w / 2, y + h / 2 - 4);
			return;
		}
		Profile p = main.current();
		left(g, font, p, x + e, y + e, h - 2 * e, mx, my);
		int rx = x + e + LEFT_W + 8, rw = x + w - e - rx;
		int ry = header(g, font, rx, y + e, rw, mx, my);
		contentTop = ry + 4;
		contentBottom = y + h - e;
		Theme.inset(g, rx - 4, contentTop - 4, rw + 8, contentBottom - contentTop + 4);
		if (p == null) {
			g.text(font, legacy("§7No SkyBlock profiles."), rx + 4, contentTop + 4, Theme.WHITE, true);
			super.extractRenderState(g, mouseX, mouseY, a);
			return;
		}
		int scroll = scrolls.getOrDefault(page, 0);
		g.enableScissor(rx - 2, contentTop - 2, rx + rw + 2, contentBottom - 2);
		boolean inside = my >= contentTop && my < contentBottom - 2;
		int cmx = inside ? mx : -1000, cmy = inside ? my : -1000;
		int start = contentTop + 4 - scroll;
		clipping = true;
		int end = switch (page) {
			case OVERVIEW -> overview(g, font, p, rx + 6, start, rw - 12, cmx, cmy);
			case NETWORTH -> networth(g, font, p, rx + 6, start, rw - 12, cmx, cmy);
			case GEAR -> gear(g, font, p, rx + 6, start, rw - 12, cmx, cmy);
			case INVENTORIES -> inventories(g, font, p, rx + 6, start, rw - 12, cmx, cmy);
			case ACCESSORIES -> accessories(g, font, p, rx + 6, start, rw - 12, cmx, cmy);
			case PETS -> pets(g, font, p, rx + 6, start, rw - 12, cmx, cmy);
			case SKILLS -> skills(g, font, p, rx + 6, start, rw - 12, cmx, cmy);
			case DUNGEONS -> dungeons(g, font, p, rx + 6, start, rw - 12, cmx, cmy);
			case SLAYERS -> slayers(g, font, p, rx + 6, start, rw - 12, cmx, cmy);
			case COLLECTIONS -> collections(g, font, p, rx + 6, start, rw - 12, cmx, cmy);
			case BESTIARY -> bestiary(g, font, p, rx + 6, start, rw - 12, cmx, cmy);
			case MISC -> misc(g, font, p, rx + 6, start, rw - 12, cmx, cmy);
		};
		clipping = false;
		g.disableScissor();
		contentH = end + scroll - contentTop;
		int view = contentBottom - contentTop - 4;
		if (contentH > view) {
			int barH = Math.max(14, view * view / contentH);
			int barY = contentTop + (int) ((long) (view - barH) * scroll / Math.max(1, contentH - view));
			g.fill(rx + rw + 1, barY, rx + rw + 3, barY + barH, Theme.GOLD_FILL);
		}
		super.extractRenderState(g, mouseX, mouseY, a);
	}

	private void hit(Hit hit) {
		if (clipping && (hit.y < contentTop - 2 || hit.y + hit.h > contentBottom - 2)) return;
		hits.add(hit);
	}

	private Profile rival() {
		return other == null ? null : other.current();
	}

	private void left(GuiGraphicsExtractor g, Font font, Profile p, int x, int y, int h, int mx, int my) {
		Theme.inset(g, x, y, LEFT_W, h);
		int cx = x + LEFT_W / 2;
		Theme.frame(g, cx - 20, y + 6, 40, 40);
		if (main.face != null) PlayerFaceExtractor.extractRenderState(g, main.face, cx - 16, y + 10, 32);
		int ty = y + 50;
		centered(g, font, Theme.title("§6" + main.result.name()), cx, ty);
		ty += 12;
		if (p != null) {
			centered(g, font, legacy(modeColor(p.mode()) + p.name() + (p.mode().equals("normal") ? "" : " §8(" + p.mode() + ")")), cx, ty);
			ty += 11;
			centered(g, font, legacy(String.format(Locale.ROOT, "§7Level §b%d", (int) p.skyblockLevel())), cx, ty);
			ty += 11;
			PvWorth w = main.worth();
			if (w != null) {
				centered(g, font, legacy("§7Networth §6" + compact(w.total()) + (w.partial() ? "§8+" : "")), cx, ty);
				ty += 11;
			}
		}
		ty += 6;
		int tabH = Math.clamp((y + h - 4 - ty) / Page.values().length, 12, TAB_H), pad = (tabH - 2 - 8) / 2;
		for (Page pg : Page.values()) {
			if (ty + tabH > y + h - 2) break;
			boolean hover = inside(mx, my, x + 6, ty, LEFT_W - 12, tabH - 2), current = pg == page;
			Theme.button(g, x + 6, ty, LEFT_W - 12, tabH - 2, hover, current);
			if (current) Theme.gem(g, x + 11, ty + pad, Theme.EMERALD);
			g.text(font, Theme.title(Component.literal(pg.label)), x + (current ? 22 : 12), ty + pad, current ? Theme.YELLOW : Theme.WHITE, true);
			hit(new Hit(x + 6, ty, LEFT_W - 12, tabH - 2, () -> page = pg));
			ty += tabH;
		}
	}

	private int header(GuiGraphicsExtractor g, Font font, int x, int y, int w, int mx, int my) {
		int compareW = 96;
		profileTabs(g, font, main, x, y, w - compareW - 6, mx, my, false);
		int cx = x + w - compareW;
		if (other == null) {
			Theme.field(g, cx, y, compareW, Theme.FIELD_H);
			compare.setVisible(true);
			compare.setX(cx + 6);
			compare.setY(y + 5);
			compare.setWidth(compareW - 12);
		} else {
			compare.setVisible(false);
			String name = other.result != null ? other.result.name() : other.error != null ? "§c" + other.error : "§7" + other.query + "…";
			Component label = fit(font, "§7vs §e" + name, compareW - 18);
			boolean hover = inside(mx, my, cx, y, compareW, TAB_H);
			Theme.button(g, cx, y, compareW, TAB_H, hover, true);
			g.text(font, label, cx + 5, y + 4, Theme.WHITE, true);
			g.text(font, "✕", cx + compareW - 10, y + 4, hover ? Theme.RED : Theme.GRAY, true);
			hit(new Hit(cx, y, compareW, TAB_H, () -> other = null));
		}
		int ny = y + TAB_H + 4;
		if (other != null && other.result != null) {
			profileTabs(g, font, other, x, ny, w, mx, my, true);
			ny += TAB_H + 4;
		}
		return ny;
	}

	private void profileTabs(GuiGraphicsExtractor g, Font font, Side side, int x, int y, int w, int mx, int my, boolean rival) {
		List<Profile> profiles = side.result.player().profiles();
		int tx = x;
		if (rival) {
			Component vs = legacy("§7vs");
			g.text(font, vs, tx, y + 4, Theme.WHITE, true);
			tx += font.width(vs) + 4;
		}
		for (int i = 0; i < profiles.size(); i++) {
			Profile p = profiles.get(i);
			Component label = legacy((p.selected() ? "§e★ " : "") + modeColor(p.mode()) + p.name());
			int tw = font.width(label) + 12;
			if (tx + tw > x + w) break;
			boolean hover = inside(mx, my, tx, y, tw, TAB_H);
			Theme.button(g, tx, y, tw, TAB_H, hover, i == side.profile);
			g.text(font, label, tx + 6, y + 4, Theme.WHITE, true);
			int index = i;
			hit(new Hit(tx, y, tw, TAB_H, () -> side.select(index)));
			tx += tw + 3;
		}
	}

	private int heading(GuiGraphicsExtractor g, Font font, String text, int x, int y, int w) {
		g.text(font, Theme.title("§6" + text), x, y + 2, Theme.WHITE, true);
		g.fill(x, y + 12, x + w, y + 13, 0x40C99A2E);
		return y + 19;
	}

	private int overview(GuiGraphicsExtractor g, Font font, Profile p, int x, int y, int w, int mx, int my) {
		Profile r = rival();
		long now = System.currentTimeMillis();
		y = heading(g, font, r == null ? "Summary" : "Summary  §7" + main.result.name() + " §8vs §7" + other.result.name(), x, y, w);
		List<Stat> mine = p.summary(now), theirs = r == null ? List.of() : r.summary(now);
		int valueX = x + w * 5 / 10, rivalX = x + w * 3 / 4;
		PvWorth mw = main.worth(), tw = r == null ? null : other.worth();
		if (mw != null) {
			g.text(font, legacy("§7Networth"), x, y, Theme.WHITE, true);
			g.text(font, legacy("§6" + compact(mw.total())), valueX, y, Theme.WHITE, true);
			if (tw != null) {
				g.text(font, compact(tw.total()), rivalX, y, Theme.GRAY, true);
				diff(g, font, mw.total() - tw.total(), x + w, y);
			}
			y += 12;
		}
		for (Stat s : mine) {
			g.text(font, legacy("§7" + s.label()), x, y, Theme.WHITE, true);
			g.text(font, s.text(), valueX, y, Theme.WHITE, true);
			Stat t = find(theirs, s.label());
			if (t != null) {
				g.text(font, t.text(), rivalX, y, Theme.GRAY, true);
				diff(g, font, s.value() - t.value(), x + w, y);
			}
			y += 12;
		}
		if (p.pet() != null) {
			y += 4;
			Pet pet = p.pet();
			g.item(petStack(pet), x, y);
			g.text(font, legacy("§7Active pet " + petName(pet)), x + 20, y + 4, Theme.WHITE, true);
			petTooltip(g, pet, x, y, mx, my);
			y += 20;
		}
		if (p.accessories().power() != null) {
			g.text(font, legacy("§7Power §e" + title(p.accessories().power()) + " §8(" + p.accessories().powers() + " unlocked)"), x, y, Theme.WHITE, true);
			y += 12;
		}
		return y;
	}

	private int networth(GuiGraphicsExtractor g, Font font, Profile p, int x, int y, int w, int mx, int my) {
		PvWorth mine = main.worth();
		if (mine == null) return apiOff(g, font, x, y, "Prices are still loading…");
		PvWorth theirs = rival() == null ? null : other.worth();
		y = heading(g, font, "Networth  §6" + compact(mine.total()) + (theirs != null ? "  §8vs §7" + compact(theirs.total()) : ""), x, y, w);
		if (mine.partial()) y = line(g, font, x, y, "§8Some APIs are off: the real value is higher.");
		List<Map.Entry<String, Double>> cats = new ArrayList<>(mine.categories().entrySet());
		cats.sort(Map.Entry.<String, Double>comparingByValue().reversed());
		int barX = x + 90, barW = Math.max(20, w - 90 - 110);
		for (var e : cats) {
			double share = mine.total() <= 0 ? 0 : e.getValue() / mine.total();
			g.text(font, legacy("§7" + e.getKey()), x, y, Theme.WHITE, true);
			g.fill(barX, y + 3, barX + barW, y + 6, Theme.TRACK);
			g.fill(barX, y + 3, barX + (int) Math.round(barW * share), y + 6, Theme.GOLD_FILL);
			String value = compact(e.getValue());
			g.text(font, legacy("§6" + value), barX + barW + 6, y, Theme.WHITE, true);
			if (theirs != null) diff(g, font, e.getValue() - theirs.categories().getOrDefault(e.getKey(), 0.0), x + w, y);
			if (inside(mx, my, x, y - 1, w, 11)) tooltip(g, mx, my, "§6" + e.getKey(), String.format(Locale.ROOT, "§7%,d coins §8(%.1f%%)", Math.round(e.getValue()), share * 100));
			y += 12;
		}
		y += 4;
		y = heading(g, font, "Most valuable", x, y, w);
		for (PvWorth.Top t : mine.top()) {
			g.text(font, fit(font, "§f" + t.name(), w - 120), x, y, Theme.WHITE, true);
			g.text(font, legacy("§8" + t.category()), x + w - 110, y, Theme.WHITE, true);
			String value = compact(t.value());
			g.text(font, legacy("§6" + value), x + w - font.width(value), y, Theme.WHITE, true);
			if (inside(mx, my, x, y - 1, w, 11) && !t.parts().isEmpty()) {
				List<String> lines = new ArrayList<>();
				lines.add("§f" + t.name());
				t.parts().forEach((part, v) -> lines.add(String.format(Locale.ROOT, "§7%s: §6%s", part, compact(v))));
				tooltip(g, mx, my, lines.toArray(String[]::new));
			}
			y += 12;
		}
		y += 4;
		g.text(font, fit(font, "§8Bazaar instant sell and lowest BIN; stars, reforges and essence upgrades not counted.", w), x, y, Theme.WHITE, true);
		return y + 12;
	}

	private static Stat find(List<Stat> stats, String label) {
		for (Stat s : stats) if (s.label().equals(label)) return s;
		return null;
	}

	private static void diff(GuiGraphicsExtractor g, Font font, double d, int right, int y) {
		if (Math.abs(d) < 0.005) return;
		String text = (d > 0 ? "+" : "-") + compact(Math.abs(d));
		g.text(font, text, right - font.width(text), y, d > 0 ? GREEN : RED, true);
	}

	private int gear(GuiGraphicsExtractor g, Font font, Profile p, int x, int y, int w, int mx, int my) {
		Doll doll = main.doll();
		int top = y;
		if (doll != null) {
			int dw = 90, dh = 130, dx = w >= 300 ? x + w - dw : x + (w - dw) / 2, dy = y;
			if (w < 300) y += dh + 6;
			Theme.inset(g, dx, dy, dw, dh);
			doll.draw(g, dx + 2, dy + 2, dx + dw - 2, dy + dh - 2);
			dollBox = new int[]{dx, dy, dw, dh};
			g.text(font, legacy("§8drag to turn"), dx + (dw - font.width("drag to turn")) / 2, dy + dh + 2, Theme.WHITE, true);
		}
		if (!p.inventoryApi() && p.armor() == null) return Math.max(apiOff(g, font, x, y, "Inventory API off"), top + 146);
		y = heading(g, font, "Armor", x, y, w >= 300 && doll != null ? w - 100 : w);
		y = row(g, main.bag("armor", p.armor()).reversed(), x, y, 4, mx, my) + 6;
		y = heading(g, font, "Equipment", x, y, w);
		y = row(g, main.bag("equipment", p.equipment()), x, y, 4, mx, my) + 6;
		SkyPlayer.Bag inv = bag(p, "Inventory");
		if (inv != null) {
			y = heading(g, font, "Hotbar", x, y, w);
			List<PvItems.Item> items = main.bag(inv.name(), inv.data());
			y = row(g, items.subList(0, Math.min(9, items.size())), x, y, 9, mx, my) + 6;
		}
		return Math.max(y, doll != null && w >= 300 ? top + 146 : y);
	}

	private static SkyPlayer.Bag bag(Profile p, String name) {
		for (SkyPlayer.Bag b : p.bags()) if (b.name().equals(name)) return b;
		return null;
	}

	private int row(GuiGraphicsExtractor g, List<PvItems.Item> items, int x, int y, int n, int mx, int my) {
		for (int i = 0; i < n; i++) {
			int sx = x + 1 + i * CELL;
			Theme.slot(g, sx, y + 1);
			if (i < items.size()) item(g, items.get(i), sx, y + 1, mx, my);
		}
		return y + CELL;
	}

	private void item(GuiGraphicsExtractor g, PvItems.Item item, int x, int y, int mx, int my) {
		if (item.empty()) return;
		g.item(item.stack(), x, y);
		if (item.count() > 1) g.itemDecorations(Minecraft.getInstance().font, item.stack(), x, y, String.valueOf(item.count()));
		if (inside(mx, my, x - 1, y - 1, 18, 18)) {
			List<Component> tip = new ArrayList<>();
			tip.add(legacy(item.name()));
			for (String line : item.lore()) tip.add(legacy(line));
			g.setComponentTooltipForNextFrame(Minecraft.getInstance().font, tip, mx, my);
		}
	}

	private int inventories(GuiGraphicsExtractor g, Font font, Profile p, int x, int y, int w, int mx, int my) {
		if (!p.inventoryApi()) return apiOff(g, font, x, y, "Inventory API off");
		int bx = x;
		List<String> names = new ArrayList<>();
		for (SkyPlayer.Bag b : p.bags()) names.add(b.name());
		if (!p.sacks().isEmpty()) names.add("Sacks");
		if (!names.contains(bag)) bag = names.getFirst();
		for (String name : names) {
			String label = name.startsWith("Backpack ") ? "BP " + name.substring(9) : name;
			int tw = font.width(label) + 10;
			if (bx + tw > x + w) {
				bx = x;
				y += TAB_H + 2;
			}
			boolean hover = inside(mx, my, bx, y, tw, TAB_H - 2);
			Theme.button(g, bx, y, tw, TAB_H - 2, hover, name.equals(bag));
			g.text(font, label, bx + 5, y + 3, name.equals(bag) ? Theme.YELLOW : Theme.WHITE, true);
			hit(new Hit(bx, y, tw, TAB_H - 2, () -> bag = name));
			bx += tw + 2;
		}
		y += TAB_H + 6;
		int cols = Math.max(1, Math.min(9, (w - 2) / CELL));
		if (bag.equals("Sacks")) {
			int i = 0;
			for (var e : p.sacks().entrySet()) {
				int sx = x + 1 + i % cols * CELL, sy = y + 1 + i / cols * CELL;
				Theme.slot(g, sx, sy);
				ItemStack stack = SkyItems.stack(e.getKey());
				g.item(stack, sx, sy);
				g.itemDecorations(Minecraft.getInstance().font, stack, sx, sy, compact(e.getValue()));
				if (inside(mx, my, sx - 1, sy - 1, 18, 18))
					tooltip(g, mx, my, "§f" + stack.getHoverName().getString(), String.format(Locale.ROOT, "§7In sacks: §e%,d", e.getValue()));
				i++;
			}
			return y + (i + cols - 1) / cols * CELL;
		}
		SkyPlayer.Bag b = bag(p, bag);
		List<PvItems.Item> items = b == null ? List.of() : main.bag(b.name(), b.data());
		int n = bag.equals("Inventory") ? Math.min(36, items.size()) : items.size();
		int offset = bag.equals("Inventory") ? 9 : 0;
		for (int i = 0; i < n; i++) {
			int slot = bag.equals("Inventory") ? (i + offset) % 36 : i;
			int sx = x + 1 + i % cols * CELL, sy = y + 1 + i / cols * CELL + (bag.equals("Inventory") && i >= 27 ? 4 : 0);
			Theme.slot(g, sx, sy);
			if (slot < items.size()) item(g, items.get(slot), sx, sy, mx, my);
		}
		return y + (n + cols - 1) / cols * CELL + 4;
	}

	private static Codex candidatesFor;
	private static List<MissingAccessories.Candidate> candidates = List.of();
	private static MissingAccessories.Rules rules;
	private Object missingKey;
	private List<MissingAccessories.Missing> missing = List.of();

	private List<MissingAccessories.Missing> missing(Profile p) {
		Codex codex = NeuRepo.CODEX;
		if (codex != candidatesFor) {
			candidatesFor = codex;
			List<MissingAccessories.Candidate> list = new ArrayList<>();
			for (String id : codex.search("", Codex.Kind.ACCESSORY)) {
				var item = codex.item(id);
				if (item != null) list.add(new MissingAccessories.Candidate(id, RawText.fromLegacy(item.name(), '§').getString(), Codex.rarity(item)));
			}
			candidates = List.copyOf(list);
			rules = null;
		}
		if (rules == null) {
			String misc = NeuRepo.constant("misc");
			rules = misc == null ? MissingAccessories.Rules.NONE : MissingAccessories.Rules.parse(misc);
		}
		Prices prices = PriceRepo.prices();
		Object key = List.of(main.profile, prices.bazaarAt(), prices.binAt(), candidates.size());
		if (!key.equals(missingKey)) {
			missingKey = key;
			SkyPlayer.Bag bag = bag(p, "Accessory Bag");
			java.util.Set<String> owned = new java.util.HashSet<>();
			if (bag != null) for (PvItems.Item i : main.bag(bag.name(), bag.data())) if (!i.empty()) owned.add(i.id());
			missing = MissingAccessories.find(owned, candidates, rules, id -> {
				Prices.Quote q = prices.quote(id);
				return q == null ? 0 : q.buy();
			});
		}
		return missing;
	}

	private int accessories(GuiGraphicsExtractor g, Font font, Profile p, int x, int y, int w, int mx, int my) {
		Profile r = rival();
		var acc = p.accessories();
		y = heading(g, font, "Accessories", x, y, w);
		g.text(font, legacy("§7Magical Power §6" + acc.magicalPower() + (r != null ? " §8vs §7" + r.accessories().magicalPower() : "")), x, y, Theme.WHITE, true);
		if (acc.power() != null) g.text(font, legacy("§7Power §e" + title(acc.power())), x + w / 2, y, Theme.WHITE, true);
		y += 14;
		if (bag(p, "Accessory Bag") == null) return apiOff(g, font, x, y, "Inventory API off: can't see the bag");
		if (candidates.isEmpty() && NeuRepo.CODEX.search("", Codex.Kind.ACCESSORY).isEmpty()) return apiOff(g, font, x, y, "Item list still loading…");
		Prices prices = PriceRepo.prices();
		if (prices.bazaarAt() == 0 && prices.binAt() == 0) return apiOff(g, font, x, y, "Prices are still loading…");
		List<MissingAccessories.Missing> list = missing(p);
		y = heading(g, font, "Cheapest missing  §8" + list.size() + " buyable", x, y, w);
		int shown = 0;
		long total = 0;
		int power = 0;
		for (MissingAccessories.Missing m : list) {
			if (shown++ >= 40) break;
			total += Math.round(m.price());
			power += m.gain();
			ItemStack stack = SkyItems.stack(m.id());
			g.item(stack, x, y - 4);
			g.text(font, fit(font, rarity(m.rarity()) + m.name() + (m.replaces() != null ? " §8(over " + m.replaces() + ")" : ""), w - 150), x + 18, y, Theme.WHITE, true);
			g.text(font, legacy("§a+" + m.gain() + " MP"), x + w - 140, y, Theme.WHITE, true);
			String price = compact(m.price());
			g.text(font, legacy("§6" + price), x + w - 90, y, Theme.WHITE, true);
			String per = compact(m.perPower()) + "/MP";
			g.text(font, legacy("§8" + per), x + w - font.width(per), y, Theme.WHITE, true);
			if (inside(mx, my, x, y - 4, w, 16)) g.setTooltipForNextFrame(Minecraft.getInstance().font, stack, mx, my);
			y += 16;
		}
		if (shown > 0) y = line(g, font, x, y + 2, String.format(Locale.ROOT, "§7These %d: §a+%d MP §7for §6%s", Math.min(shown, 40), power, compact(total)));
		return y;
	}

	private int pets(GuiGraphicsExtractor g, Font font, Profile p, int x, int y, int w, int mx, int my) {
		if (p.pets().isEmpty()) return apiOff(g, font, x, y, "No pets");
		List<Pet> pets = new ArrayList<>(p.pets());
		pets.sort(Comparator.comparing(Pet::active).reversed()
				.thenComparing(pet -> -rarityIndex(pet.tier()))
				.thenComparing(pet -> -pet.exp()));
		y = heading(g, font, pets.size() + " pets", x, y, w);
		int cols = Math.max(1, (w - 2) / CELL);
		for (int i = 0; i < pets.size(); i++) {
			Pet pet = pets.get(i);
			int sx = x + 1 + i % cols * CELL, sy = y + 1 + i / cols * CELL;
			Theme.slot(g, sx, sy);
			if (pet.active()) g.fill(sx - 1, sy - 1, sx + 17, sy + 17, 0x5055FF55);
			ItemStack stack = petStack(pet);
			g.item(stack, sx, sy);
			int level = petLevel(pet);
			if (level > 0 && !stack.isEmpty()) g.itemDecorations(Minecraft.getInstance().font, stack, sx, sy, String.valueOf(level));
			petTooltip(g, pet, sx - 1, sy - 1, mx, my);
		}
		return y + (pets.size() + cols - 1) / cols * CELL;
	}

	private void petTooltip(GuiGraphicsExtractor g, Pet pet, int x, int y, int mx, int my) {
		if (!inside(mx, my, x, y, 18, 18)) return;
		List<String> lines = new ArrayList<>();
		lines.add(petName(pet));
		lines.add("§7" + title(pet.tier()) + (pet.active() ? " §a(active)" : ""));
		lines.add(String.format(Locale.ROOT, "§7%,d XP", (long) pet.exp()));
		if (pet.heldItem() != null) lines.add("§7Held: §f" + SkyItems.stack(pet.heldItem()).getHoverName().getString());
		if (pet.candy() > 0) lines.add("§7Candy used: §e" + pet.candy());
		if (pet.skin() != null) lines.add("§7Skin: §d" + title(pet.skin()));
		tooltip(g, mx, my, lines.toArray(String[]::new));
	}

	private static ItemStack petStack(Pet pet) {
		return SkyItems.stack(pet.type() + ";" + Math.max(0, rarityIndex(pet.tier())));
	}

	private static int petLevel(Pet pet) {
		if (!PetLeveling.loaded()) return 0;
		return PetLeveling.level(pet.type(), Math.max(0, rarityIndex(pet.tier())), pet.exp());
	}

	private static String petName(Pet pet) {
		int level = petLevel(pet);
		return (level > 0 ? "§7[Lvl " + level + "] " : "") + rarity(pet.tier()) + pet.title();
	}

	private int skills(GuiGraphicsExtractor g, Font font, Profile p, int x, int y, int w, int mx, int my) {
		Profile r = rival();
		y = heading(g, font, "Skills", x, y, w);
		if (!p.skillsApi()) {
			g.text(font, legacy("§8Skills API off"), x, y, Theme.WHITE, true);
			y += 14;
		} else {
			Component avg = legacy(String.format(Locale.ROOT, "§7avg §e%.2f", p.skillAverage()) + (r != null && r.skillsApi() ? String.format(Locale.ROOT, " §8vs §7%.2f", r.skillAverage()) : ""));
			g.text(font, avg, x + w - font.width(avg), y - 14, Theme.WHITE, true);
			int cols = w >= 300 ? 3 : 2, colW = (w - (cols - 1) * 6) / cols;
			for (int i = 0; i < p.skills().size(); i++) {
				SkyPlayer.Skill s = p.skills().get(i);
				Level theirs = r == null || !r.skillsApi() ? null : r.skills().get(i).level();
				int kx = x + i % cols * (colW + 6), ky = y + i / cols * 22;
				g.item(ProfilesScreen.skillIcon(s.name()), kx, ky);
				levelLine(g, font, s.name(), s.level(), theirs, kx + 18, ky, colW - 18, mx, my);
			}
			y += (p.skills().size() + cols - 1) / cols * 22 + 4;
		}
		var heart = p.heart();
		if (!heart.mining().isEmpty() || !heart.foraging().isEmpty() || !heart.powders().isEmpty()) {
			y = heading(g, font, "Heart of the Mountain & Forest", x, y, w);
			if (!heart.mining().isEmpty())
				y = line(g, font, x, y, "§7HotM core §e" + heart.mining().getOrDefault("core_of_the_mountain", 0) + "§8/10 §7· perks §e" + heart.mining().size()
						+ (heart.miningAbility() != null ? " §7· §6" + title(heart.miningAbility()) : ""));
			if (!heart.foraging().isEmpty())
				y = line(g, font, x, y, "§7HotF center §e" + heart.foraging().getOrDefault("center_of_the_forest", 0) + "§8/5 §7· perks §e" + heart.foraging().size()
						+ (heart.foragingAbility() != null ? " §7· §6" + title(heart.foragingAbility()) : ""));
			for (var e : heart.powders().entrySet()) {
				String color = e.getKey().startsWith("Mithril") ? "§2" : e.getKey().startsWith("Gemstone") ? "§d" : e.getKey().startsWith("Glacite") ? "§b" : e.getKey().startsWith("Forest") ? "§a" : "§6";
				Long theirs = r == null ? null : r.heart().powders().get(e.getKey());
				g.text(font, legacy("§7" + e.getKey()), x, y, Theme.WHITE, true);
				g.text(font, legacy(color + String.format(Locale.ROOT, "%,d", e.getValue())), x + w / 2, y, Theme.WHITE, true);
				if (theirs != null) diff(g, font, e.getValue() - theirs, x + w, y);
				y += 12;
			}
		}
		return y;
	}

	private void levelLine(GuiGraphicsExtractor g, Font font, String name, Level mine, Level theirs, int x, int y, int w, int mx, int my) {
		String text = "§7" + name + " " + levelColor(mine) + mine.level();
		g.text(font, fit(font, text, w - 26), x, y + 1, Theme.WHITE, true);
		if (theirs != null) {
			String t = String.valueOf(theirs.level());
			int color = mine.exact() > theirs.exact() + 0.005 ? GREEN : mine.exact() < theirs.exact() - 0.005 ? RED : Theme.GRAY;
			g.text(font, t, x + w - font.width(t), y + 1, color, true);
		}
		bar(g, x, y + 11, w, mine);
		if (inside(mx, my, x - 18, y, w + 18, 18)) {
			List<String> lines = new ArrayList<>(List.of("§6" + name + " " + mine.level(), xpLine(mine)));
			if (theirs != null) lines.add(String.format(Locale.ROOT, "§7%s: §e%.2f §8(%,d XP)", other.result.name(), theirs.exact(), (long) theirs.xp()));
			tooltip(g, mx, my, lines.toArray(String[]::new));
		}
	}

	private int dungeons(GuiGraphicsExtractor g, Font font, Profile p, int x, int y, int w, int mx, int my) {
		Profile r = rival();
		y = heading(g, font, "Catacombs", x, y, w);
		g.item(new ItemStack(Items.WITHER_SKELETON_SKULL), x, y);
		levelLine(g, font, "Catacombs", p.catacombs(), r == null ? null : r.catacombs(), x + 18, y, Math.min(160, w - 18), mx, my);
		y = line(g, font, x, y + 22, String.format(Locale.ROOT, "§7Secrets §e%,d §7· runs §e%,d §7· master §e%,d", p.dungeons().secrets(),
				p.dungeons().completions(false), p.dungeons().completions(true)));
		y += 4;
		y = heading(g, font, "Classes", x, y, w);
		int cols = w >= 300 ? 3 : 2, colW = (w - (cols - 1) * 6) / cols;
		for (int i = 0; i < SkyPlayer.CLASSES.size(); i++) {
			String c = SkyPlayer.CLASSES.get(i);
			String name = (c.equals(p.selectedClass()) ? "§a" : "") + title(c);
			levelLine(g, font, name, p.classes().get(c), r == null ? null : r.classes().get(c), x + i % cols * (colW + 6), y + i / cols * 22, colW, mx, my);
		}
		y += (SkyPlayer.CLASSES.size() + cols - 1) / cols * 22 + 4;
		y = floors(g, font, "Floors", p.dungeons().normal(), r == null ? null : r.dungeons().normal(), "F", x, y, w);
		if (!p.dungeons().master().isEmpty()) y = floors(g, font, "Master Mode", p.dungeons().master(), r == null ? null : r.dungeons().master(), "M", x, y + 4, w);
		return y;
	}

	private int floors(GuiGraphicsExtractor g, Font font, String title, List<Floor> floors, List<Floor> theirs, String prefix, int x, int y, int w) {
		if (floors.isEmpty()) return y;
		y = heading(g, font, title, x, y, w);
		int c1 = x + 26, c2 = x + w * 4 / 10, c3 = x + w * 6 / 10, c4 = x + w * 8 / 10;
		g.text(font, legacy("§8Runs"), c1, y, Theme.WHITE, true);
		g.text(font, legacy("§8Best score"), c2, y, Theme.WHITE, true);
		g.text(font, legacy("§8Fastest S+"), c3, y, Theme.WHITE, true);
		if (theirs != null) g.text(font, legacy("§8" + other.result.name()), c4, y, Theme.WHITE, true);
		y += 12;
		for (Floor f : floors) {
			g.text(font, legacy("§6" + (f.tier() == 0 ? "E" : prefix + f.tier())), x, y, Theme.WHITE, true);
			g.text(font, legacy(String.format(Locale.ROOT, "§f%,d §8/ %,d", f.completions(), f.played())), c1, y, Theme.WHITE, true);
			g.text(font, legacy((f.bestScore() >= 300 ? "§6S+ " : f.bestScore() >= 270 ? "§eS " : "§7") + f.bestScore()), c2, y, Theme.WHITE, true);
			g.text(font, legacy(f.fastestSPlus() > 0 ? "§b" + time(f.fastestSPlus()) : "§8-"), c3, y, Theme.WHITE, true);
			if (theirs != null) {
				Floor t = theirs.stream().filter(o -> o.tier() == f.tier()).findFirst().orElse(null);
				String text = t == null ? "-" : String.format(Locale.ROOT, "%,d", t.completions());
				int color = t == null || t.completions() < f.completions() ? GREEN : t.completions() > f.completions() ? RED : Theme.GRAY;
				g.text(font, text, c4, y, color, true);
			}
			y += 12;
		}
		return y;
	}

	private int slayers(GuiGraphicsExtractor g, Font font, Profile p, int x, int y, int w, int mx, int my) {
		Profile r = rival();
		y = heading(g, font, "Slayers", x, y, w);
		for (int i = 0; i < p.slayers().size(); i++) {
			SkyPlayer.Slayer s = p.slayers().get(i);
			Level theirs = r == null ? null : r.slayers().get(i).level();
			g.item(slayerIcon(s.boss()), x, y);
			levelLine(g, font, s.title(), s.level(), theirs, x + 18, y, Math.min(150, w / 2), mx, my);
			StringBuilder kills = new StringBuilder();
			for (int t = 0; t < s.kills().length; t++) {
				if (s.kills()[t] == 0) continue;
				if (!kills.isEmpty()) kills.append(" §8· ");
				kills.append("§7T").append(t + 1).append(" §f").append(String.format(Locale.ROOT, "%,d", s.kills()[t]));
			}
			int kx = x + 18 + Math.min(150, w / 2) + 10;
			g.text(font, fit(font, kills.isEmpty() ? "§8no kills" : kills.toString(), x + w - kx), kx, y + 1, Theme.WHITE, true);
			g.text(font, legacy(String.format(Locale.ROOT, "§8%,d XP", (long) s.level().xp())), kx, y + 11, Theme.WHITE, true);
			y += 24;
		}
		return y;
	}

	private int collections(GuiGraphicsExtractor g, Font font, Profile p, int x, int y, int w, int mx, int my) {
		Profile r = rival();
		List<Collections.Category> categories = CollectionsRepo.categories();
		Map<String, Integer> unlocked = Collections.unlocked(p.collectionTiers());
		Map<String, Integer> theirs = r == null ? Map.of() : Collections.unlocked(r.collectionTiers());
		if (categories.isEmpty()) y = apiOff(g, font, x, y, "Collection list still loading…");
		else if (p.collection().isEmpty()) y = apiOff(g, font, x, y, "Collections API is off for this profile");
		int cols = Math.max(1, w / 150), cw = w / cols;
		for (Collections.Category c : categories) {
			if (p.collection().isEmpty()) break;
			List<Collections.Row> rows = Collections.rows(c, p.collection(), unlocked);
			long maxed = rows.stream().filter(Collections.Row::maxed).count();
			y = heading(g, font, c.name() + "  §7" + maxed + "/" + rows.size() + " maxed", x, y, w);
			for (int i = 0; i < rows.size(); i++) {
				Collections.Row row = rows.get(i);
				int cx = x + i % cols * cw, cy = y + i / cols * 22;
				g.item(SkyItems.stack(row.item().icon()), cx, cy);
				String tier = row.maxed() ? "§6" + roman(row.tier()) : "§f" + (row.tier() == 0 ? "0" : roman(row.tier())) + "§8/" + roman(row.item().maxTier());
				g.text(font, fit(font, "§7" + row.item().name(), cw - 60), cx + 18, cy, Theme.WHITE, true);
				g.text(font, legacy(tier), cx + cw - 8 - font.width(legacy(tier)), cy, Theme.WHITE, true);
				int bw = cw - 28;
				g.fill(cx + 18, cy + 11, cx + 18 + bw, cy + 14, Theme.TRACK);
				g.fill(cx + 18, cy + 11, cx + 18 + Math.round(bw * (float) row.progress()), cy + 14, row.maxed() ? Theme.GOLD_FILL : Theme.XP_FILL);
				if (inside(mx, my, cx, cy - 1, cw - 4, 18)) {
					List<String> tip = new ArrayList<>();
					tip.add("§f" + row.item().name() + " " + (row.tier() == 0 ? "" : roman(row.tier())));
					tip.add(String.format(Locale.ROOT, "§7Collected: §e%,d", row.amount()));
					if (!row.maxed()) tip.add(String.format(Locale.ROOT, "§7Next tier: §f%,d §8(%,d to go)", row.next(), Math.max(0, row.next() - row.amount())));
					Integer t = theirs.get(row.item().id());
					if (r != null) tip.add("§7" + other.result.name() + ": §f" + (t == null ? "0" : roman(t)));
					tooltip(g, mx, my, tip.toArray(String[]::new));
				}
			}
			y += (rows.size() + cols - 1) / cols * 22 + 4;
		}
		List<Collections.Minion> minions = Collections.minions(p.minions(), NeuRepo.CODEX.ids());
		int crafts = Collections.uniqueCrafts(p.minions());
		y = heading(g, font, "Minions  §7" + crafts + " crafts", x, y, w);
		if (r != null) diff(g, font, crafts - Collections.uniqueCrafts(r.minions()), x + w, y - 17);
		if (p.minions().isEmpty()) return apiOff(g, font, x, y, "No minions crafted");
		int mcols = Math.max(1, w / 120), mw = w / mcols, i = 0;
		for (Collections.Minion m : minions) {
			int cx = x + i % mcols * mw, cy = y + i / mcols * 22;
			g.item(SkyItems.stack(m.icon()), cx, cy);
			String name = NeuRepo.CODEX.name(m.type() + "_GENERATOR_1").replaceAll(" [IVXL]+$", "");
			g.text(font, fit(font, (m.count() == m.max() ? "§6" : "§7") + name, mw - 22), cx + 18, cy, Theme.WHITE, true);
			int pip = Math.max(2, Math.min(5, (mw - 24) / Math.max(1, m.max()) - 1));
			for (int t = 0; t < m.max(); t++)
				g.fill(cx + 18 + t * (pip + 1), cy + 11, cx + 18 + t * (pip + 1) + pip, cy + 14, m.crafted()[t] ? Theme.GOLD_FILL : Theme.TRACK);
			if (inside(mx, my, cx, cy - 1, mw - 4, 18))
				tooltip(g, mx, my, "§f" + name, "§7Crafted tiers: §e" + m.count() + "§8/" + m.max(), m.highest() == 0 ? "§8None yet" : "§7Highest: §f" + roman(m.highest()));
			i++;
		}
		return y + (i + mcols - 1) / mcols * 22;
	}

	private int bestiary(GuiGraphicsExtractor g, Font font, Profile p, int x, int y, int w, int mx, int my) {
		Profile r = rival();
		List<Bestiary.Island> islands = PvItems.bestiary();
		if (islands.isEmpty()) return apiOff(g, font, x, y, "Bestiary list still loading…");
		if (p.bestiary().isEmpty()) return apiOff(g, font, x, y, "No bestiary kills recorded");
		int tiers = Bestiary.tiers(islands, p.bestiary());
		y = heading(g, font, String.format(Locale.ROOT, "Bestiary  §7Milestone §f%.1f §8(%d tiers)", Bestiary.milestone(tiers), tiers), x, y, w);
		if (r != null) diff(g, font, tiers - Bestiary.tiers(islands, r.bestiary()), x + w, y - 17);
		int cols = Math.max(1, w / 150), cw = w / cols;
		for (Bestiary.Island island : islands) {
			List<Bestiary.Row> rows = Bestiary.rows(island, p.bestiary());
			if (rows.stream().allMatch(row -> row.kills() == 0)) continue;
			long maxed = rows.stream().filter(Bestiary.Row::maxed).count();
			g.text(font, legacy("§e" + island.name() + "  §8" + maxed + "/" + rows.size() + " maxed"), x, y, Theme.WHITE, true);
			y += 12;
			for (int i = 0; i < rows.size(); i++) {
				Bestiary.Row row = rows.get(i);
				int cx = x + i % cols * cw, cy = y + i / cols * 16;
				String tier = row.maxed() ? "§6" + row.tier() : "§f" + row.tier() + "§8/" + row.family().maxTier();
				g.text(font, fit(font, (row.kills() == 0 ? "§8" : "§7") + row.family().name(), cw - 40), cx, cy, Theme.WHITE, true);
				g.text(font, legacy(tier), cx + cw - 8 - font.width(legacy(tier)), cy, Theme.WHITE, true);
				g.fill(cx, cy + 10, cx + cw - 8, cy + 12, Theme.TRACK);
				g.fill(cx, cy + 10, cx + Math.round((cw - 8) * (float) row.progress()), cy + 12, row.maxed() ? Theme.GOLD_FILL : Theme.XP_FILL);
				if (inside(mx, my, cx, cy - 1, cw - 4, 14)) {
					List<String> tip = new ArrayList<>();
					tip.add("§f" + row.family().name() + " §7" + row.tier() + "/" + row.family().maxTier());
					tip.add(String.format(Locale.ROOT, "§7Kills: §e%,d", row.kills()));
					if (!row.maxed()) tip.add(String.format(Locale.ROOT, "§7Next tier: §f%,d §8(%,d to go)", row.next(), Math.max(0, row.next() - row.kills())));
					if (r != null) tip.add(String.format(Locale.ROOT, "§7%s: §f%,d kills", other.result.name(), Bestiary.rows(island, r.bestiary()).get(i).kills()));
					tooltip(g, mx, my, tip.toArray(String[]::new));
				}
			}
			y += (rows.size() + cols - 1) / cols * 16 + 4;
		}
		return y;
	}

	private int misc(GuiGraphicsExtractor g, Font font, Profile p, int x, int y, int w, int mx, int my) {
		Profile r = rival();
		y = heading(g, font, "Other", x, y, w);
		if (p.misc().isEmpty()) return apiOff(g, font, x, y, "Nothing recorded yet");
		List<Stat> theirs = r == null ? List.of() : r.misc();
		for (Stat s : p.misc()) {
			g.text(font, legacy("§7" + s.label()), x, y, Theme.WHITE, true);
			g.text(font, s.text(), x + w / 2, y, Theme.WHITE, true);
			Stat t = find(theirs, s.label());
			if (t != null && !s.label().equals("Faction")) diff(g, font, s.value() - t.value(), x + w, y);
			y += 12;
		}
		return y;
	}

	private int line(GuiGraphicsExtractor g, Font font, int x, int y, String text) {
		g.text(font, legacy(text), x, y, Theme.WHITE, true);
		return y + 12;
	}

	private int apiOff(GuiGraphicsExtractor g, Font font, int x, int y, String text) {
		g.text(font, legacy("§8" + text), x, y + 2, Theme.WHITE, true);
		return y + 14;
	}

	private static void bar(GuiGraphicsExtractor g, int x, int y, int w, Level level) {
		g.fill(x, y, x + w, y + 3, Theme.TRACK);
		float fill = level.maxed() ? 1 : (float) level.progress();
		g.fill(x, y, x + Math.round(w * fill), y + 3, level.maxed() ? Theme.GOLD_FILL : Theme.XP_FILL);
	}

	private static String xpLine(Level level) {
		return level.maxed()
				? String.format(Locale.ROOT, "§6Maxed §7(%,d XP)", (long) level.xp())
				: String.format(Locale.ROOT, "§7%,d XP §8(%.0f%% to %d)", (long) level.xp(), level.progress() * 100, level.level() + 1);
	}

	private static String levelColor(Level level) {
		return level.maxed() ? "§6" : "§e";
	}

	private static String time(long ms) {
		long s = ms / 1000;
		return String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60);
	}

	private static void tooltip(GuiGraphicsExtractor g, int mx, int my, String... lines) {
		List<Component> tip = new ArrayList<>();
		for (String line : lines) tip.add(legacy(line));
		g.setComponentTooltipForNextFrame(Theme.font(), tip, mx, my);
	}

	private static ItemStack slayerIcon(String boss) {
		return new ItemStack(switch (boss) {
			case "zombie" -> Items.ROTTEN_FLESH;
			case "spider" -> Items.COBWEB;
			case "wolf" -> Items.MUTTON;
			case "enderman" -> Items.ENDER_PEARL;
			case "blaze" -> Items.BLAZE_ROD;
			default -> Items.REDSTONE;
		});
	}

	private static String modeColor(String mode) {
		return switch (mode) {
			case "ironman" -> "§7";
			case "island" -> "§b";
			case "bingo" -> "§d";
			default -> "§f";
		};
	}

	private static int rarityIndex(String tier) {
		for (int i = 0; i < PetLeveling.RARITIES.length; i++) if (PetLeveling.RARITIES[i].equals(tier)) return i;
		return -1;
	}

	private static String rarity(String tier) {
		return switch (tier) {
			case "UNCOMMON" -> "§a";
			case "RARE" -> "§9";
			case "EPIC" -> "§5";
			case "LEGENDARY" -> "§6";
			case "MYTHIC" -> "§d";
			default -> "§f";
		};
	}

	private static String title(String id) {
		StringBuilder out = new StringBuilder();
		for (String word : id.toLowerCase(Locale.ROOT).split("_")) {
			if (word.isEmpty()) continue;
			if (!out.isEmpty()) out.append(' ');
			out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
		}
		return out.toString();
	}

	static String compact(double value) {
		if (value >= 1e9) return String.format(Locale.ROOT, "%.2fB", value / 1e9);
		if (value >= 1e6) return String.format(Locale.ROOT, "%.1fM", value / 1e6);
		if (value >= 1e4) return String.format(Locale.ROOT, "%.1fk", value / 1e3);
		if (value == Math.rint(value)) return String.format(Locale.ROOT, "%,d", (long) value);
		return String.format(Locale.ROOT, "%.2f", value);
	}

	private static Component legacy(String text) {
		return RawText.fromLegacy(text, '§');
	}

	private static Component fit(Font font, String text, int w) {
		Component c = legacy(text);
		if (font.width(c) <= w) return c;
		String plain = c.getString();
		return Component.literal(font.plainSubstrByWidth(plain, Math.max(0, w - font.width("…"))) + "…").withColor(Theme.GRAY);
	}

	private static void centered(GuiGraphicsExtractor g, Font font, Component c, int cx, int y) {
		g.text(font, c, cx - font.width(c) / 2, y, Theme.WHITE, true);
	}

	private static String roman(int n) {
		String[] r = {"M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I"};
		int[] v = {1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1};
		StringBuilder out = new StringBuilder();
		for (int i = 0; i < v.length; i++) for (; n >= v[i]; n -= v[i]) out.append(r[i]);
		return out.toString();
	}

	private static boolean inside(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && my >= y && mx < x + w && my < y + h;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (compare.isVisible() && compare.isMouseOver(event.x(), event.y())) return super.mouseClicked(event, doubleClick);
		setFocused(null);
		if (page == Page.GEAR && dollBox != null && inside(event.x(), event.y(), dollBox[0], dollBox[1], dollBox[2], dollBox[3])) {
			turning = true;
			return true;
		}
		for (Hit hit : hits) {
			if (!hit.contains(event.x(), event.y())) continue;
			hit.action().run();
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		Doll doll = main.doll();
		if (turning && doll != null) {
			doll.drag(dx, dy);
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		turning = false;
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double sx, double sy) {
		int view = contentBottom - contentTop - 4;
		int max = Math.max(0, contentH - view);
		scrolls.put(page, Math.clamp(scrolls.getOrDefault(page, 0) - (int) (sy * 20), 0, max));
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (compare.isFocused() && event.isConfirmation()) {
			String name = compare.getValue().strip();
			if (PvApi.validName(name)) {
				other = load(name, null);
				compare.setValue("");
				setFocused(null);
			}
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
