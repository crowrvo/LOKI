package br.com.crowrvo.loki.shared.skyblock.infra;

import com.mojang.blaze3d.platform.InputConstants;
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
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class Menus {
	private static final int MAX_SLOTS = 54;
	private static final long OPEN_GAP_MS = 250;
	private static final int RECHECK_TICKS = 20;
	private static final ArrayDeque<Click> pending = new ArrayDeque<>();
	private static int container = -1;
	private static long openedAt;
	private static Runnable onClick = () -> {};
	private static AbstractContainerMenu cachedMenu;
	private static ItemStack[] cachedStacks = new ItemStack[0];
	private static int[] cachedCounts = new int[0];
	private static List<MenuSlot> cachedSlots = List.of();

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
		AbstractContainerMenu menu = screen.getMenu();
		List<Slot> all = menu.slots;
		if (menu == cachedMenu && unchanged(all)) return cachedSlots;
		ItemStack[] stacks = new ItemStack[all.size()];
		int[] counts = new int[all.size()];
		List<MenuSlot> out = new ArrayList<>();
		for (int i = 0; i < all.size(); i++) {
			Slot s = all.get(i);
			if (s.container instanceof Inventory || s.index >= MAX_SLOTS) continue;
			ItemStack stack = s.getItem();
			stacks[i] = stack;
			counts[i] = stack.getCount();
			if (stack.isEmpty()) continue;
			List<String> lore = new ArrayList<>();
			ItemLore l = stack.get(DataComponents.LORE);
			if (l != null) l.lines().forEach(line -> lore.add(RawText.toLegacy(line)));
			out.add(new MenuSlot(s.index, BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath(), RawText.toLegacy(stack.getHoverName()), lore));
		}
		cachedMenu = menu;
		cachedStacks = stacks;
		cachedCounts = counts;
		cachedSlots = Collections.unmodifiableList(out);
		return cachedSlots;
	}

	private static boolean unchanged(List<Slot> all) {
		if (all.size() != cachedStacks.length) return false;
		for (int i = 0; i < all.size(); i++) {
			Slot s = all.get(i);
			if (s.container instanceof Inventory || s.index >= MAX_SLOTS) continue;
			ItemStack stack = s.getItem();
			if (stack != cachedStacks[i] || stack.getCount() != cachedCounts[i]) return false;
		}
		return true;
	}

	public static ItemStack stack(AbstractContainerScreen<?> screen, int slot) {
		for (Slot s : screen.getMenu().slots) if (!(s.container instanceof Inventory) && s.index == slot) return s.getItem();
		return ItemStack.EMPTY;
	}

	public static int button(MouseButtonEvent event) {
		return event.button() == InputConstants.MOUSE_BUTTON_LEFT ? 0 : event.button() == InputConstants.MOUSE_BUTTON_RIGHT ? 1 : event.button();
	}

	public static void click(AbstractContainerScreen<?> screen, int slot, int button, ContainerInput input) {
		Click click = new Click(screen.getMenu().containerId, slot, button, input);
		if (!pending.contains(click)) pending.add(click);
		onClick.run();
		drain(Minecraft.getInstance());
	}

	public static void onClick(Runnable listener) {
		onClick = listener;
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(Menus::drain);
	}

	private static void drain(Minecraft mc) {
		int open = mc.gui.screen() instanceof AbstractContainerScreen<?> s ? s.getMenu().containerId : -1;
		long now = System.currentTimeMillis();
		if (open != container) {
			container = open;
			openedAt = now;
		}
		pending.removeIf(c -> c.container != open);
		if (pending.isEmpty() || now - openedAt < OPEN_GAP_MS) return;
		if (mc.gameMode == null || mc.player == null) return;
		Click c = pending.poll();
		mc.gameMode.handleContainerInput(c.container, c.slot, c.button, c.input, mc.player);
	}

	private Menus() {}
}
