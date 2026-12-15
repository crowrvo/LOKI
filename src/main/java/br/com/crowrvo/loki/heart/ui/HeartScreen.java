package br.com.crowrvo.loki.heart.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.codex.infra.NeuRepo;
import br.com.crowrvo.loki.heart.domain.HeartArt;
import br.com.crowrvo.loki.heart.domain.HeartCosts;
import br.com.crowrvo.loki.heart.domain.HeartKind;
import br.com.crowrvo.loki.heart.domain.HeartLayout;
import br.com.crowrvo.loki.heart.domain.HeartNodes;
import br.com.crowrvo.loki.heart.domain.HeartPage;
import br.com.crowrvo.loki.heart.domain.HeartPage.Control;
import br.com.crowrvo.loki.heart.domain.HeartPage.Currency;
import br.com.crowrvo.loki.heart.domain.HeartPage.Perk;
import br.com.crowrvo.loki.heart.domain.HeartPage.State;
import br.com.crowrvo.loki.heart.domain.HeartPage.Tier;
import br.com.crowrvo.loki.heart.domain.HeartTree;
import br.com.crowrvo.loki.shared.skyblock.domain.MenuSlot;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;
import br.com.crowrvo.loki.shared.skyblock.infra.Menus;
import br.com.crowrvo.loki.shared.skyblock.infra.ProfileData;
import br.com.crowrvo.loki.shared.skyblock.ui.MenuRedesigns;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.shared.ui.Theme;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.GuiPipeline;
import br.com.crowrvo.loki.shared.render.Textures;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class HeartScreen {
	private static final Map<HeartKind, ProfileData<HeartTree>> TREES = new EnumMap<>(HeartKind.class);
	private static final Map<HeartKind, HeartArt.Backdrop> BACKDROPS = new EnumMap<>(HeartKind.class);
	private static final Map<HeartKind, HeartCosts> COSTS = new EnumMap<>(HeartKind.class);
	private static boolean planning;
	private static final int SIDEBAR_W = 118, LABEL_W = 46, BUTTON_H = 16;
	private static final long SCROLL_GAP_MS = 150;

	public static void register() {
		MenuRedesigns.register(screen -> {
			if (!LokiClient.CONFIG.menus.heart) return null;
			HeartKind kind = HeartKind.of(Menus.title(screen));
			if (kind == null) return null;
			ProfileData<HeartTree> data = trees(kind);
			HeartTree tree = data.get();
			return tree == null ? null : new View(screen, tree, data);
		});
	}

	private static ProfileData<HeartTree> trees(HeartKind kind) {
		return TREES.computeIfAbsent(kind, k -> {
			String name = k.name().toLowerCase();
			return new ProfileData<>("heart_" + name + ".json", "heart/" + name + ".json",
					() -> new HeartTree(k), json -> HeartTree.fromJson(k, json), HeartTree::toJson);
		});
	}

	private static HeartCosts costs(HeartKind kind) {
		HeartCosts c = COSTS.get(kind);
		if (c != null) return c;
		String json = NeuRepo.constant(kind == HeartKind.MOUNTAIN ? "hotmlayout" : "hotflayout");
		if (json == null) return HeartCosts.NONE;
		try {
			c = HeartCosts.parse(kind, json);
		} catch (RuntimeException e) {
			c = HeartCosts.NONE;
		}
		COSTS.put(kind, c);
		return c;
	}

	private static HeartArt.Backdrop backdrop(HeartKind kind) {
		return BACKDROPS.computeIfAbsent(kind, k -> {
			String base = "textures/gui/heart/" + k.name().toLowerCase() + "_bg";
			var id = Identifier.fromNamespaceAndPath("loki", base + ".png");
			var resources = Minecraft.getInstance().getResourceManager();
			try (var in = resources.open(id); NativeImage img = NativeImage.read(in);
					var map = resources.open(Identifier.fromNamespaceAndPath("loki", base + ".json"))) {
				int w = img.getWidth(), h = img.getHeight();
				int[] px = new int[w * h];
				for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) px[y * w + x] = img.getPixel(x, y);
				return HeartArt.Backdrop.of(w, h, px, new String(map.readAllBytes(), StandardCharsets.UTF_8));
			} catch (IOException e) {
				System.err.println("[loki] could not read " + id + ": " + e);
				return new HeartArt.Backdrop(1, 1, new int[] {0xFF05040A}, new int[0], new int[0][], new double[0]);
			}
		});
	}

	private record Button(int x, int y, int w, int slot, String label, int color, Runnable action) {
		Button(int x, int y, int w, int slot, String label, int color) {
			this(x, y, w, slot, label, color, null);
		}

		boolean hit(double mx, double my) {
			return mx >= x && mx < x + w && my >= y && my < y + BUTTON_H;
		}
	}

	private static final class View implements MenuRedesigns.View {
		final AbstractContainerScreen<?> screen;
		final HeartTree tree;
		final ProfileData<HeartTree> data;
		final Identifier texture;
		HeartPage page;
		List<MenuSlot> readSlots;
		HeartCosts.Total total;
		HeartLayout layout;
		HeartArt art;
		boolean dirty = true;
		int cx, cy;
		final List<Button> buttons = new ArrayList<>();
		long scrolledAt;

		View(AbstractContainerScreen<?> screen, HeartTree tree, ProfileData<HeartTree> data) {
			this.screen = screen;
			this.tree = tree;
			this.data = data;
			this.texture = Identifier.fromNamespaceAndPath("loki", "heart/" + tree.kind().name().toLowerCase());
		}

		private void read() {
			List<MenuSlot> slots = Menus.slots(screen);
			if (slots == readSlots && page != null) return;
			readSlots = slots;
			total = null;
			page = HeartPage.parse(tree.kind(), slots);
			if (!page.currencies().isEmpty() && !page.tiers().isEmpty() && tree.merge(page)) dirty = true;
		}

		@Override
		public void render(GuiGraphicsExtractor g, int mx, int my) {
			read();
			Minecraft mc = Minecraft.getInstance();
			Font font = Theme.font();
			int sw = g.guiWidth(), sh = g.guiHeight();
			Theme.panel(g, 2, 2, sw - 4, sh - 4);
			String title = "§6§l" + tree.kind().realm() + " §8- §7" + tree.kind().title();
			Component heading = Theme.title(title);
			g.text(font, heading, (sw - font.width(heading)) / 2, 10, Theme.WHITE, true);

			int top = 28, bottom = sh - 12, sideX = sw - 14 - SIDEBAR_W;
			int x0 = 14 + LABEL_W, x1 = sideX - 8;
			HeartLayout fit = HeartLayout.fit(tree.height(), x1 - x0, bottom - top, backdrop(tree.kind()));
			if (!fit.equals(layout)) {
				layout = fit;
				dirty = true;
			}
			if (dirty) bake();
			HeartLayout l = layout;
			cx = x0 + (x1 - x0 - l.width()) / 2;
			cy = top + (bottom - top - l.height()) / 2;
			Theme.frame(g, cx - 5, cy - 5, l.width() + 10, l.height() + 10);
			boolean plain = Theme.plain();
			if (plain) links(g);
			else g.blit(GuiPipeline.TEXTURED, texture, cx, cy, 0f, 0f, l.width(), l.height(), l.width(), l.height(), l.width(), l.height());

			double t = Theme.menuMotion() ? (System.currentTimeMillis() % 1_000_000) / 1000.0 : 0;
			if (Theme.menuMotion() && !plain) ambient(g, t);
			int liveTop = -1, liveBottom = Integer.MAX_VALUE;
			for (Tier tier : page.tiers()) {
				liveTop = Math.max(liveTop, tier.number());
				liveBottom = Math.min(liveBottom, tier.number());
			}
			if (liveTop > 0) liveWindow(g, font, l, liveTop, liveBottom);

			double k = HeartNodes.scale(l);
			HeartNodes.Art[] ornaments = HeartNodes.ornaments(tree.kind());
			if (!plain) {
				sprite(g, ornaments[0], cx + 2, cy + 2, k);
				sprite(g, ornaments[1], cx + l.width() - 2 - (int) (ornaments[1].w() * k), cy + l.height() - 2 - (int) (ornaments[1].h() * k), k);
			}

			Perk hovered = null;
			for (Perk p : tree.perks()) {
				int x = cx + l.x(p.tier(), p.col()), y = cy + l.y(p.tier(), p.col()), r = l.radius() + (p.core() ? 3 : 0);
				boolean live = page.rowOf(p.tier()) >= 0;
				if (p.affordable()) ring(g, x, y, r + 2 + (int) (Math.sin(t * 4) + 1), 0xFFFFE070, live ? 0.75f : 0.35f);
				HeartNodes.Art art = HeartNodes.of(tree.kind(), p);
				int w = (int) Math.round(art.w() * k), h = (int) Math.round(art.h() * k);
				sprite(g, art, x - w / 2, y - h / 2, k);
				if (Math.hypot(mx - x, my - y) <= r + 1) {
					hovered = p;
					ring(g, x, y, r + 2, 0xFFFFFFFF, 0.9f);
				}
				if (p.state() == State.UPGRADABLE) {
					int[] lv = p.level();
					int bw = w - 8, bx = x - bw / 2, by = y + h / 2;
					g.fill(bx - 1, by - 1, bx + bw + 1, by + 2, 0xE0140C06);
					if (lv[1] > 0) g.fill(bx, by, bx + bw * lv[0] / lv[1], by + 1, p.affordable() ? 0xFFFFE070 : 0xFF8BE36A);
					if (l.rowH() >= 26) {
						String text = String.valueOf(lv[0]);
						g.text(font, text, x + w / 2 - font.width(text) + 1, y + h / 2 - 8, p.affordable() ? Theme.YELLOW : Theme.WHITE, true);
					}
				}
			}
			if (planning) for (Perk p : tree.perks()) {
				if (!tree.planned(p)) continue;
				int x = cx + l.x(p.tier(), p.col()), y = cy + l.y(p.tier(), p.col()), r = l.radius() + (p.core() ? 3 : 0);
				ring(g, x, y, r + 3, 0xFF55FFFF, 0.9f);
				String text = String.valueOf(tree.plan(p));
				int tx = x - font.width(text) / 2, ty = y - r - 10;
				g.fill(tx - 2, ty - 1, tx + font.width(text) + 1, ty + 9, 0xD0101820);
				g.text(font, text, tx, ty, Theme.AQUA, true);
			}
			tierLabels(g, font, l, mx, my);
			sidebar(g, font, sideX, top, bottom, mx, my);
			if (hovered != null && planning) planTooltip(g, hovered, mx, my);
			else if (hovered != null) tooltip(g, font, hovered, mx, my);
		}

		private void bake() {
			dirty = false;
			art = HeartArt.paint(tree, layout, backdrop(tree.kind()));
			NativeImage img = new NativeImage(art.w, art.h, false);
			for (int y = 0; y < art.h; y++) for (int x = 0; x < art.w; x++) img.setPixel(x, y, art.px[y * art.w + x]);
			Textures.put(texture, img);
		}

		private void links(GuiGraphicsExtractor g) {
			for (int[] v : art.veins) {
				int steps = Math.max(Math.abs(v[2] - v[0]), Math.abs(v[3] - v[1]));
				for (int s = 0; s <= steps; s++) {
					int x = cx + v[0] + (v[2] - v[0]) * s / Math.max(1, steps), y = cy + v[1] + (v[3] - v[1]) * s / Math.max(1, steps);
					g.fill(x, y, x + 1, y + 1, 0xFF6A6A78);
				}
			}
		}

		private void ambient(GuiGraphicsExtractor g, double t) {
			int i = 0;
			for (int[] v : art.veins) {
				double f = (t * 0.45 + i++ * 0.37) % 1.0;
				int x = cx + (int) (v[0] + (v[2] - v[0]) * f), y = cy + (int) (v[1] + (v[3] - v[1]) * f);
				g.fill(x, y, x + 1, y + 1, tree.kind() == HeartKind.FOREST ? 0xFFFFF2A0 : 0xFFFFFFFF);
			}
			HeartLayout l = layout;
			for (int k = 0; k < 18; k++) {
				double seed = k * 12.9898;
				int x, y, color;
				if (tree.kind() == HeartKind.FOREST) {
					x = cx + (int) ((Math.sin(seed) * 0.5 + 0.5) * l.width() + Math.sin(t * 0.7 + k) * 10);
					y = cy + (int) ((Math.cos(seed * 1.3) * 0.5 + 0.5) * l.height() + Math.cos(t * 0.5 + k * 2) * 8);
					color = (int) ((Math.sin(t * 2.5 + k) * 0.5 + 0.5) * 200) << 24 | 0xC8FF6A;
				} else {
					double life = (t * 0.12 + k * 0.137) % 1.0;
					x = cx + (int) ((Math.sin(seed) * 0.5 + 0.5) * l.width() + Math.sin(t * 1.3 + k) * 3);
					y = cy + l.height() - (int) (life * l.height() * 0.7);
					color = (int) ((1 - life) * 220) << 24 | 0xFF8A30;
				}
				g.fill(x, y, x + 1, y + 1, color);
			}
		}

		private void liveWindow(GuiGraphicsExtractor g, Font font, HeartLayout l, int topTier, int bottomTier) {
			int y0 = cy + l.top(topTier), y1 = cy + l.bottom(bottomTier);
			int x0 = cx, x1 = cx + l.width();
			if (y0 > cy) g.fill(x0, cy, x1, y0, 0x50000000);
			if (y1 < cy + l.height()) g.fill(x0, y1, x1, cy + l.height(), 0x50000000);
			g.fill(x0, y0, x1, y0 + 1, 0xC0F2D27A);
			g.fill(x0, y1 - 1, x1, y1, 0xC0F2D27A);
			Theme.gem(g, x0 - 3, y0 - 3, Theme.AMBER);
			Theme.gem(g, x1 - 4, y0 - 3, Theme.AMBER);
			Theme.gem(g, x0 - 3, y1 - 4, Theme.AMBER);
			Theme.gem(g, x1 - 4, y1 - 4, Theme.AMBER);
		}

		private void tierLabels(GuiGraphicsExtractor g, Font font, HeartLayout l, int mx, int my) {
			for (int n = 1; n <= l.tiers(); n++) {
				Tier tier = tree.tier(n);
				String text = roman(n);
				boolean unlocked = tier != null && tier.unlocked();
				int color = tier == null ? Theme.DARK_GRAY : unlocked ? Theme.GOLD : Theme.GRAY;
				HeartNodes.Art stone = HeartNodes.tierStone(tree.kind(), unlocked);
				double k = Math.min(1, Math.min(l.rowH() - 4, 16) / (double) stone.h());
				int sw = (int) Math.round(stone.w() * k), sx = cx - 7 - sw;
				sprite(g, stone, sx, cy + l.y(n) - (int) Math.round(stone.h() * k) / 2, k);
				int x = sx - 3 - font.width(text), y = cy + l.y(n) - 4;
				g.text(font, text, x, y, color, true);
				if (tier != null && mx >= x - 2 && mx < cx - 6 && my >= y - 4 && my < y + 12) {
					List<Component> lines = new ArrayList<>();
					lines.add(RawText.fromLegacy(tier.name(), '§'));
					tier.lore().forEach(line -> lines.add(RawText.fromLegacy(line, '§')));
					g.setComponentTooltipForNextFrame(Minecraft.getInstance().font, lines, mx, my);
				}
			}
		}

		private void sidebar(GuiGraphicsExtractor g, Font font, int x, int top, int bottom, int mx, int my) {
			Theme.inset(g, x, top, SIDEBAR_W, bottom - top);
			int ix = x + 7, iw = SIDEBAR_W - 14, y = top + 7;
			g.text(font, "Treasury", ix, y, Theme.GOLD, true);
			y += 12;
			for (Currency c : tree.currencies()) {
				String label = c.label().startsWith("Token") ? "Tokens" : c.label().split(" ")[0];
				g.text(font, label, ix, y, Theme.GRAY, true);
				g.text(font, c.amount(), ix + iw - font.width(c.amount()), y, color(c.color()), true);
				y += 10;
			}
			y += 4;
			List<Perk> perks = tree.perks();
			long unlocked = perks.stream().filter(p -> p.state() != State.LOCKED).count();
			long maxed = perks.stream().filter(p -> p.state() == State.MAXED).count();
			g.text(font, "Perks", ix, y, Theme.GRAY, true);
			String count = unlocked + "/" + perks.size() + " §6" + maxed + "★";
			g.text(font, Component.literal(count), ix + iw - font.width(Component.literal(count)), y, Theme.GREEN, true);
			y += 10;
			for (Perk p : perks) {
				if (p.core()) {
					int[] lv = p.level();
					g.text(font, "Core", ix, y, Theme.GRAY, true);
					String s = lv[0] + "/" + lv[1];
					g.text(font, s, ix + iw - font.width(s), y, Theme.RED, true);
					y += 10;
				}
			}
			for (Perk p : perks) {
				if (p.ability() && p.selected()) {
					g.text(font, font.plainSubstrByWidth(p.plainName(), iw), ix, y, Theme.AMBER, true);
					y += 10;
				}
			}

			if (planning) y = plan(g, font, ix, iw, y + 4);

			buttons.clear();
			int by = y + 8;
			buttons.add(new Button(ix, by, iw, -1, planning ? "Planning: on" : "Plan upgrades", planning ? Theme.AQUA : Theme.GOLD, () -> planning = !planning));
			by += BUTTON_H + 2;
			if (planning && tree.hasPlan()) {
				buttons.add(new Button(ix, by, iw, -1, "Clear plan", Theme.RED, tree::clearPlan));
				by += BUTTON_H + 2;
			}
			if (page.scrollUp()) buttons.add(new Button(ix, by, iw, 8, "▲ Scroll Up", Theme.YELLOW));
			if (page.scrollUp()) by += BUTTON_H + 2;
			if (page.scrollDown()) buttons.add(new Button(ix, by, iw, 53, "▼ Scroll Down", Theme.YELLOW));
			if (page.scrollDown()) by += BUTTON_H + 2;
			for (Control c : page.controls()) {
				if (by + BUTTON_H > bottom - 26) break;
				String name = TabWidgets.strip(c.name()).strip();
				buttons.add(new Button(ix, by, iw, c.slot(), name, name.startsWith("Reset") ? Theme.RED : Theme.WHITE));
				by += BUTTON_H + 2;
			}
			for (Button b : buttons) {
				boolean hover = b.hit(mx, my);
				Theme.button(g, b.x, b.y, b.w, BUTTON_H, hover, false);
				String label = font.plainSubstrByWidth(b.label, b.w - 6);
				g.text(font, label, b.x + (b.w - font.width(label)) / 2 + 1, b.y + 4, b.color, true);
				if (hover && b.slot >= 0 && !Menus.stack(screen, b.slot).isEmpty()) g.setTooltipForNextFrame(Minecraft.getInstance().font, Menus.stack(screen, b.slot), mx, my);
			}
			g.text(font, planning ? "Click +1, right -1" : "Wheel: scroll", ix, bottom - 22, Theme.DARK_GRAY_ON_WOOD, true);
			g.text(font, planning ? "Shift: 10 levels" : "Edit inside the frame", ix, bottom - 12, Theme.DARK_GRAY_ON_WOOD, true);
		}

		private int plan(GuiGraphicsExtractor g, Font font, int ix, int iw, int y) {
			g.text(font, "Plan", ix, y, Theme.AQUA, true);
			y += 12;
			if (total == null) total = costs(tree.kind()).total(tree);
			if (total.need().isEmpty() && !total.unknown()) {
				g.text(font, font.plainSubstrByWidth("Click perks to plan", iw), ix, y, Theme.GRAY, true);
				return y + 10;
			}
			for (var e : total.need().entrySet()) {
				long have = owned(e.getKey()), need = e.getValue();
				String label = e.getKey().split(" ")[0];
				String value = (total.estimated() ? "≈" : "") + HeartCosts.compact(need);
				g.text(font, label, ix, y, Theme.GRAY, true);
				g.text(font, value, ix + iw - font.width(value), y, have >= need ? Theme.GREEN : Theme.RED, true);
				y += 10;
				if (have < need) {
					String missing = "-" + HeartCosts.compact(need - have);
					g.text(font, missing, ix + iw - font.width(missing), y, Theme.DARK_GRAY_ON_WOOD, true);
					y += 10;
				}
			}
			if (total.unknown()) {
				g.text(font, font.plainSubstrByWidth("? some costs unknown", iw), ix, y, Theme.DARK_GRAY_ON_WOOD, true);
				y += 10;
			}
			return y;
		}

		private long owned(String label) {
			for (Currency c : tree.currencies()) if (c.label().equalsIgnoreCase(label)) return HeartCosts.amount(c.amount());
			return 0;
		}

		private void planTooltip(GuiGraphicsExtractor g, Perk p, int mx, int my) {
			HeartCosts costs = costs(tree.kind());
			int now = costs.current(p), target = tree.plan(p), max = costs.max(p);
			List<Component> lines = new ArrayList<>();
			lines.add(RawText.fromLegacy(p.name(), '§'));
			lines.add(RawText.fromLegacy("§7Level §f" + now + (target > now ? " §8→ §b" + target : "") + "§8/" + max, '§'));
			Map<String, Long> need = new java.util.LinkedHashMap<>();
			boolean estimated = false, unknown = false;
			for (int lv = now; lv < target; lv++) {
				HeartCosts.Step s = costs.step(p, lv);
				if (s == null) {
					unknown = true;
					break;
				}
				estimated |= s.estimated();
				need.merge(s.powder(), s.amount(), Long::sum);
			}
			String prefix = "§7" + (target > now + 1 ? "Total: " : "Cost: ") + "§e" + (estimated ? "≈" : "");
			need.forEach((powder, amount) -> lines.add(RawText.fromLegacy(prefix + String.format(java.util.Locale.ROOT, "%,d", amount) + " §7" + powder, '§')));
			if (unknown) lines.add(RawText.fromLegacy("§8Cost unknown past what Hypixel showed", '§'));
			int core = coreLevel(costs);
			List<String> nowEffect = costs.effect(p.plainName(), now, core), planEffect = target > now ? costs.effect(p.plainName(), target, core) : List.of();
			if (!nowEffect.isEmpty() || !planEffect.isEmpty()) lines.add(Component.empty());
			if (!nowEffect.isEmpty()) {
				if (!planEffect.isEmpty()) lines.add(RawText.fromLegacy("§7Now:", '§'));
				for (String l : nowEffect) lines.add(RawText.fromLegacy(l, '§'));
			}
			if (!planEffect.isEmpty()) {
				lines.add(RawText.fromLegacy("§bAt level " + target + ":", '§'));
				for (String l : planEffect) lines.add(RawText.fromLegacy(l, '§'));
			}
			if (!nowEffect.isEmpty() || !planEffect.isEmpty()) lines.add(Component.empty());
			if (target < max) {
				HeartCosts.Step next = costs.step(p, target);
				if (next != null) lines.add(RawText.fromLegacy("§8Next: " + (next.estimated() ? "≈" : "") + String.format(java.util.Locale.ROOT, "%,d", next.amount()) + " " + next.powder(), '§'));
			}
			lines.add(Component.empty());
			lines.add(RawText.fromLegacy("§8Click +1, right click -1, shift: 10", '§'));
			g.setComponentTooltipForNextFrame(Minecraft.getInstance().font, lines, mx, my);
		}

		private int coreLevel(HeartCosts costs) {
			for (Perk p : tree.perks()) if (p.core()) return Math.max(costs.current(p), tree.plan(p));
			return 1;
		}

		private void replan(Perk p, int delta) {
			HeartCosts costs = costs(tree.kind());
			int target = Math.clamp(tree.plan(p) + delta, costs.current(p), costs.max(p));
			tree.plan(p, target > costs.current(p) ? target : 0);
			total = null;
		}

		private void tooltip(GuiGraphicsExtractor g, Font font, Perk p, int mx, int my) {
			int row = page.rowOf(p.tier());
			if (row >= 0) {
				ItemStack stack = Menus.stack(screen, row * 9 + p.col());
				if (!stack.isEmpty()) {
					g.setTooltipForNextFrame(Minecraft.getInstance().font, stack, mx, my);
					return;
				}
			}
			List<Component> lines = new ArrayList<>();
			lines.add(RawText.fromLegacy(p.name(), '§'));
			p.lore().forEach(line -> lines.add(RawText.fromLegacy(line, '§')));
			lines.add(Component.empty());
			lines.add(RawText.fromLegacy("§8Scroll to Tier " + p.tier() + " to edit it.", '§'));
			g.setComponentTooltipForNextFrame(Minecraft.getInstance().font, lines, mx, my);
		}

		@Override
		public boolean allowClick(MouseButtonEvent event) {
			double mx = event.x(), my = event.y();
			for (Button b : buttons) {
				if (b.hit(mx, my)) {
					if (b.action != null) b.action.run();
					else 					click(b.slot, Menus.button(event), ContainerInput.PICKUP);
					return false;
				}
			}
			if (layout == null) return false;
			if (planning) {
				for (Perk p : tree.perks()) {
					int x = cx + layout.x(p.tier(), p.col()), y = cy + layout.y(p.tier(), p.col()), r = layout.radius() + (p.core() ? 3 : 0);
					if (Math.hypot(mx - x, my - y) > r + 1) continue;
					int step = event.hasShiftDown() ? 10 : 1;
					replan(p, event.isRightMouse() ? -step : step);
					return false;
				}
				return false;
			}
			for (Perk p : tree.perks()) {
				int row = page.rowOf(p.tier());
				if (row < 0) continue;
				int x = cx + layout.x(p.tier(), p.col()), y = cy + layout.y(p.tier(), p.col()), r = layout.radius() + (p.core() ? 3 : 0);
				if (Math.hypot(mx - x, my - y) > r + 1) continue;
				boolean shift = event.isLeftMouse() && event.hasShiftDown();
				click(row * 9 + p.col(), shift ? 0 : Menus.button(event), shift ? ContainerInput.QUICK_MOVE : ContainerInput.PICKUP);
				return false;
			}
			return false;
		}

		@Override
		public boolean allowScroll(double amount) {
			long now = System.currentTimeMillis();
			if (amount == 0 || now - scrolledAt < SCROLL_GAP_MS) return false;
			if (amount > 0 ? page.scrollUp() : page.scrollDown()) {
				scrolledAt = now;
				click(amount > 0 ? 8 : 53, 0, ContainerInput.PICKUP);
			}
			return false;
		}

		@Override
		public void close() {
			data.save();
		}

		private void click(int slot, int button, ContainerInput input) {
			Menus.click(screen, slot, button, input);
		}
	}

	private static void sprite(GuiGraphicsExtractor g, HeartNodes.Art art, int x, int y, double k) {
		Identifier id = Identifier.fromNamespaceAndPath("loki", "heart/" + art.name());
		g.blitSprite(GuiPipeline.TEXTURED, id, x, y, (int) Math.round(art.w() * k), (int) Math.round(art.h() * k));
	}

	private static void ring(GuiGraphicsExtractor g, int cx, int cy, int r, int rgb, float alpha) {
		int c = (int) (alpha * 255) << 24 | rgb & 0xFFFFFF;
		int steps = r * 7;
		int lastX = Integer.MIN_VALUE, lastY = Integer.MIN_VALUE;
		for (int i = 0; i < steps; i++) {
			double a = i * 2 * Math.PI / steps;
			int x = cx + (int) Math.round(Math.cos(a) * r), y = cy + (int) Math.round(Math.sin(a) * r);
			if (x == lastX && y == lastY) continue;
			g.fill(x, y, x + 1, y + 1, c);
			lastX = x;
			lastY = y;
		}
	}

	private static final String[] ROMAN = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI", "XII", "XIII", "XIV", "XV"};

	private static String roman(int n) {
		return n >= 1 && n <= ROMAN.length ? ROMAN[n - 1] : String.valueOf(n);
	}

	private static final int[] CODES = {0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
			0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF};

	private static int color(char code) {
		int i = Character.digit(code, 16);
		return 0xFF000000 | (i < 0 ? 0xAAAAAA : CODES[i]);
	}

	private HeartScreen() {}
}
