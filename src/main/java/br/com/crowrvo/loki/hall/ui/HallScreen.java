package br.com.crowrvo.loki.hall.ui;

import com.mojang.blaze3d.platform.InputConstants;
import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.chronicle.domain.Chronicle;
import br.com.crowrvo.loki.chronicle.domain.Durations;
import br.com.crowrvo.loki.chronicle.infra.ChronicleTracker;
import br.com.crowrvo.loki.codex.infra.SkyItems;
import br.com.crowrvo.loki.codex.ui.CodexPanel;
import br.com.crowrvo.loki.hall.domain.HallEntry;
import br.com.crowrvo.loki.hall.domain.HallPreview;
import br.com.crowrvo.loki.hall.domain.HallScene;
import br.com.crowrvo.loki.hall.domain.HallSnapshot;
import br.com.crowrvo.loki.hall.infra.HallSnapshots;
import br.com.crowrvo.loki.profiles.ui.ProfilesScreen;
import br.com.crowrvo.loki.shared.skyblock.MenusConfig;
import br.com.crowrvo.loki.shared.skyblock.domain.Islands;
import br.com.crowrvo.loki.shared.skyblock.domain.MenuSlot;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;
import br.com.crowrvo.loki.shared.skyblock.infra.Menus;
import br.com.crowrvo.loki.shared.skyblock.infra.WorldInfo;
import br.com.crowrvo.loki.shared.skyblock.ui.MenuRedesigns;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.shared.ui.Theme;
import br.com.crowrvo.loki.stash.infra.StashTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class HallScreen {
	private static final int TOP = 18, RAIL = 22, BANNER_W = 146, PLATE_H = 14;
	private static final long REFRESH_MS = 250;
	private static final double STILL_T = 1.2;

	public static void register() {
		MenuRedesigns.register(screen -> {
			if (LokiClient.CONFIG.menus.skyblockMenu == MenusConfig.SkyBlockMenu.OFF) return null;
			if (!Menus.title(screen).equals("SkyBlock Menu")) return null;
			EscapeMenu.opened();
			return new View(screen);
		});
	}

	private record Hit(int x, int y, int w, int h, HallEntry entry, Runnable action) {
		boolean contains(double mx, double my) {
			return mx >= x && my >= y && mx < x + w && my < y + h;
		}
	}

	static final class View implements MenuRedesigns.View {
		final AbstractContainerScreen<?> screen;
		final long openedAt = System.currentTimeMillis();
		final Map<HallEntry, MenuSlot> slots = new EnumMap<>(HallEntry.class);
		final Map<HallEntry, HallPreview> previews = new EnumMap<>(HallEntry.class);
		final List<MenuSlot> unknown = new ArrayList<>();
		final List<Hit> hits = new ArrayList<>();
		final List<String> profiles = new ArrayList<>();
		long readAt;
		String petKey;
		ItemStack pet = ItemStack.EMPTY;
		int bannerScroll, lastMx, lastMy;
		int[] bannerBox;
		String shown;
		HallSnapshot frozen;
		boolean mirrored;
		long mirroredAt;
		HallScene.Fit fit;
		boolean minimal;

		View(AbstractContainerScreen<?> screen) {
			this.screen = screen;
			String mine = HallSnapshots.profile();
			if (mine != null) profiles.add(mine);
			profiles.addAll(HallSnapshots.others());
		}

		private void read() {
			long now = System.currentTimeMillis();
			if (now - readAt < REFRESH_MS && !slots.isEmpty()) return;
			readAt = now;
			slots.clear();
			previews.clear();
			unknown.clear();
			for (MenuSlot s : Menus.slots(screen)) {
				String name = TabWidgets.strip(s.name()).strip();
				if (name.isEmpty()) continue;
				HallEntry e = HallEntry.of(name);
				if (e == null) {
					unknown.add(s);
					continue;
				}
				slots.put(e, s);
				previews.put(e, HallPreview.of(e, s.lore()));
			}
			HallSnapshot snapshot = HallSnapshots.current(inRift());
			if (snapshot != null && !previews.isEmpty()) snapshot.update(previews, now);
		}

		HallPreview preview(HallEntry e) {
			if (frozen != null) return frozen.preview(e);
			return previews.getOrDefault(e, HallPreview.NONE);
		}

		static boolean inRift() {
			return Islands.RIFT.contains(WorldInfo.area());
		}

		boolean riftScene() {
			return mirrored ? !inRift() : frozen == null && inRift();
		}

		HallSnapshot beyond() {
			HallSnapshot s = HallSnapshots.current(!inRift());
			return s == null || s.seenAt == 0 ? null : s;
		}

		void crossMirror() {
			mirroredAt = System.currentTimeMillis();
			if (mirrored) {
				mirrored = false;
				frozen = null;
				return;
			}
			HallSnapshot other = beyond();
			if (other == null) return;
			shown = null;
			frozen = other;
			mirrored = true;
		}

		boolean rift(HallEntry e) {
			MenuSlot s = slots.get(e);
			return s != null && e.riftName() != null && TabWidgets.strip(s.name()).strip().equals(e.riftName());
		}

		String label(HallEntry e) {
			return riftScene() && e.riftName() != null ? e.riftName() : e.label();
		}

		boolean present(HallEntry e) {
			if (e == HallEntry.MIRROR) return shown == null && (mirrored || beyond() != null);
			if (!e.inMenu()) return e != HallEntry.CRAFTS || StashTracker.enabled();
			if (frozen == null) return slots.containsKey(e);
			return frozen.previews.containsKey(e.id()) || e == HallEntry.FAST_TRAVEL && !riftScene() || riftScene() && e.riftName() != null;
		}

		long elapsed() {
			return (System.currentTimeMillis() - (frozen != null ? frozen.seenAt : readAt)) / 1000;
		}

		@Override
		public void render(GuiGraphicsExtractor g, int mx, int my) {
			lastMx = mx;
			lastMy = my;
			read();
			hits.clear();
			Font font = Theme.font();
			int sw = g.guiWidth(), sh = g.guiHeight();
			minimal = LokiClient.CONFIG.menus.skyblockMenu == MenusConfig.SkyBlockMenu.MINIMAL || Theme.plain() || sw < 420 || sh < 250;
			if (minimal) {
				HallMinimal.render(this, g, font, mx, my);
			} else {
				full(g, font, sw, sh, mx, my);
			}
		}

		private void full(GuiGraphicsExtractor g, Font font, int sw, int sh, int mx, int my) {
			HallArt art = HallArt.get(riftScene());
			Theme.glyph(g, "planks", 0, 0, sw, sh);
			g.fill(0, 0, sw, sh, 0x90000000);
			int right = sw - BANNER_W - 6, top = TOP + 1, bottom = sh - RAIL - 1;
			fit = art.scene.fit(0, top, right, bottom - top);
			double t = Theme.menuMotion() ? (System.currentTimeMillis() - openedAt) / 1000.0 : STILL_T;
			g.enableScissor(0, top, right, bottom);
			art.drawScene(g, fit, t, petSprite(), petStack(), frozen != null);
			HallScene.Spot glass = art.scene.spots().get(HallEntry.MIRROR);
			if (glass != null && present(HallEntry.MIRROR)) art.looking(g, fit, glass.rect(), HallArt.get(!riftScene()), t);
			if (glass != null) art.crossing(g, fit, glass.rect(), (System.currentTimeMillis() - mirroredAt) / 1000.0);

			HallEntry hovered = null;
			if (mx < right && my > top && my < bottom) {
				HallEntry at = art.scene.at(fit.px(mx), fit.py(my));
				if (at != null && present(at)) hovered = at;
			}
			if (hovered != null) art.highlight(g, fit, art.scene.spots().get(hovered).rect(), t);
			g.disableScissor();
			medallion(g, font, art, t);
			plates(g, font, art, mx, my, t);
			if (frozen != null) frozenBar(g, font, sw);
			top(g, font, sw, mx, my);
			banner(g, font, sw - BANNER_W - 4, TOP + 3, BANNER_W, sh - TOP - RAIL - 6);
			rail(g, font, sw, sh, mx, my);

			HallEntry tip = hovered;
			for (Hit hit : hits) if (hit.entry != null && hit.contains(mx, my)) tip = hit.entry;
			if (tip != null) tooltip(g, tip, mx, my);
		}

		private String petName() {
			return TabWidgets.strip(preview(HallEntry.PETS).subject()).replaceAll("[^A-Za-z ]", "").strip().replaceAll(" +", " ");
		}

		private String petSprite() {
			if (riftScene()) return "";
			String name = petName().toLowerCase(Locale.ROOT).replace(' ', '_');
			return name.isEmpty() || name.equals("none") ? "" : name;
		}

		ItemStack petStack() {
			if (riftScene()) {
				for (MenuSlot s : unknown) if (TabWidgets.strip(s.name()).strip().matches("\\[Lvl \\d+] .+")) return Menus.stack(screen, s.slot());
				return ItemStack.EMPTY;
			}
			String subject = preview(HallEntry.PETS).subject();
			String name = petName();
			if (name.isEmpty() || name.equals("None")) return ItemStack.EMPTY;
			int rarity = switch (subject.length() > 1 && subject.charAt(0) == '§' ? subject.charAt(1) : 'f') {
				case 'a' -> 1;
				case '9' -> 2;
				case '5' -> 3;
				case '6' -> 4;
				case 'd' -> 5;
				default -> 0;
			};
			String level = TabWidgets.strip(preview(HallEntry.PETS).value()).replaceAll("^Lv(\\d+).*", "$1");
			String key = name.toUpperCase(Locale.ROOT).replace(' ', '_') + ";" + rarity + "@" + level;
			if (!key.equals(petKey)) {
				petKey = key;
				pet = SkyItems.pet(name.toUpperCase(Locale.ROOT).replace(' ', '_') + ";" + rarity, level.matches("\\d+") ? Integer.parseInt(level) : 1);
			}
			return pet;
		}

		private void medallion(GuiGraphicsExtractor g, Font font, HallArt art, double t) {
			HallScene s = art.scene;
			art.mirror(g, fit, t);
			int cx = fit.sx(s.medallionX()), cy = fit.sy(s.medallionY());
			HallPreview level = preview(HallEntry.LEVELING);
			if (!level.subject().isEmpty()) {
				double fill = level.progress() < 0 ? 0 : level.progress() * Math.min(1, t / 1.2);
				art.ring(g, fit, fill, t);
				String label = "§6Lv " + level.subject() + (level.value().isEmpty() ? "" : " §b" + TabWidgets.strip(level.value()));
				Component text = RawText.fromLegacy(label, '§');
				int pw = font.width(text) + 12, py = cy + (int) ((s.medallionR() + 6) * fit.scale());
				HallArt.sprite(g, "plate", cx - pw / 2, py, pw, PLATE_H);
				g.text(font, text, cx - pw / 2 + 6, py + 3, Theme.WHITE, true);
			}
			int r = (int) ((s.medallionR() + 6) * fit.scale());
			hits.add(new Hit(cx - r, cy - r, r * 2, r * 2, HallEntry.LEVELING, null));
		}

		private void plates(GuiGraphicsExtractor g, Font font, HallArt art, int mx, int my, double t) {
			int i = 0;
			for (var e : art.scene.spots().entrySet()) {
				HallEntry entry = e.getKey();
				HallScene.Spot spot = e.getValue();
				if (!spot.plate() || !present(entry)) continue;
				double appear = Math.clamp((t - 0.08 * i++) / 0.25, 0, 1);
				if (appear <= 0) continue;
				String label = plateText(entry);
				plate(g, font, fit.sx(spot.plateX()), fit.sy(spot.plateY()) + (int) ((1 - appear) * 4), label, entry, false, mx, my);
			}
			int crafts = StashTracker.enabled() ? StashTracker.pins().size() : 0;
			String forge = "§dForge of Loki §8· §7Codex §8· §7Crafts" + (crafts > 0 ? " §a" + crafts : "") + " §8· §7Chronicle §8· §7HUD §8· §7Config";
			plate(g, font, fit.sx(art.scene.altarX()), fit.sy(art.scene.altarY()), forge, null, true, mx, my);
		}

		private void plate(GuiGraphicsExtractor g, Font font, int cx, int y, String legacy, HallEntry entry, boolean purple, int mx, int my) {
			Component text = RawText.fromLegacy(legacy, '§');
			int w = font.width(text) + 12, x = Math.clamp(cx - w / 2, 2, Math.max(2, screen.width - BANNER_W - 8 - w));
			boolean hover = entry != null && mx >= x && my >= y && mx < x + w && my < y + PLATE_H;
			HallArt.sprite(g, purple ? "plate_purple" : hover ? "plate_hover" : "plate", x, y, w, PLATE_H);
			g.text(font, text, x + 6, y + 3, Theme.WHITE, true);
			if (entry != null) hits.add(new Hit(x, y, w, PLATE_H, entry, null));
		}

		private String plateText(HallEntry e) {
			HallPreview p = preview(e);
			String head = "§6" + label(e);
			return switch (e) {
				case STATS -> {
					StringBuilder sb = new StringBuilder(head);
					for (HallPreview.Stat s : p.stats()) {
						if (s.name().equals("Health") || s.name().equals("Defense") || s.name().equals("Strength")) sb.append(" §").append(s.color()).append(s.value());
					}
					yield sb.toString();
				}
				case PETS -> p.subject().isEmpty() ? head : p.subject() + " " + p.value();
				case CALENDAR -> p.timers().isEmpty() ? head + " " + p.subject() : head + " §e" + Durations.format(p.timers().getFirst().seconds() - elapsed());
				case FAST_TRAVEL -> head + (frozen == null && !rift(e) && !WorldInfo.area().isEmpty() ? " §b" + WorldInfo.area() : "");
				case BESTIARY -> head + slayers();
				case LOADOUTS -> head + " §8(R: wardrobe)";
				default -> p.locked() != null ? head + " §cLocked" : p.value().isEmpty() ? head : head + " " + p.value();
			};
		}

		private String slayers() {
			if (frozen != null) return "";
			StringBuilder sb = new StringBuilder();
			for (var s : WorldInfo.tab()) {
				if (!s.is("Slayer")) continue;
				for (String line : s.lines()) {
					String plain = TabWidgets.strip(line).strip();
					if (plain.matches(".+ Slayer \\d+")) sb.append(" §7").append(plain.replace(" Slayer", ""));
				}
			}
			return sb.toString();
		}

		private void top(GuiGraphicsExtractor g, Font font, int sw, int mx, int my) {
			Theme.glyph(g, "planks", 0, 0, sw, TOP);
			g.fill(0, TOP - 1, sw, TOP, 0xFFC99A2E);
			g.fill(0, TOP, sw, TOP + 1, 0xFF1A1008);
			int x = 4;
			for (int i = 0; i < profiles.size(); i++) {
				String name = profiles.get(i);
				boolean on = i == 0 ? shown == null : name.equals(shown);
				String label = (on ? "§6" : "§7") + name;
				int w = font.width(Component.literal(TabWidgets.strip(label))) + 12;
				boolean hover = mx >= x && my >= 2 && mx < x + w && my < 2 + PLATE_H;
				HallArt.sprite(g, on || hover ? "plate_hover" : "plate", x, 2, w, PLATE_H);
				g.text(font, RawText.fromLegacy(label, '§'), x + 6, 5, Theme.WHITE, true);
				int index = i;
				hits.add(new Hit(x, 2, w, PLATE_H, null, () -> select(index)));
				x += w + 2;
			}
			Component title = Theme.title("§6§lSkyBlock");
			g.text(font, title, (sw - font.width(title)) / 2, 5, Theme.WHITE, true);
			if (frozen != null) return;
			var currencies = WorldInfo.sidebar().currencies();
			StringBuilder sb = new StringBuilder();
			String purse = currencies.getOrDefault("Purse", currencies.get("Piggy"));
			if (purse != null) sb.append("§6⛁ ").append(TabWidgets.strip(purse)).append("  ");
			String bank = TabWidgets.field(WorldInfo.tab(), null, "Bank");
			if (bank != null) sb.append("§6Bank ").append(bank).append("  ");
			String bits = currencies.get("Bits");
			if (bits != null) sb.append("§b✦ ").append(TabWidgets.strip(bits));
			Component right = RawText.fromLegacy(sb.toString().strip(), '§');
			g.text(font, right, sw - font.width(right) - 6, 5, Theme.WHITE, true);
		}

		private void select(int index) {
			mirrored = false;
			if (index == 0) {
				shown = null;
				frozen = null;
				return;
			}
			shown = profiles.get(index);
			frozen = HallSnapshots.of(shown);
			if (frozen == null) shown = null;
		}

		private void mirrorBar(GuiGraphicsExtractor g, Font font) {
			long ago = (System.currentTimeMillis() - frozen.seenAt) / 1000;
			String text = (riftScene() ? "§5The Rift" : "§6Midgard") + " §7· as you left it " + Durations.format(ago) + " ago";
			Component c = RawText.fromLegacy(text, '§');
			String back = "‹ Back through the mirror";
			int w = font.width(c) + font.width(back) + 40, x = fit.sx(175) - w / 2, y = TOP + 6;
			HallArt.sprite(g, "card", x, y, w, 26);
			g.text(font, c, x + 10, y + 9, Theme.WHITE, true);
			int bx = x + w - font.width(back) - 16;
			Theme.button(g, bx, y + 5, font.width(back) + 8, 16, false, false);
			g.text(font, back, bx + 4, y + 9, Theme.YELLOW, true);
			hits.add(new Hit(bx, y + 5, font.width(back) + 8, 16, null, this::crossMirror));
		}

		private void frozenBar(GuiGraphicsExtractor g, Font font, int sw) {
			if (mirrored) {
				mirrorBar(g, font);
				return;
			}
			long ago = (System.currentTimeMillis() - frozen.seenAt) / 1000;
			String text = "§6" + shown + " §7· seen " + Durations.format(ago) + " ago";
			Component c = RawText.fromLegacy(text, '§');
			String go = "Switch to this profile ›";
			int w = font.width(c) + font.width(go) + 40, x = fit.sx(175) - w / 2, y = TOP + 6;
			HallArt.sprite(g, "card", x, y, w, 26);
			g.text(font, c, x + 10, y + 9, Theme.WHITE, true);
			int bx = x + w - font.width(go) - 16;
			Theme.button(g, bx, y + 5, font.width(go) + 8, 16, false, false);
			g.text(font, go, bx + 4, y + 9, Theme.YELLOW, true);
			String target = shown;
			hits.add(new Hit(bx, y + 5, font.width(go) + 8, 16, null, () -> {
				ProfilesScreen.goTo(target);
				click(HallEntry.PROFILES, 0);
			}));
		}

		private void banner(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h) {
			int ix = x + 19, iw = w - 38, cy = y + 16;
			Component title = Theme.title("§6Chronicle");
			cy += 13;
			List<String> lines = new ArrayList<>();
			HallPreview calendar = preview(HallEntry.CALENDAR);
			if (!calendar.subject().isEmpty() || !calendar.timers().isEmpty()) {
				lines.add("#Realm");
				if (!calendar.subject().isEmpty()) lines.add(calendar.subject());
				for (HallPreview.Timer timer : calendar.timers()) {
					lines.add(timer.label());
					lines.add(" §8in §e" + Durations.format(timer.seconds() - elapsed()));
				}
			}
			if (frozen == null) {
				String jacob = null;
				for (var s : WorldInfo.tab()) if (s.title().startsWith("Jacob")) jacob = s.value().isEmpty() && !s.lines().isEmpty() ? s.lines().getFirst() : s.value();
				if (jacob != null) {
					lines.add("#Garden");
					lines.add("§eJacob's Contest");
					lines.add(" §7" + TabWidgets.strip(jacob));
				}
			}
			HallPreview cookie = preview(HallEntry.COOKIE);
			if (!cookie.value().isEmpty()) {
				lines.add("#Buffs");
				lines.add((cookie.cookieActive() ? "§a● " : "§c● ") + "§7Cookie " + cookie.value());
			}
			if (frozen == null && ChronicleTracker.enabled()) {
				for (Chronicle.Group group : ChronicleTracker.view()) {
					lines.add("#" + group.title());
					for (Chronicle.Line line : group.lines()) lines.add("§7" + line.label() + " §f" + line.value());
				}
			}
			int content = 29;
			for (String line : lines) content += line.startsWith("#") ? 13 : 9 * font.split(RawText.fromLegacy(line, '§'), iw).size();
			int full = Math.max(h, content + 16 + 30);
			bannerScroll = Math.clamp(bannerScroll, 0, full - h);
			bannerBox = new int[] {x, y, w, h};
			g.enableScissor(x, y, x + w, y + h);
			HallArt.banner(g, x, y - bannerScroll, w, full);
			cy -= bannerScroll;
			g.text(font, title, x + (w - font.width(title)) / 2, y + 16 - bannerScroll, Theme.WHITE, true);
			for (String line : lines) {
				if (line.startsWith("#")) {
					cy += 3;
					String head = line.substring(1);
					g.text(font, Theme.title("§6" + head), ix, cy, Theme.WHITE, true);
					g.fill(ix + font.width(Theme.title(head)) + 3, cy + 4, ix + iw, cy + 5, 0x80C99A2E);
					cy += 10;
					continue;
				}
				for (var part : font.split(RawText.fromLegacy(line, '§'), iw)) {
					g.text(font, part, ix, cy, Theme.WHITE, true);
					cy += 9;
				}
			}
			g.disableScissor();
			HallArt.bannerTop(g, x, y, w);
			if (full > h) {
				int track = h - 40, knob = Math.max(10, track * h / full), ky = y + 20 + (track - knob) * bannerScroll / (full - h);
				g.fill(x + w - 5, ky, x + w - 3, ky + knob, 0xA0F2C94C);
			}
		}

		private void rail(GuiGraphicsExtractor g, Font font, int sw, int sh, int mx, int my) {
			int y = sh - RAIL;
			Theme.glyph(g, "planks", 0, y, sw, RAIL);
			g.fill(0, y, sw, y + 1, 0xFFC99A2E);
			g.fill(0, y - 1, sw, y, 0xFF1A1008);
			int x = 6, by = y + 4, game = sw - 74 - EscapeMenu.width(font);
			EscapeMenu.draw(this, g, font, game, by, mx, my);
			for (HallEntry e : List.of(HallEntry.PROFILES, HallEntry.SETTINGS, HallEntry.COOKIE, HallEntry.ADVENT, HallEntry.HEART)) {
				if (!present(e)) continue;
				x += railButton(g, font, x, by, e, railLabel(e), mx, my) + 3;
			}
			if (frozen == null) {
				for (MenuSlot other : unknown) {
					String label = TabWidgets.strip(other.name()).strip();
					int w = font.width(label) + 10;
					if (x + w > game - 6) break;
					boolean hover = mx >= x && my >= by && mx < x + w && my < by + 15;
					Theme.button(g, x, by, w, 15, hover, false);
					g.text(font, label, x + 5, by + 4, Theme.GRAY, true);
					int slot = other.slot();
					hits.add(new Hit(x, by, w, 15, null, () -> Menus.click(screen, slot, 0, ContainerInput.PICKUP)));
					if (hover) g.setTooltipForNextFrame(Minecraft.getInstance().font, Menus.stack(screen, slot), mx, my);
					x += w + 3;
				}
			}
			String keys = "S skills · C coll. · P pets · T travel · B storage · X codex";
			int kw = font.width(keys);
			if (x + kw + 16 < game) g.text(font, keys, game - 8 - kw, by + 4, Theme.DARK_GRAY_ON_WOOD, true);
			railButton(g, font, sw - 70, by, HallEntry.CLOSE, "§cClose", mx, my);
		}

		private String railLabel(HallEntry e) {
			HallPreview p = preview(e);
			return switch (e) {
				case PROFILES -> "§7Profiles " + (p.value().isEmpty() ? "" : p.value());
				case COOKIE -> (p.cookieActive() ? "§a●" : "§c●") + " §7Cookie";
				case ADVENT -> "§7Advent " + p.value();
				case HEART -> "§7" + (Islands.foraging(WorldInfo.area()) ? "HotF" : "HotM");
				default -> "§7" + label(e);
			};
		}

		private int railButton(GuiGraphicsExtractor g, Font font, int x, int y, HallEntry e, String label, int mx, int my) {
			Component text = RawText.fromLegacy(label, '§');
			int w = font.width(text) + 22;
			boolean hover = mx >= x && my >= y && mx < x + w && my < y + 15;
			Theme.button(g, x, y, w, 15, hover, false);
			HallArt.icon(g, e, x + 11, y + 7);
			g.text(font, text, x + 18, y + 4, Theme.WHITE, true);
			hits.add(new Hit(x, y, w, 15, e, null));
			return w;
		}

		void tooltip(GuiGraphicsExtractor g, HallEntry e, int mx, int my) {
			Minecraft mc = Minecraft.getInstance();
			if (frozen == null && e.inMenu()) {
				MenuSlot s = slots.get(e);
				if (s != null) g.setTooltipForNextFrame(mc.font, Menus.stack(screen, s.slot()), mx, my);
				return;
			}
			List<Component> lines = new ArrayList<>();
			lines.add(RawText.fromLegacy("§a" + label(e), '§'));
			lines.add(RawText.fromLegacy(switch (e) {
				case BESTIARY -> "§7Runs §e/bestiary";
				case HEART -> "§7Opens the Heart tree of this island";
				case CODEX -> "§7Every item: recipes, uses, drops, wiki and pets";
				case CRAFTS -> "§7Pinned recipes and what is still missing";
				case CHRONICLE -> "§7Buffs, forges and timers board";
				case HUD -> "§7Move the HUD pieces";
				case CONFIG -> "§7Every LOKI feature";
				case MIRROR -> mirrored ? "§7Back to where you are" : riftScene() ? "§7Beyond the glass: §6Midgard§7, as you left it" : "§7Beyond the glass: §5The Rift§7, as you left it";
				default -> frozen != null ? "§7Seen on " + shown : "";
			}, '§'));
			lines.add(RawText.fromLegacy("§5LOKI", '§'));
			g.setComponentTooltipForNextFrame(mc.font, lines, mx, my);
		}

		void addHit(int x, int y, int w, int h, HallEntry e) {
			hits.add(new Hit(x, y, w, h, e, null));
		}

		void addAction(int x, int y, int w, int h, Runnable action) {
			hits.add(new Hit(x, y, w, h, null, action));
		}

		@Override
		public boolean allowClick(MouseButtonEvent event) {
			double mx = event.x(), my = event.y();
			int button = Menus.button(event);
			for (int i = hits.size() - 1; i >= 0; i--) {
				Hit hit = hits.get(i);
				if (hit.w == 0 || !hit.contains(mx, my)) continue;
				if (hit.action != null) hit.action.run();
				else perform(hit.entry, button);
				return false;
			}
			if (!minimal && fit != null && my > TOP && my < screen.height - RAIL && mx < screen.width - BANNER_W - 6) {
				HallEntry at = HallArt.get(riftScene()).scene.at(fit.px(mx), fit.py(my));
				if (at != null && present(at)) perform(at, button);
			}
			return false;
		}

		void perform(HallEntry e, int button) {
			if (e == null || frozen != null && e.inMenu()) return;
			Minecraft mc = Minecraft.getInstance();
			if (e == HallEntry.LOADOUTS && button == 1) {
				LokiClient.runCommand("wardrobe");
				return;
			}
			switch (e) {
				case BESTIARY -> LokiClient.runCommand(e.command);
				case HEART -> LokiClient.runCommand(Islands.foraging(WorldInfo.area()) ? "hotf" : "hotm");
				case CODEX, CHRONICLE -> CodexPanel.openBoard(false);
				case CRAFTS -> CodexPanel.openBoard(true);
				case MIRROR -> crossMirror();
				case HUD -> {
					if (mc.player != null) mc.player.closeContainer();
					LokiClient.openHudEditor();
				}
				case CONFIG -> {
					if (mc.player != null) mc.player.closeContainer();
					LokiClient.openConfig();
				}
				default -> click(e, button);
			}
		}

		void click(HallEntry e, int button) {
			MenuSlot s = slots.get(e);
			if (s != null) Menus.click(screen, s.slot(), button == 1 ? 1 : 0, ContainerInput.PICKUP);
		}

		@Override
		public boolean allowKey(KeyEvent event) {
			int key = event.key();
			if (key < InputConstants.KEY_A || key > InputConstants.KEY_Z) return key == InputConstants.KEY_ESCAPE;
			HallEntry e = HallEntry.byKey((char) ('A' + key - InputConstants.KEY_A));
			if (e == null || !present(e) || rift(e) && e == HallEntry.FAST_TRAVEL) return Minecraft.getInstance().options.keyInventory.matches(event);
			perform(e, 0);
			return false;
		}

		@Override
		public boolean allowScroll(double amount) {
			int[] b = bannerBox;
			if (!minimal && b != null && lastMx >= b[0] && lastMy >= b[1] && lastMx < b[0] + b[2] && lastMy < b[1] + b[3]) bannerScroll -= (int) Math.round(amount * 14);
			return false;
		}

		@Override
		public void close() {
			HallSnapshots.save();
		}
	}

	static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath("loki", path);
	}

	private HallScreen() {}
}
