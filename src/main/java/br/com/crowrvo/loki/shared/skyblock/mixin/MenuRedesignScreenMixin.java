package br.com.crowrvo.loki.shared.skyblock.mixin;

import br.com.crowrvo.loki.shared.skyblock.ui.MenuRedesigns;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
public abstract class MenuRedesignScreenMixin {
	@Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
	private void loki$redesigned(GuiGraphicsExtractor g, int mouseX, int mouseY, float a, CallbackInfo ci) {
		if (MenuRedesigns.render((AbstractContainerScreen<?>) (Object) this, g, mouseX, mouseY)) ci.cancel();
	}
}
