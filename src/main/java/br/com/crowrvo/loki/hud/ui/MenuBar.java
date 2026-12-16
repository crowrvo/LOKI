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
	private static final int EDGE = 1;
	private static final Map<MenuButton, KeyMapping> KEYS = new EnumMap<>(MenuButton.class);

	private static final List<Identifier> BOTTOM = List.of(VanillaHudElements.HOTBAR, VanillaHudElements.ARMOR_BAR,
			VanillaHudElements.HEALTH_BAR, VanillaHudElements.FOOD_BAR, VanillaHudElements.AIR_BAR, VanillaHudElements.MOUNT_HEALTH,
			VanillaHudElements.INFO_BAR, VanillaHudElements.EXPERIENCE_LEVEL, VanillaHudElements.HELD_ITEM_TOOLTIP,
			VanillaHudElements.SPECTATOR_TOOLTIP, VanillaHudElements.OVERLAY_MESSAGE);

	public static void register() {
		for (MenuButton b : MenuButton.values()) {
			if (b == MenuButton.SKYBLOCK_MENU) continue;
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
			HudElementRegistry.replaceElement(id, original -> (g, delta) -> {
				int lift = lift();
				if (lift == 0) {
					original.extractRenderState(g, delta);
					return;
				}
				g.pose().pushMatrix();
				g.pose().translate(id == VanillaHudElements.HOTBAR ? hotbarShift() : 0, -lift);
				original.extractRenderState(g, delta);
				g.pose().popMatrix();
			});
		}
		HudElementRegistry.attachElementBefore(VanillaHudElements.HOTBAR, Identifier.fromNamespaceAndPath("loki", "bar"),
				(g, delta) -> render(g));
	}

	public static int lift() {
		HudConfig c = LokiClient.CONFIG.hud;
		Minecraft mc = Minecraft.getInstance();
		return c.enabled && c.menuBar && mc.player != null && !mc.player.isSpectator() && !DungeonFocus.hidesBar() ? (Theme.saga() ? Theme.STRIP_H : Theme.BAR_LIFT) : 0;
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
		if (Theme.saga()) {
			strip(g, font, w, h);
			return;
		}
		int housingW = Theme.BAR_HOUSING_W - 2 * hotbarShift(), housingX = cx - housingW / 2, wingY = h - Theme.BAR_WING_H;
		int leftEnd = housingX + Theme.BAR_WELL_X / 2, rightStart = housingX + housingW - Theme.BAR_WELL_X / 2;
		boolean sky = WorldInfo.skyBlockSidebar();
		int trayEnd = w - EDGE - Theme.BAR_TRAY_OUTER;

		if (!Theme.saga()) for (int i = 0; i < 6; i++) g.fill(0, wingY - 6 + i, w, wingY - 5 + i, (6 + i * 8) << 24);
		Theme.barWing(g, EDGE, wingY, leftEnd - EDGE, true);
		Theme.barWing(g, rightStart, wingY, w - EDGE - rightStart, false);
		StatusHud.drawers(g);
		Theme.barHousing(g, housingX, h - Theme.BAR_HOUSING_H, housingW);

		int textY = wingY + 7;
		if (sky) {
			Sidebar s = WorldInfo.sidebar();
			currencies(g, font, s, EDGE + Theme.BAR_TRAY_OUTER, leftEnd - Theme.BAR_TRAY_INNER, textY, true);
			where(g, font, s, rightStart + Theme.BAR_TRAY_INNER + 2, trayEnd, textY, true);
		}
	}

	private static void strip(GuiGraphicsExtractor g, Font font, int w, int h) {
		int y = h - Theme.STRIP_H;
		Theme.strip(g, 0, y, w, Theme.STRIP_H);
		StatusHud.drawers(g);
		if (!WorldInfo.skyBlockSidebar()) return;
		Sidebar s = WorldInfo.sidebar();
		int textY = y + 3, pad = 6;
		int span = w / 3, money = Math.max(0, currencies(g, font, s, 0, span, textY, false) - 8);
		currencies(g, font, s, (w - money) / 2, (w + money) / 2 + 1, textY, true);
		int width = where(g, font, s, 0, span - pad, textY, false);
		where(g, font, s, w - pad - width, w - pad, textY, true);
	}

	private static final int DARK_GREEN = 0xFF00AA00, SAWDUST = 0xFFD8A866, MOTES = 0xFFAA00AA;

	private static int currencies(GuiGraphicsExtractor g, Font font, Sidebar s, int x, int limit, int y, boolean paint) {
		int start = x;
		List<TabWidgets.Section> tab = WorldInfo.tab();
		String area = WorldInfo.area();
		if (Islands.RIFT.contains(area)) {
			x = counter(g, font, "motes_small", s.currencies().get("Motes"), x, y, limit, MOTES, paint);
			return x - start;
		}
		x = counter(g, font, "coin_small", s.currencies().getOrDefault("Purse", s.currencies().get("Piggy")), x, y, limit, Theme.GOLD, paint);
		x = counter(g, font, "bits_small", s.currencies().get("Bits"), x, y, limit, Theme.AQUA, paint);
		x = counter(g, font, "gems_small", s.currencies().getOrDefault("Gems", TabWidgets.field(tab, null, "Gems")), x, y, limit, Theme.GREEN, paint);
		if (Islands.mining(area)) {
			x = counter(g, font, "mithril_small", TabWidgets.field(tab, "Powders", "Mithril"), x, y, limit, DARK_GREEN, paint);
			x = counter(g, font, "gemstone_small", TabWidgets.field(tab, "Powders", "Gemstone"), x, y, limit, Theme.LIGHT_PURPLE, paint);
			x = counter(g, font, "glacite_small", TabWidgets.field(tab, "Powders", "Glacite"), x, y, limit, Theme.AQUA, paint);
		}
		if (area.equals("Garden")) {
			x = counter(g, font, "copper_small", s.currencies().getOrDefault("Brass", s.currencies().get("Copper")), x, y, limit, Theme.RED, paint);
			x = counter(g, font, "sawdust_small", s.currencies().get("Sowdust"), x, y, limit, SAWDUST, paint);
		}
		return x - start;
	}

	private static int counter(GuiGraphicsExtractor g, Font font, String glyph, String value, int x, int y, int limit, int color, boolean paint) {
		if (value == null) return x;
		int end = draw(g, font, glyph, TabWidgets.strip(value), x, y, limit, color, paint);
		return end == x ? x : end + 8;
	}

	private static int draw(GuiGraphicsExtractor g, Font font, String glyph, String value, int x, int y, int limit, int color, boolean paint) {
		if (x + 11 + font.width(value) > limit) value = value.replaceAll(" \\(.*\\)$", "");
		if (x + 11 + font.width(value) > limit) return x;
		if (paint) {
			Theme.glyph(g, glyph, x, y - 1, 9);
			g.text(font, value, x + 11, y, color, true);
		}
		return x + 11 + font.width(value);
	}

	private static final Pattern CLOCK = Pattern.compile("^(\\d{1,2}):(\\d{2})(am|pm)");

	private static int where(GuiGraphicsExtractor g, Font font, Sidebar s, int x, int limit, int y, boolean paint) {
		String area = WorldInfo.area();
		int start = x;
		if (area != null && !area.isEmpty() && !area.equalsIgnoreCase(s.location())) {
			Component island = Component.literal(area).withStyle(ChatFormatting.GOLD);
			if (x + font.width(island) > limit) return x - start;
			if (paint) g.text(font, island, x, y, Theme.WHITE, true);
			x += font.width(island);
		}
		if (!s.location().isEmpty()) {
			if (x > start) x = separator(g, font, x, y, paint);
			Component place = Component.literal(s.location()).withStyle(ChatFormatting.AQUA);
			if (x + font.width(place) > limit) return x - start;
			if (paint) g.text(font, place, x, y, Theme.WHITE, true);
			x += font.width(place);
		}
		Matcher m = CLOCK.matcher(s.time());
		if (m.find()) {
			if (x > start) x = separator(g, font, x, y, paint);
			String time = m.group(1) + ":" + m.group(2) + m.group(3);
			int hour = Integer.parseInt(m.group(1)) % 12 + (m.group(3).equals("pm") ? 12 : 0);
			if (x + 11 + font.width(time) > limit) return x - start;
			if (paint) Theme.glyph(g, hour >= 6 && hour < 20 ? "sun_small" : "moon_small", x, y - 1, 9);
			if (paint) g.text(font, time, x + 11, y, Theme.YELLOW, true);
			x += 11 + font.width(time) + 10;
		}
		if (!s.date().isEmpty() && x + font.width(s.date()) <= limit) {
			if (paint) g.text(font, s.date(), x, y, Theme.GRAY, true);
			x += font.width(s.date());
		}
		return x - start;
	}

	private static int separator(GuiGraphicsExtractor g, Font font, int x, int y, boolean paint) {
		if (paint) g.text(font, "-", x + 4, y, Theme.DARK_GRAY_ON_WOOD, true);
		return x + 8 + font.width("-");
	}

	private MenuBar() {}
}
