package br.com.crowrvo.loki.inventory.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.inventory.infra.Equipment;
import br.com.crowrvo.loki.shared.skyblock.infra.WorldInfo;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.shared.ui.Mouse;
import br.com.crowrvo.loki.shared.ui.Theme;
import br.com.crowrvo.loki.shared.ui.mixin.ContainerScreenAccessor;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class EquipmentColumn {
	private static final String[] NAMES = {"Necklace", "Cloak", "Belt", "Gloves"};
	private static final int X = 78, Y = 8;

	public static void register() {
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (!(screen instanceof InventoryScreen inv) || !InventoryScreens.trimmed(screen)) return;
			ScreenEvents.afterBackground(screen).register((s, g, mx, my, delta) -> {
				if (shown()) render(g, inv, mx, my);
			});
			ScreenMouseEvents.allowMouseClick(screen).register((s, e) -> {
				if (!shown() || !Mouse.left(e) || slotAt(inv, e.x(), e.y()) < 0) return true;
				if (mc.player != null) mc.player.connection.sendCommand("equipment");
				return false;
			});
		});
	}

	private static boolean shown() {
		return LokiClient.CONFIG.inventory.equipment && WorldInfo.skyBlockSidebar();
	}

	private static void render(GuiGraphicsExtractor g, InventoryScreen screen, int mx, int my) {
		ContainerScreenAccessor acc = (ContainerScreenAccessor) screen;
		int left = acc.loki$left() + X, top = acc.loki$top() + Y;
		List<ItemStack> items = Equipment.worn();
		Minecraft mc = Minecraft.getInstance();
		for (int i = 0; i < NAMES.length; i++) {
			int y = top + i * 18;
			Theme.slot(g, left, y);
			ItemStack stack = i < items.size() ? items.get(i) : ItemStack.EMPTY;
			if (stack.isEmpty()) continue;
			g.item(stack, left, y);
			g.itemDecorations(mc.font, stack, left, y);
		}
		int i = slotAt(screen, mx, my);
		if (i < 0) return;
		int y = top + i * 18;
		g.fill(left, y, left + 16, y + 16, 0x80FFFFFF);
		ItemStack stack = i < items.size() ? items.get(i) : ItemStack.EMPTY;
		List<Component> lines = new ArrayList<>();
		if (stack.isEmpty()) lines.add(RawText.fromLegacy("§7" + NAMES[i] + " §8(empty, or open /equipment once)", '§'));
		else lines.addAll(Screen.getTooltipFromItem(mc, stack));
		lines.add(RawText.fromLegacy("§eClick to open /equipment", '§'));
		g.setComponentTooltipForNextFrame(mc.font, lines, mx, my);
	}

	private static int slotAt(InventoryScreen screen, double mx, double my) {
		ContainerScreenAccessor acc = (ContainerScreenAccessor) screen;
		double x = mx - acc.loki$left() - X, y = my - acc.loki$top() - Y;
		if (x < 0 || x >= 16 || y < 0 || y >= NAMES.length * 18 || y % 18 >= 16) return -1;
		return (int) y / 18;
	}

	private EquipmentColumn() {}
}
