package br.com.crowrvo.loki.lock.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.hud.ui.MenuBar;
import br.com.crowrvo.loki.lock.infra.LockStore;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.shared.ui.UiSounds;
import br.com.crowrvo.loki.shared.ui.mixin.ContainerScreenAccessor;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.inventory.Slot;

public final class LockOverlay {
	private static final String[] PADLOCK = {".ooo.", "o...o", "o...o", "ooooo", "oGGGo", "oGoGo", "oGGGo", "ooooo"};
	private static KeyMapping key;

	public static void register() {
		key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.loki.lock_item", InputConstants.Type.KEYBOARD, InputConstants.KEY_L, LokiClient.KEYS));
		HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, Identifier.fromNamespaceAndPath("loki", "hotbar_locks"), g -> hotbar(g));
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (!(screen instanceof AbstractContainerScreen<?> container)) return;
			ScreenKeyboardEvents.allowKeyPress(screen).register((s, event) -> {
				if (!LockStore.enabled() || !key.matches(event) || s.getFocused() instanceof EditBox box && box.isFocused()) return true;
				var widget = ((ContainerScreenAccessor) container).loki$hoveredWidget();
				Slot hovered = widget == null ? null : widget.slot();
				Boolean locked = LockStore.toggle(hovered);
				if (locked == null) return true;
				UiSounds.play(locked ? SoundEvents.IRON_TRAPDOOR_CLOSE : SoundEvents.IRON_TRAPDOOR_OPEN, 1.4f, 0.25f);
				if (mc.player != null) mc.player.sendOverlayMessage(RawText.fromLegacy(locked ? "§6🔒 §7Locked " + hovered.getItem().getHoverName().getString()
						: "§7🔓 Unlocked " + hovered.getItem().getHoverName().getString(), '§'));
				return false;
			});
			ScreenEvents.afterForeground(screen).register((s, g) -> padlocks(container, g));
		});
	}

	private static void padlocks(AbstractContainerScreen<?> screen, GuiGraphicsExtractor g) {
		if (!LockStore.enabled() || !LokiClient.CONFIG.lock.padlocks) return;
		ContainerScreenAccessor a = (ContainerScreenAccessor) screen;
		for (Slot slot : screen.getMenu().slots) {
			if (!slot.isActive() || !LockStore.locked(slot)) continue;
			draw(g, a.loki$left() + slot.x + 11, a.loki$top() + slot.y - 1);
		}
	}

	private static void hotbar(GuiGraphicsExtractor g) {
		var player = Minecraft.getInstance().player;
		if (player == null || !LockStore.enabled() || !LokiClient.CONFIG.lock.padlocks) return;
		int lift = MenuBar.lift(), dx = lift == 0 ? 0 : MenuBar.hotbarShift(), slots = lift == 0 ? 9 : MenuBar.hotbarSlots();
		int x0 = g.guiWidth() / 2 - 90 + dx, y = g.guiHeight() - 19 - lift;
		for (int i = 0; i < slots; i++)
			if (LockStore.locked(player.getInventory().getItem(i), i)) draw(g, x0 + i * 20 + 2 + 11, y - 1);
	}

	public static void draw(GuiGraphicsExtractor g, int x, int y) {
		for (int j = 0; j < PADLOCK.length; j++)
			for (int i = 0; i < PADLOCK[j].length(); i++) {
				char c = PADLOCK[j].charAt(i);
				if (c == '.') continue;
				g.fill(x + i, y + j, x + i + 1, y + j + 1, c == 'o' ? 0xFF2A1A0C : 0xFFE8C040);
			}
	}

	private LockOverlay() {}
}
