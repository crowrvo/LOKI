package br.com.crowrvo.loki.lock.infra;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.lock.domain.ItemLocks;
import br.com.crowrvo.loki.shared.skyblock.infra.ProfileData;
import com.google.gson.Gson;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public final class LockStore {
	private static final Gson GSON = new Gson();
	private static final ProfileData<ItemLocks> DATA = new ProfileData<>("locks.json", "locks.json", ItemLocks::new,
			text -> GSON.fromJson(text, ItemLocks.class), GSON::toJson);

	public static boolean enabled() {
		return LokiClient.CONFIG.lock.enabled;
	}

	public static boolean locked(ItemStack stack, int inventorySlot) {
		if (!enabled() || stack.isEmpty()) return false;
		ItemLocks locks = DATA.get();
		return locks != null && locks.locked(uuid(stack), inventorySlot);
	}

	public static boolean locked(Slot slot) {
		return slot != null && locked(slot.getItem(), inventorySlot(slot));
	}

	public static Boolean toggle(Slot slot) {
		ItemLocks locks = DATA.get();
		if (locks == null || slot == null || !slot.hasItem()) return null;
		String uuid = uuid(slot.getItem());
		int index = inventorySlot(slot);
		if (uuid == null && index < 0) return null;
		boolean now = locks.toggle(uuid, index);
		DATA.save();
		return now;
	}

	public static int inventorySlot(Slot slot) {
		return slot.container instanceof Inventory && slot.getContainerSlot() < 36 ? slot.getContainerSlot() : -1;
	}

	public static String uuid(ItemStack stack) {
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		if (data == null) return null;
		String uuid = data.copyTag().getStringOr("uuid", "");
		return uuid.isEmpty() ? null : uuid;
	}

	private LockStore() {}
}
