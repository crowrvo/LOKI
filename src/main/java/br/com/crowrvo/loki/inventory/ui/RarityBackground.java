package br.com.crowrvo.loki.inventory.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.shared.skyblock.domain.Rarity;
import br.com.crowrvo.loki.shared.skyblock.ui.MenuRedesigns;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.shared.ui.Theme;
import br.com.crowrvo.loki.shared.ui.mixin.ContainerScreenAccessor;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

public final class RarityBackground {
	private static final Map<ItemStack, Optional<Rarity>> CACHE = new WeakHashMap<>();

	public static void register() {
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (screen instanceof AbstractContainerScreen<?> container)
				ScreenEvents.afterBackground(screen).register((s, g, mx, my, dt) -> draw(container, g));
		});
	}

	private static void draw(AbstractContainerScreen<?> screen, GuiGraphicsExtractor g) {
		if (!LokiClient.CONFIG.inventory.rarityBackground || MenuRedesigns.owns(screen)) return;
		ContainerScreenAccessor a = (ContainerScreenAccessor) screen;
		int alpha = LokiClient.CONFIG.inventory.rarityOpacity * 255 / 100;
		for (Slot slot : screen.getMenu().slots) {
			if (!slot.isActive() || slot.getItem().isEmpty()) continue;
			Rarity r = rarity(slot.getItem());
			if (r == null) continue;
			int x = a.loki$left() + slot.x, y = a.loki$top() + slot.y;
			if (Theme.plain()) {
				g.fill(x, y, x + 16, y + 16, alpha << 24 | r.rgb);
			} else {
				g.fill(x, y, x + 16, y + 16, (alpha / 2) << 24 | r.rgb);
				g.fill(x + 1, y + 14, x + 15, y + 16, Math.min(255, alpha * 2) << 24 | r.rgb);
			}
		}
	}

	public static Rarity rarity(ItemStack stack) {
		return CACHE.computeIfAbsent(stack, s -> {
			ItemLore lore = s.get(DataComponents.LORE);
			if (lore == null) return Optional.empty();
			List<String> lines = new ArrayList<>();
			lore.lines().forEach(l -> lines.add(RawText.toLegacy(l)));
			return Optional.ofNullable(Rarity.of(lines));
		}).orElse(null);
	}

	private RarityBackground() {}
}
