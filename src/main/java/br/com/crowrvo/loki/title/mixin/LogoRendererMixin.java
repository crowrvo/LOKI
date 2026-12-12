package br.com.crowrvo.loki.title.mixin;

import br.com.crowrvo.loki.title.ui.TitleArt;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.LogoRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LogoRenderer.class)
abstract class LogoRendererMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IFI)V", at = @At("HEAD"), cancellable = true)
	private void loki$logo(GuiGraphicsExtractor g, int width, float alpha, int top, CallbackInfo ci) {
		if (TitleArt.logo(g, width, alpha, top)) ci.cancel();
	}
}
