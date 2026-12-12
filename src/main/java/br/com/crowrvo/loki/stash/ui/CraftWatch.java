package br.com.crowrvo.loki.stash.ui;

import br.com.crowrvo.loki.codex.domain.NeuData;
import br.com.crowrvo.loki.codex.domain.NeuData.Recipe;
import br.com.crowrvo.loki.codex.infra.NeuRepo;
import br.com.crowrvo.loki.codex.infra.SkyItems;
import br.com.crowrvo.loki.shared.skyblock.infra.Menus;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.shared.ui.Toasts;
import br.com.crowrvo.loki.stash.infra.StashTracker;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class CraftWatch {
	private static final Map<String, Long> last = new HashMap<>();

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(mc -> tick(mc));
	}

	private static void tick(Minecraft mc) {
		Player player = mc.player;
		if (player == null || !StashTracker.enabled() || NeuRepo.CODEX.isEmpty()) {
			last.clear();
			return;
		}
		boolean making = mc.gui.screen() instanceof AbstractContainerScreen<?> s && !(s instanceof InventoryScreen) && making(s);
		Map<String, Long> now = new HashMap<>();
		for (String key : List.copyOf(StashTracker.pins())) {
			Recipe r = NeuRepo.CODEX.pinned(key);
			if (r == null) continue;
			String id = r.output().id();
			long count = count(player, id);
			now.put(key, count);
			Long before = last.get(key);
			if (making && before != null && count > before) {
				long left = StashTracker.wanted(key, r) - (count - before);
				if (left > 0) {
					StashTracker.want(key, left);
					Toasts.show("§aCrafted §f" + NeuRepo.CODEX.name(id) + "§7, " + left + " to go", SkyItems.stack(id), Toasts.Sound.NONE);
					continue;
				}
				StashTracker.togglePin(key);
				now.remove(key);
				Toasts.show("§aCrafted §f" + NeuRepo.CODEX.name(id) + "§7, removed from Crafts", SkyItems.stack(id), Toasts.Sound.CHIME);
			}
		}
		last.clear();
		last.putAll(now);
	}

	private static boolean making(AbstractContainerScreen<?> screen) {
		String title = Menus.title(screen);
		if (title.equals("Craft Item") || title.contains("Forge")) return true;
		return screen.getMenu().slots.stream().anyMatch(s -> !(s.container instanceof Inventory) && !s.getItem().isEmpty()
				&& isButton(NeuData.strip(RawText.toLegacy(s.getItem().getHoverName()))));
	}

	private static boolean isButton(String name) {
		return name.contains("Supercraft") || name.equals("Sell Item");
	}

	private static long count(Player player, String id) {
		long n = 0;
		for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) n += matches(player.getInventory().getItem(i), id);
		return n + matches(player.containerMenu.getCarried(), id);
	}

	private static long matches(ItemStack stack, String id) {
		return !stack.isEmpty() && id.equals(SkyItems.idOf(stack)) ? stack.getCount() : 0;
	}

	private CraftWatch() {}
}
