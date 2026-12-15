package br.com.crowrvo.loki.inventory.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.codex.infra.SkyItems;
import br.com.crowrvo.loki.inventory.mixin.RecipeBookScreenAccessor;
import br.com.crowrvo.loki.shared.ui.Theme;
import br.com.crowrvo.loki.shared.ui.mixin.ContainerScreenAccessor;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;

public final class InventoryScreens {
	private static final String[] ARMOR = {"helmet", "chestplate", "leggings", "boots"};

	public static void register() {
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (!trimmed(screen)) return;
			Screens.getWidgets(screen).removeIf(widget -> widget instanceof ImageButton);
			var book = ((RecipeBookScreenAccessor) screen).loki$recipeBook();
			if (book.isVisible()) {
				book.toggleVisibility();
				screen.resize(w, h);
			}
		});
	}

	public static boolean hidesSlot(Slot slot) {
		return slot.getContainerSlot() == Inventory.SLOT_OFFHAND && slot.container instanceof Inventory
				&& trimmed(Minecraft.getInstance().gui.screen());
	}

	public static boolean trimmed(Screen screen) {
		return screen instanceof InventoryScreen && LokiClient.CONFIG.inventory.redesign;
	}

	public static boolean redesigned(Screen screen) {
		return trimmed(screen) && !Theme.plain();
	}

	public static void background(GuiGraphicsExtractor g, InventoryScreen screen) {
		ContainerScreenAccessor acc = (ContainerScreenAccessor) screen;
		int l = acc.loki$left(), t = acc.loki$top();
		AbstractContainerMenu menu = screen.getMenu();
		Theme.panel(g, l - 14, t - 14, 204, 194);

		Theme.inset(g, l + 25, t + 7, 51, 72);
		for (int i = 0; i < 4; i++) armorSlot(g, menu, 5 + i, ARMOR[i], l + 8, t + 8 + i * 18);
		if (EquipmentColumn.enabled(screen)) EquipmentColumn.draw(g, l, t);

		g.text(Theme.font(), "Crafting", l + 97, t + 6, Theme.GOLD, true);
		for (int i = 0; i < 4; i++) Theme.slot(g, l + 98 + i % 2 * 18, t + 18 + i / 2 * 18);
		Theme.glyph(g, "inv_arrow", l + 134, t + 32, 16, 9);
		Theme.resultSlot(g, l + 154, t + 28);

		for (int i = 0; i < 27; i++) Theme.slot(g, l + 8 + i % 9 * 18, t + 84 + i / 9 * 18);
		for (int i = 0; i < 9; i++) {
			int x = l + 8 + i * 18, y = t + 142;
			Theme.slot(g, x, y);
			if ("SKYBLOCK_MENU".equals(SkyItems.idOf(menu.getSlot(36 + i).getItem()))) g.fill(x, y, x + 16, y + 16, 0x38FFD24A);
		}
	}

	private static void armorSlot(GuiGraphicsExtractor g, AbstractContainerMenu menu, int slot, String marker, int x, int y) {
		if (menu.getSlot(slot).getItem().isEmpty()) Theme.markedSlot(g, marker, x, y);
		else Theme.slot(g, x, y);
	}

	private InventoryScreens() {}
}
