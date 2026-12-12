package br.com.crowrvo.loki.hud.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.codex.infra.SkyItems;
import br.com.crowrvo.loki.dungeon.infra.DungeonFocus;
import br.com.crowrvo.loki.hud.HudConfig;
import br.com.crowrvo.loki.hud.infra.HudLayouts;
import br.com.crowrvo.loki.shared.skyblock.domain.Islands;
import br.com.crowrvo.loki.shared.skyblock.domain.Sidebar;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;
import br.com.crowrvo.loki.shared.skyblock.infra.WorldInfo;
import br.com.crowrvo.loki.shared.ui.Theme;
import br.com.crowrvo.loki.shared.ui.Theme.BarButton;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class MenuBar {
	private static final int EDGE = 1, MIN_TRAY = 110;
	private static final Map<MenuButton, KeyMapping> KEYS = new EnumMap<>(MenuButton.class);

	private static final List<Identifier> BOTTOM = List.of(VanillaHudElements.HOTBAR, VanillaHudElements.ARMOR_BAR,
			VanillaHudElements.HEALTH_BAR, VanillaHudElements.FOOD_BAR, VanillaHudElements.AIR_BAR, VanillaHudElements.MOUNT_HEALTH,
			VanillaHudElements.INFO_BAR, VanillaHudElements.EXPERIENCE_LEVEL, VanillaHudElements.HELD_ITEM_TOOLTIP,
			VanillaHudElements.SPECTATOR_TOOLTIP, VanillaHudElements.OVERLAY_MESSAGE);

	public static void register() {
		for (MenuButton b : MenuButton.values()) {
			KEYS.put(b, KeyMappingHelper.registerKeyMapping(new KeyMapping("key.loki.menu." + b.name().toLowerCase(),
					InputConstants.Type.KEYBOARD, b.defaultKey, LokiClient.KEYS)));
		}
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			for (var e : KEYS.entrySet()) {
				while (e.getValue().consumeClick()) press(e.getKey());
			}
			skipHiddenSlot(mc);
		});
		for (Identifier id : BOTTOM) {
			HudElementRegistry.replaceElement(id, original -> (g, d) -> {
				int lift = lift();
				if (lift == 0) {
					original.extractRenderState(g, d);
					return;
				}
				g.pose().pushMatrix();
				g.pose().translate(id == VanillaHudElements.HOTBAR ? hotbarShift() : 0, -lift);
				original.extractRenderState(g, d);
				g.pose().popMatrix();
			});
		}
		HudElementRegistry.attachElementBefore(VanillaHudElements.HOTBAR, Identifier.fromNamespaceAndPath("loki", "bar"),
				(g, d) -> render(g));
	}

	public static int lift() {
		HudConfig c = LokiClient.CONFIG.hud;
		Minecraft mc = Minecraft.getInstance();
		return c.enabled && c.menuBar && mc.player != null && !mc.player.isSpectator() && !DungeonFocus.hidesBar() ? Theme.BAR_LIFT : 0;
	}

	public static String keyName(MenuButton b) {
		KeyMapping key = KEYS.get(b);
		return key == null || key.isUnbound() ? "" : key.getTranslatedKeyMessage().getString();
	}

	private static void press(MenuButton b) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.gui.screen() != null) return;
		if (b.panel != null) {
			InfoHud.toggle(b.panel);
			return;
		}
		MenuButton.Variant v = b.in(WorldInfo.area());
		if (v != null && WorldInfo.skyBlockSidebar()) mc.player.connection.sendCommand(v.command());
	}

	private record Placed(MenuButton button, MenuButton.Variant variant, BarButton size, int x, int y) {}

	public static int hotbarSlots() {
		HudConfig c = LokiClient.CONFIG.hud;
		Minecraft mc = Minecraft.getInstance();
		if (lift() == 0 || !c.hotbar || !c.hideMenuSlot || !WorldInfo.skyBlockSidebar()) return 9;
		return "SKYBLOCK_MENU".equals(SkyItems.idOf(mc.player.getInventory().getItem(8))) ? 8 : 9;
	}

	public static int hotbarShift() {
		return (9 - hotbarSlots()) * 10;
	}

	public static int chatBottom() {
		var window = Minecraft.getInstance().getWindow();
		int under = HudLayouts.bottomLeftTop(window.getGuiScaledWidth(), window.getGuiScaledHeight());
		return Math.max(lift() > 0 ? Theme.BAR_HOUSING_H + 6 : 40, under > 0 ? under + 4 : 0);
	}

	private static void skipHiddenSlot(Minecraft mc) {
		if (mc.player == null) return;
		var inv = mc.player.getInventory();
		int sel = inv.getSelectedSlot();
		if (sel == 8 && hotbarSlots() == 8) {
			inv.setSelectedSlot(lastSelected == 0 ? 7 : lastSelected == 7 ? 0 : lastSelected);
			sel = inv.getSelectedSlot();
		}
		lastSelected = sel;
	}

	private static int lastSelected;

	private static void render(GuiGraphicsExtractor g) {
		if (lift() == 0) return;
		Font font = Theme.font();
		int w = g.guiWidth(), h = g.guiHeight(), cx = w / 2;
		int housingW = Theme.BAR_HOUSING_W - 2 * hotbarShift(), housingX = cx - housingW / 2, wingY = h - Theme.BAR_WING_H;
		int leftEnd = housingX + Theme.BAR_WELL_X / 2, rightStart = housingX + housingW - Theme.BAR_WELL_X / 2;
		boolean sky = WorldInfo.skyBlockSidebar();
		List<Placed> buttons = layout(sky, w, h, rightStart + Theme.BAR_TRAY_INNER + MIN_TRAY);
		int trayEnd = buttons.isEmpty() ? w - EDGE - Theme.BAR_TRAY_OUTER : buttons.getFirst().x - 4;

		for (int i = 0; i < 6; i++) g.fill(0, wingY - 6 + i, w, wingY - 5 + i, (6 + i * 8) << 24);
		Theme.barWing(g, EDGE, wingY, leftEnd - EDGE, true);
		Theme.barWing(g, rightStart, wingY, w - EDGE - rightStart, false);
		StatusHud.drawers(g);
		Theme.barHousing(g, housingX, h - Theme.BAR_HOUSING_H, housingW);

		int textY = wingY + 7;
		if (sky) {
			Sidebar s = WorldInfo.sidebar();
			currencies(g, font, s, EDGE + Theme.BAR_TRAY_OUTER, leftEnd - Theme.BAR_TRAY_INNER, textY);
			where(g, font, s, rightStart + Theme.BAR_TRAY_INNER + 2, trayEnd, textY);
		}
		for (Placed p : buttons) button(g, font, p);
	}

	private static List<Placed> layout(boolean sky, int w, int h, int limit) {
		MenuButton.Variant v = MenuButton.SKYBLOCK_MENU.in(WorldInfo.area());
		BarButton size = BarButton.LARGE;
		int x = w - EDGE - size.w;
		if (!sky || v == null || x < limit) return List.of();
		return List.of(new Placed(MenuButton.SKYBLOCK_MENU, v, size, x, h - size.h - 1));
	}

	private static void button(GuiGraphicsExtractor g, Font font, Placed p) {
		MenuButton b = p.button;
		Theme.barButton(g, p.size, p.x, p.y, b.panel != null && InfoHud.isOpen(b.panel));
		boolean large = p.size == BarButton.LARGE;
		int icon = large ? 24 : 16;
		Theme.glyph(g, "menu_" + p.variant.icon() + (large ? "_large" : ""), p.x + (p.size.w - icon) / 2, p.y + (p.size.h - icon) / 2, icon);
		String key = keyName(b);
		if (key.isEmpty() || key.length() > 3) return;
		int kx = p.x + p.size.w - font.width(key) + (large ? -3 : 1), ky = p.y + p.size.h - (large ? 10 : 7);
		g.text(font, key, kx, ky, Theme.YELLOW, true);
	}

	private static final int DARK_GREEN = 0xFF00AA00, SAWDUST = 0xFFD8A866, MOTES = 0xFFAA00AA;

	private static void currencies(GuiGraphicsExtractor g, Font font, Sidebar s, int x, int limit, int y) {
		List<TabWidgets.Section> tab = WorldInfo.tab();
		String area = WorldInfo.area();
		if (Islands.RIFT.contains(area)) {
			counter(g, font, "motes_small", s.currencies().get("Motes"), x, y, limit, MOTES);
			return;
		}
		x = counter(g, font, "coin_small", s.currencies().getOrDefault("Purse", s.currencies().get("Piggy")), x, y, limit, Theme.GOLD);
		x = counter(g, font, "bits_small", s.currencies().get("Bits"), x, y, limit, Theme.AQUA);
		x = counter(g, font, "gems_small", s.currencies().getOrDefault("Gems", TabWidgets.field(tab, null, "Gems")), x, y, limit, Theme.GREEN);
		if (Islands.mining(area)) {
			x = counter(g, font, "mithril_small", TabWidgets.field(tab, "Powders", "Mithril"), x, y, limit, DARK_GREEN);
			x = counter(g, font, "gemstone_small", TabWidgets.field(tab, "Powders", "Gemstone"), x, y, limit, Theme.LIGHT_PURPLE);
			counter(g, font, "glacite_small", TabWidgets.field(tab, "Powders", "Glacite"), x, y, limit, Theme.AQUA);
		}
		if (area.equals("Garden")) {
			x = counter(g, font, "copper_small", s.currencies().get("Copper"), x, y, limit, Theme.RED);
			counter(g, font, "sawdust_small", s.currencies().get("Sowdust"), x, y, limit, SAWDUST);
		}
	}

	private static int counter(GuiGraphicsExtractor g, Font font, String glyph, String value, int x, int y, int limit, int color) {
		if (value == null) return x;
		int end = draw(g, font, glyph, TabWidgets.strip(value), x, y, limit, color);
		return end == x ? x : end + 8;
	}

	private static int draw(GuiGraphicsExtractor g, Font font, String glyph, String value, int x, int y, int limit, int color) {
		if (x + 11 + font.width(value) > limit) value = value.replaceAll(" \\(.*\\)$", "");
		if (x + 11 + font.width(value) > limit) return x;
		Theme.glyph(g, glyph, x, y - 1, 9);
		g.text(font, value, x + 11, y, color, true);
		return x + 11 + font.width(value);
	}

	private static final Pattern CLOCK = Pattern.compile("^(\\d{1,2}):(\\d{2})(am|pm)");

	private static void where(GuiGraphicsExtractor g, Font font, Sidebar s, int x, int limit, int y) {
		if (!s.location().isEmpty()) {
			Component place = Component.literal("⏣ " + s.location()).withStyle(ChatFormatting.AQUA);
			if (x + font.width(place) > limit) return;
			g.text(font, place, x, y, Theme.WHITE, true);
			x += font.width(place) + 14;
		}
		Matcher m = CLOCK.matcher(s.time());
		if (m.find()) {
			String time = m.group(1) + ":" + m.group(2) + m.group(3);
			int hour = Integer.parseInt(m.group(1)) % 12 + (m.group(3).equals("pm") ? 12 : 0);
			if (x + 11 + font.width(time) > limit) return;
			Theme.glyph(g, hour >= 6 && hour < 20 ? "sun_small" : "moon_small", x, y - 1, 9);
			g.text(font, time, x + 11, y, Theme.YELLOW, true);
			x += 11 + font.width(time) + 10;
		}
		if (!s.date().isEmpty() && x + font.width(s.date()) <= limit) g.text(font, s.date(), x, y, Theme.GRAY, true);
	}

	private MenuBar() {}
}
