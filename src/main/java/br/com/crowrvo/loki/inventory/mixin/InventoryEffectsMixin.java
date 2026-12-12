package br.com.crowrvo.loki.inventory.mixin;

import br.com.crowrvo.loki.inventory.ui.InventoryScreens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.EffectsInInventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EffectsInInventory.class)
public abstract class InventoryEffectsMixin {
	@Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
	private void loki$hide(GuiGraphicsExtractor g, int mouseX, int mouseY, CallbackInfo ci) {
		if (hidden()) ci.cancel();
	}

	@Inject(method = "canSeeEffects", at = @At("HEAD"), cancellable = true)
	private void loki$unseen(CallbackInfoReturnable<Boolean> cir) {
		if (hidden()) cir.setReturnValue(false);
	}

	private static boolean hidden() {
		return InventoryScreens.redesigned(Minecraft.getInstance().gui.screen());
	}
}
