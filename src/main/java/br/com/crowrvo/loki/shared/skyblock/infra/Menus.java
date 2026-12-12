package br.com.crowrvo.loki.shared.skyblock.infra;

import br.com.crowrvo.loki.shared.skyblock.domain.MenuSlot;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;
import br.com.crowrvo.loki.shared.text.RawText;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

public final class Menus {
	private static final int MAX_SLOTS = 54;
	private static final long OPEN_GAP_MS = 400, CLICK_GAP_MS = 300;
	private static final int RECHECK_TICKS = 20;
	private static final ArrayDeque<Click> pending = new ArrayDeque<>();
	private static int container = -1;
	private static long openedAt, clickedAt;
	private static Runnable onClick = () -> {};

	private record Click(int container, int slot, int button, ContainerInput input) {}

	public static String title(Screen screen) {
		return TabWidgets.strip(RawText.toLegacy(screen.getTitle()));
	}

	public static void onChange(AbstractContainerScreen<?> screen, Runnable read) {
		int[] last = {Integer.MIN_VALUE, 0};
		ScreenEvents.afterTick(screen).register(s -> {
			int state = screen.getMenu().getStateId();
			if (state == last[0] && ++last[1] < RECHECK_TICKS) return;
			last[0] = state;
			last[1] = 0;
			read.run();
		});
	}

	public static List<MenuSlot> slots(AbstractContainerScreen<?> screen) {
		List<MenuSlot> out = new ArrayList<>();
		for (Slot s : screen.getMenu().slots) {
			if (s.container instanceof Inventory || s.index >= MAX_SLOTS) continue;
			ItemStack stack = s.getItem();
			if (stack.isEmpty()) continue;
			List<String> lore = new ArrayList<>();
			ItemLore l = stack.get(DataComponents.LORE);
			if (l != null) l.lines().forEach(line -> lore.add(RawText.toLegacy(line)));
			out.add(new MenuSlot(s.index, BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath(), RawText.toLegacy(stack.getHoverName()), lore));
		}
		return out;
	}

	public static ItemStack stack(AbstractContainerScreen<?> screen, int slot) {
		for (Slot s : screen.getMenu().slots) if (!(s.container instanceof Inventory) && s.index == slot) return s.getItem();
		return ItemStack.EMPTY;
	}

	public static int button(MouseButtonEvent event) {
		return event.isLeftMouse() ? 0 : event.isRightMouse() ? 1 : event.button();
	}

	public static void click(AbstractContainerScreen<?> screen, int slot, int button, ContainerInput input) {
		Click click = new Click(screen.getMenu().containerId, slot, button, input);
		if (!pending.contains(click)) pending.add(click);
		onClick.run();
	}

	public static void onClick(Runnable listener) {
		onClick = listener;
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			int open = mc.gui.screen() instanceof AbstractContainerScreen<?> s ? s.getMenu().containerId : -1;
			long now = System.currentTimeMillis();
			if (open != container) {
				container = open;
				openedAt = now;
			}
			pending.removeIf(c -> c.container != open);
			if (pending.isEmpty() || now - openedAt < OPEN_GAP_MS || now - clickedAt < CLICK_GAP_MS) return;
			if (mc.gameMode == null || mc.player == null) return;
			Click c = pending.poll();
			clickedAt = now;
			mc.gameMode.handleContainerInput(c.container, c.slot, c.button, c.input, mc.player);
		});
	}

	private Menus() {}
}
