package br.com.crowrvo.loki.inventory.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.shared.skyblock.domain.Rarity;
import br.com.crowrvo.loki.shared.skyblock.ui.MenuRedesigns;
import br.com.crowrvo.loki.shared.text.RawText;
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
	private static final String[] GEM = {".ooo.", "oHLMo", "oLMDo", ".oDo.", "..o.."};
	private static final Map<ItemStack, Optional<Rarity>> CACHE = new WeakHashMap<>();

	public static void register() {
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (screen instanceof AbstractContainerScreen<?> container)
				ScreenEvents.afterForeground(screen).register((s, g) -> draw(container, g));
		});
	}

	private static void draw(AbstractContainerScreen<?> screen, GuiGraphicsExtractor g) {
		if (!LokiClient.CONFIG.inventory.rarityBackground || MenuRedesigns.owns(screen)) return;
		ContainerScreenAccessor a = (ContainerScreenAccessor) screen;
		for (Slot slot : screen.getMenu().slots) {
			if (!slot.isActive() || slot.getItem().isEmpty()) continue;
			Rarity r = rarity(slot.getItem());
			if (r != null) gem(g, a.loki$left() + slot.x + 1, a.loki$top() + slot.y + 1, r.rgb);
		}
	}

	public static void gem(GuiGraphicsExtractor g, int x, int y, int rgb) {
		for (int j = 0; j < GEM.length; j++)
			for (int i = 0; i < GEM[j].length(); i++) {
				int c = switch (GEM[j].charAt(i)) {
					case 'o' -> mix(0, rgb, 0.3f);
					case 'H' -> 0xFFFFFF;
					case 'L' -> mix(rgb, 0xFFFFFF, 0.45f);
					case 'M' -> rgb;
					case 'D' -> mix(0, rgb, 0.65f);
					default -> -1;
				};
				if (c >= 0) g.fill(x + i, y + j, x + i + 1, y + j + 1, 0xFF000000 | c);
			}
	}

	private static int mix(int a, int b, float t) {
		int r = (int) ((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t);
		int gr = (int) ((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t);
		int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
		return r << 16 | gr << 8 | bl;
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
