package br.com.crowrvo.loki.shared.skyblock.ui;

import br.com.crowrvo.loki.shared.ui.Mouse;
import br.com.crowrvo.loki.shared.ui.Theme;
import br.com.crowrvo.loki.shared.ui.mixin.SlotAccessor;
import br.com.crowrvo.loki.shared.ui.mixin.ContainerScreenAccessor;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Predicate;

public final class LiveSlots {
	public static final int PACK_W = 9 * Theme.SLOT, PACK_H = 4 * Theme.SLOT + 2;
	private static final int HIDDEN = -10_000;

	private final AbstractContainerScreen<?> screen;
	private final ContainerScreenAccessor access;
	private final Map<Slot, int[]> home = new IdentityHashMap<>();
	private final Map<Slot, int[]> place = new IdentityHashMap<>();

	public LiveSlots(AbstractContainerScreen<?> screen) {
		this.screen = screen;
		this.access = (ContainerScreenAccessor) screen;
		for (Slot s : screen.getMenu().slots) home.put(s, new int[] {s.x, s.y});
	}

	public void begin() {
		place.clear();
	}

	public Slot container(int index) {
		for (Slot s : home.keySet()) if (!(s.container instanceof Inventory) && s.index == index) return s;
		return null;
	}

	public void place(Slot s, int itemX, int itemY) {
		if (s != null) place.put(s, new int[] {itemX - 1, itemY - 1});
	}

	public void pack(GuiGraphicsExtractor g, int x, int y) {
		for (Slot s : home.keySet()) {
			if (!(s.container instanceof Inventory)) continue;
			int i = s.getContainerSlot();
			if (i >= Inventory.INVENTORY_SIZE) continue;
			int row = i < 9 ? 3 : i / 9 - 1, sx = x + 1 + i % 9 * Theme.SLOT, sy = y + 1 + row * Theme.SLOT + (row == 3 ? 2 : 0);
			Theme.slot(g, sx, sy);
			place(s, sx, sy);
		}
	}

	public void slots(GuiGraphicsExtractor g) {
		home.keySet().forEach(s -> {
			int[] p = place.get(s);
			move(s, p != null ? p[0] + 1 - access.loki$left() : HIDDEN, p != null ? p[1] + 1 - access.loki$top() : HIDDEN);
		});
		g.pose().pushMatrix();
		g.pose().translate(access.loki$left(), access.loki$top());
		access.loki$extractSlots(g, Mouse.x(), Mouse.y());
		g.pose().popMatrix();
	}

	public void dim(GuiGraphicsExtractor g, Predicate<ItemStack> dim) {
		place.forEach((s, p) -> {
			ItemStack stack = s.getItem();
			if (!stack.isEmpty() && dim.test(stack)) g.fill(p[0] + 1, p[1] + 1, p[0] + 17, p[1] + 17, 0xB0000000);
		});
	}

	public void carried(GuiGraphicsExtractor g) {
		screen.extractCarriedItem(g, Mouse.x(), Mouse.y());
	}

	public boolean over(double x, double y) {
		for (int[] p : place.values()) if (x >= p[0] && x < p[0] + 18 && y >= p[1] && y < p[1] + 18) return true;
		return false;
	}

	public void restore() {
		home.forEach((s, p) -> move(s, p[0], p[1]));
	}

	private static void move(Slot s, int x, int y) {
		((SlotAccessor) s).loki$setX(x);
		((SlotAccessor) s).loki$setY(y);
	}
}
