package br.com.crowrvo.loki.inventory.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.inventory.infra.Equipment;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.shared.ui.Theme;
import br.com.crowrvo.loki.shared.ui.mixin.ContainerScreenAccessor;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class EquipmentColumn {
	private static final String[] NAMES = {"Necklace", "Cloak", "Belt", "Gloves"};
	private static final int X = 78, Y = 8;

	public static void register() {
		if (!LokiClient.CONFIG.inventory.equipment) return;
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (!enabled(screen)) return;
			ScreenEvents.afterBackground(screen).register((s, g) -> hover(g, (AbstractContainerScreen<?>) s, g.mouseX(), g.mouseY()));
			ScreenMouseEvents.allowMouseClick(screen).register((s, e) -> {
				if (!e.isLeftMouse() || slotAt((AbstractContainerScreen<?>) s, e.x(), e.y()) < 0) return true;
				if (mc.player != null) mc.player.connection.sendCommand("equipment");
				return false;
			});
		});
	}

	static boolean enabled(Screen screen) {
		return LokiClient.CONFIG.inventory.equipment && InventoryScreens.redesigned(screen);
	}

	static void draw(GuiGraphicsExtractor g, int left, int top) {
		List<ItemStack> items = Equipment.worn();
		var font = Theme.font();
		for (int i = 0; i < 4; i++) {
			int x = left + X, y = top + Y + i * 18;
			Theme.slot(g, x, y);
			if (items.get(i).isEmpty()) continue;
			g.item(items.get(i), x, y);
			g.itemDecorations(Minecraft.getInstance().font, items.get(i), x, y);
		}
	}

	private static void hover(GuiGraphicsExtractor g, AbstractContainerScreen<?> screen, int mx, int my) {
		int i = slotAt(screen, mx, my);
		if (i < 0) return;
		ContainerScreenAccessor acc = (ContainerScreenAccessor) screen;
		int x = acc.loki$left() + X, y = acc.loki$top() + Y + i * 18;
		g.fill(x, y, x + 16, y + 16, 0x80FFFFFF);
		ItemStack stack = Equipment.worn().get(i);
		List<Component> lines = new ArrayList<>();
		if (stack.isEmpty()) lines.add(RawText.fromLegacy("§7" + NAMES[i] + " §8(empty or not seen yet)", '§'));
		else lines.addAll(Screen.getTooltipFromItem(Minecraft.getInstance(), stack));
		lines.add(RawText.fromLegacy("§eClick to open /equipment", '§'));
		g.setComponentTooltipForNextFrame(Minecraft.getInstance().font, lines, mx, my);
	}

	private static int slotAt(AbstractContainerScreen<?> screen, double mx, double my) {
		ContainerScreenAccessor acc = (ContainerScreenAccessor) screen;
		double x = mx - acc.loki$left() - X, y = my - acc.loki$top() - Y;
		if (x < 0 || x >= 16 || y < 0 || y >= 4 * 18 || y % 18 >= 16) return -1;
		return (int) y / 18;
	}

	private EquipmentColumn() {}
}
