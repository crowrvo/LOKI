package br.com.crowrvo.loki.inventory.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.inventory.mixin.RecipeBookScreenAccessor;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

public final class InventoryScreens {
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

	private InventoryScreens() {}
}
