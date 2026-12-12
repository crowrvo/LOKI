package br.com.crowrvo.loki.lock.infra;

import br.com.crowrvo.loki.lock.domain.ItemLocks;
import br.com.crowrvo.loki.lock.domain.ItemLocks.Click;
import br.com.crowrvo.loki.shared.text.RawText;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class LockGuard {
	private static long warnedAt;

	public static boolean allowClick(AbstractContainerScreen<?> screen, Slot slot, int slotId, ContainerInput input) {
		if (!LockStore.enabled()) return true;
		ItemStack carried = screen.getMenu().getCarried();
		Click click = slot == null && slotId == -999 ? Click.OUTSIDE : switch (input) {
			case PICKUP -> Click.PICKUP;
			case QUICK_MOVE -> Click.QUICK_MOVE;
			case SWAP -> Click.SWAP;
			case THROW -> Click.THROW;
			default -> Click.OTHER;
		};
		boolean fromInventory = slot != null && slot.container instanceof Inventory;
		boolean lockedHere = LockStore.locked(slot);
		boolean lockedCarried = !carried.isEmpty() && LockStore.uuid(carried) != null && LockStore.locked(carried, -1);
		if (!ItemLocks.blocks(menu(screen), click, fromInventory, lockedHere, lockedCarried)) return true;
		warn();
		return false;
	}

	public static boolean allowDrop() {
		var player = Minecraft.getInstance().player;
		if (player == null || !LockStore.enabled()) return true;
		int selected = player.getInventory().getSelectedSlot();
		if (!LockStore.locked(player.getInventory().getItem(selected), selected)) return true;
		warn();
		return false;
	}

	private static ItemLocks.Menu menu(AbstractContainerScreen<?> screen) {
		List<String> names = new ArrayList<>(), lore = new ArrayList<>();
		for (Slot s : screen.getMenu().slots) {
			if (s.container instanceof Inventory || !s.hasItem()) continue;
			ItemStack stack = s.getItem();
			names.add(stack.getHoverName().getString());
			var lines = stack.get(DataComponents.LORE);
			if (lines != null) for (Component line : lines.lines()) lore.add(line.getString());
		}
		return ItemLocks.menu(screen.getTitle().getString(), names, lore);
	}

	private static void warn() {
		Minecraft mc = Minecraft.getInstance();
		long now = System.currentTimeMillis();
		if (mc.player == null || now - warnedAt < 800) return;
		warnedAt = now;
		mc.player.sendOverlayMessage(RawText.fromLegacy("§c🔒 §7This item is locked §8(§7L over it to unlock§8)", '§'));
		mc.getSoundManager().play(SimpleSoundInstance.forUI(Holder.direct(SoundEvents.CHEST_LOCKED), 1.2f, 1f));
	}

	private LockGuard() {}
}
