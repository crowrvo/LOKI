package br.com.crowrvo.loki.lock.mixin;

import br.com.crowrvo.loki.lock.infra.LockGuard;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ContainerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
abstract class LockClickMixin {
	@Inject(method = "slotClicked", at = @At("HEAD"), cancellable = true)
	private void loki$guard(SlotWidget widget, int slotId, int buttonNum, ContainerInput input, CallbackInfo ci) {
		if (!LockGuard.allowClick((AbstractContainerScreen<?>) (Object) this, widget == null ? null : widget.slot(), slotId, input)) ci.cancel();
	}
}
