package br.com.crowrvo.loki.inventory.mixin;

import br.com.crowrvo.loki.inventory.ui.InventoryScreens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(AbstractContainerScreen.class)
public abstract class InventorySlotIconMixin {
	@Redirect(method = "extractSlot", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/Slot;getNoItemIcon()Lnet/minecraft/resources/Identifier;"))
	private Identifier loki$noIcon(Slot slot) {
		var screen = Minecraft.getInstance().gui.screen();
		return screen != null && InventoryScreens.redesigned(screen) ? null : slot.getNoItemIcon();
	}
}
