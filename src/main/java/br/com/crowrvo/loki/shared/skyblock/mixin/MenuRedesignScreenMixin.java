package br.com.crowrvo.loki.shared.skyblock.mixin;

import br.com.crowrvo.loki.shared.skyblock.ui.MenuRedesigns;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public abstract class MenuRedesignScreenMixin {
	@Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
	private void loki$redesigned(GuiGraphicsExtractor g, CallbackInfo ci) {
		if (MenuRedesigns.render((AbstractContainerScreen<?>) (Object) this, g, g.mouseX(), g.mouseY())) ci.cancel();
	}

	@Inject(method = "hasClickedOutside", at = @At("HEAD"), cancellable = true)
	private void loki$movedSlots(double mx, double my, CallbackInfoReturnable<Boolean> cir) {
		if (MenuRedesigns.owns((AbstractContainerScreen<?>) (Object) this)) cir.setReturnValue(false);
	}
}
