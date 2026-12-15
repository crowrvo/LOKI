package br.com.crowrvo.loki.shared.skyblock.ui;

import br.com.crowrvo.loki.shared.ui.Theme;
import br.com.crowrvo.loki.shared.ui.mixin.ContainerScreenAccessor;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.inventory.SlotGroup;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Predicate;

public final class LiveSlots {
	public static final int PACK_W = 9 * Theme.SLOT, PACK_H = 4 * Theme.SLOT + 2;
	private static final int HIDDEN = -10_000;

	private final AbstractContainerScreen<?> screen;
	private final ContainerScreenAccessor access;
	private final Map<SlotWidget, int[]> home = new IdentityHashMap<>();
	private final Map<SlotWidget, int[]> place = new IdentityHashMap<>();

	public LiveSlots(AbstractContainerScreen<?> screen) {
		this.screen = screen;
		this.access = (ContainerScreenAccessor) screen;
		for (SlotGroup group : access.loki$slotGroups())
			for (SlotWidget w : group.children()) home.put(w, new int[] {w.getX(), w.getY()});
	}

	public void begin() {
		place.clear();
	}

	public SlotWidget container(int index) {
		for (SlotWidget w : home.keySet()) if (!(w.slot().container instanceof Inventory) && w.slot().index == index) return w;
		return null;
	}

	public void place(SlotWidget w, int itemX, int itemY) {
		if (w != null) place.put(w, new int[] {itemX - 1, itemY - 1});
	}

	public void pack(GuiGraphicsExtractor g, int x, int y) {
		for (SlotWidget w : home.keySet()) {
			if (!(w.slot().container instanceof Inventory)) continue;
			int i = w.slot().getContainerSlot();
			if (i >= Inventory.INVENTORY_SIZE) continue;
			int row = i < 9 ? 3 : i / 9 - 1, sx = x + 1 + i % 9 * Theme.SLOT, sy = y + 1 + row * Theme.SLOT + (row == 3 ? 2 : 0);
			Theme.slot(g, sx, sy);
			place(w, sx, sy);
		}
	}

	public void slots(GuiGraphicsExtractor g) {
		home.keySet().forEach(w -> {
			int[] p = place.get(w);
			w.setX(p != null ? p[0] : HIDDEN);
			w.setY(p != null ? p[1] : HIDDEN);
		});
		access.loki$extractSlots(g);
	}

	public void dim(GuiGraphicsExtractor g, Predicate<ItemStack> dim) {
		place.forEach((w, p) -> {
			ItemStack stack = w.slot().getItem();
			if (!stack.isEmpty() && dim.test(stack)) g.fill(p[0] + 1, p[1] + 1, p[0] + 17, p[1] + 17, 0xB0000000);
		});
	}

	public void carried(GuiGraphicsExtractor g) {
		screen.extractCarriedItem(g);
	}

	public boolean over(double x, double y) {
		for (SlotWidget w : place.keySet()) if (w.isMouseOver(x, y)) return true;
		return false;
	}

	public void restore() {
		home.forEach((w, p) -> {
			w.setX(p[0]);
			w.setY(p[1]);
		});
	}
}
