package br.com.crowrvo.loki.inventory.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.codex.infra.SkyItems;
import br.com.crowrvo.loki.shared.skyblock.infra.WorldInfo;
import br.com.crowrvo.loki.shared.ui.Theme;
import br.com.crowrvo.loki.shared.ui.mixin.ContainerScreenAccessor;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.Font;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public final class QuickAccess {
	public enum Button {
		STORAGE("Storage", "menu_storage", null, "storage"),
		SACKS("Sacks", null, "LARGE_ENCHANTED_MINING_SACK", "sacks"),
		FAST_TRAVEL("Fast Travel", "menu_fast_travel", null, "warp"),
		AUCTION_HOUSE("Auction House", "menu_auction_house", null, "ah"),
		BAZAAR("Bazaar", "menu_bazaar", null, "bz"),
		PETS("Pets", "menu_pets", null, "pets"),
		LOADOUTS("Loadouts", "menu_wardrobe", null, "loadout"),
		WARDROBE("Wardrobe", "menu_wardrobe", null, "wardrobe"),
		ACCESSORY_BAG("Accessory Bag", "menu_accessory_bag", null, "accessories"),
		TRADES("Trades", "menu_trades", null, "trades"),
		CRAFTING("Crafting Table", null, "minecraft:crafting_table", "craft"),
		QUIVER("Quiver", "menu_quiver", null, "quiver"),
		COLLECTIONS("Collections", "menu_collections", null, "collection"),
		SKILLS("Skills", "menu_skills", null, "skills"),
		CALENDAR("Calendar", "menu_calendar", null, "calendar"),
		SKYBLOCK_MENU("SkyBlock Menu", "menu_skyblock_menu", null, "sbmenu"),
		SETTINGS("Settings", "menu_settings", null, "settings");

		final String label, icon, item, command;

		Button(String label, String icon, String item, String command) {
			this.label = label;
			this.icon = icon;
			this.item = item;
			this.command = command;
		}

		@Override
		public String toString() {
			return label;
		}
	}

	private static final int SIZE = 20, STEP = 22, FRAME = 14;

	private record Spot(Button button, int x, int y) {}

	public static void register() {
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (!(screen instanceof InventoryScreen inv) || !InventoryScreens.trimmed(screen)) return;
			ScreenEvents.afterBackground(screen).register((s, g) -> render(g, inv, g.mouseX(), g.mouseY()));
			ScreenMouseEvents.allowMouseClick(screen).register((s, e) -> {
				Spot spot = at(inv, e.x(), e.y());
				if (spot == null || !e.isLeftMouse()) return true;
				var player = Minecraft.getInstance().player;
				if (player != null) player.connection.sendCommand(spot.button.command);
				return false;
			});
		});
	}

	private static boolean shown() {
		return !LokiClient.CONFIG.inventory.quickAccess.isEmpty() && WorldInfo.skyBlockSidebar();
	}

	private static List<Spot> layout(InventoryScreen screen) {
		if (!shown()) return List.of();
		ContainerScreenAccessor acc = (ContainerScreenAccessor) screen;
		int l = acc.loki$left(), t = acc.loki$top(), w = acc.loki$width(), h = acc.loki$height();
		int frame = InventoryScreens.redesigned(screen) ? FRAME : 0;
		int perRow = Math.max(1, (w + 2 * frame + 2) / STEP);
		List<Button> buttons = LokiClient.CONFIG.inventory.quickAccess;
		List<Spot> out = new java.util.ArrayList<>();
		int below = Math.min(perRow, buttons.size());
		row(buttons.subList(0, below), l + w / 2, t + h + frame + 3, out);
		if (buttons.size() > below) row(buttons.subList(below, Math.min(buttons.size(), below + perRow)), l + w / 2, t - frame - 3 - SIZE, out);
		return out;
	}

	private static void row(List<Button> buttons, int center, int y, List<Spot> out) {
		int x = center - (buttons.size() * STEP - 2) / 2;
		for (Button b : buttons) {
			out.add(new Spot(b, x, y));
			x += STEP;
		}
	}

	private static Spot at(InventoryScreen screen, double mx, double my) {
		for (Spot s : layout(screen)) {
			if (mx >= s.x && mx < s.x + SIZE && my >= s.y && my < s.y + SIZE) return s;
		}
		return null;
	}

	private static void render(GuiGraphicsExtractor g, InventoryScreen screen, int mx, int my) {
		for (Spot s : layout(screen)) {
			boolean hover = mx >= s.x && mx < s.x + SIZE && my >= s.y && my < s.y + SIZE;
			Theme.button(g, s.x, s.y, SIZE, SIZE, hover, false);
			if (s.button.icon != null) Theme.glyph(g, s.button.icon, s.x + 2, s.y + 2, 16);
			else g.item(s.button.item.startsWith("minecraft:")
					? new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(s.button.item))) : SkyItems.stack(s.button.item), s.x + 2, s.y + 2);
			if (hover) label(g, screen, s);
		}
	}

	private static void label(GuiGraphicsExtractor g, InventoryScreen screen, Spot s) {
		Font font = Theme.font();
		int w = font.width(s.button.label) + 10, h = 14;
		int x = Math.clamp(s.x + SIZE / 2 - w / 2, 2, g.guiWidth() - w - 2);
		boolean under = s.y > ((ContainerScreenAccessor) screen).loki$top();
		int y = under ? s.y + SIZE + 2 : s.y - h - 2;
		if (y + h > g.guiHeight()) y = s.y - h - 2;
		if (y < 0) y = s.y + SIZE + 2;
		Theme.inset(g, x, y, w, h);
		g.text(font, s.button.label, x + 5, y + 3, Theme.GOLD, true);
	}

	private QuickAccess() {}
}
