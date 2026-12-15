package br.com.crowrvo.loki.hall.ui;

import com.mojang.blaze3d.platform.InputConstants;
import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.codex.ui.CodexPanel;
import br.com.crowrvo.loki.hall.domain.HallEntry;
import br.com.crowrvo.loki.hall.domain.HallPreview;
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
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ContainerInput;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class HallScreen {
	private static final long REFRESH_MS = 250;

	public static void register() {
		MenuRedesigns.register(screen -> {
			if (!LokiClient.CONFIG.menus.skyblockMenu) return null;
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
		final Map<HallEntry, MenuSlot> slots = new EnumMap<>(HallEntry.class);
		final Map<HallEntry, HallPreview> previews = new EnumMap<>(HallEntry.class);
		final List<Hit> hits = new ArrayList<>();
		long readAt;

		View(AbstractContainerScreen<?> screen) {
			this.screen = screen;
		}

		private void read() {
			long now = System.currentTimeMillis();
			if (now - readAt < REFRESH_MS && !slots.isEmpty()) return;
			readAt = now;
			slots.clear();
			previews.clear();
			for (MenuSlot s : Menus.slots(screen)) {
				String name = TabWidgets.strip(s.name()).strip();
				if (name.isEmpty()) continue;
				HallEntry e = HallEntry.of(name);
				if (e == null) continue;
				slots.put(e, s);
				previews.put(e, HallPreview.of(e, s.lore()));
			}
		}

		HallPreview preview(HallEntry e) {
			return previews.getOrDefault(e, HallPreview.NONE);
		}

		static boolean inRift() {
			return Islands.RIFT.contains(WorldInfo.area());
		}

		boolean rift(HallEntry e) {
			MenuSlot s = slots.get(e);
			return s != null && e.riftName() != null && TabWidgets.strip(s.name()).strip().equals(e.riftName());
		}

		String label(HallEntry e) {
			return inRift() && e.riftName() != null ? e.riftName() : e.label();
		}

		boolean present(HallEntry e) {
			if (!e.inMenu()) return e != HallEntry.CRAFTS || StashTracker.enabled();
			return slots.containsKey(e);
		}

		@Override
		public void render(GuiGraphicsExtractor g, int mx, int my) {
			read();
			hits.clear();
			HallMinimal.render(this, g, Theme.font(), mx, my);
		}

		void tooltip(GuiGraphicsExtractor g, HallEntry e, int mx, int my) {
			Minecraft mc = Minecraft.getInstance();
			if (e.inMenu()) {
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
				default -> "";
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
			return false;
		}

		void perform(HallEntry e, int button) {
			if (e == null) return;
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
			return false;
		}

		@Override
		public void close() {}
	}

	private HallScreen() {}
}
