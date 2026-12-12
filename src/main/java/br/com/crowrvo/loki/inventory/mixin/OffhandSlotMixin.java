package br.com.crowrvo.loki.inventory.mixin;

import br.com.crowrvo.loki.inventory.ui.InventoryScreens;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Slot.class)
public abstract class OffhandSlotMixin {
	@Inject(method = "isActive", at = @At("HEAD"), cancellable = true)
	private void loki$hideOffhand(CallbackInfoReturnable<Boolean> cir) {
		if (InventoryScreens.hidesSlot((Slot) (Object) this)) cir.setReturnValue(false);
	}
}
