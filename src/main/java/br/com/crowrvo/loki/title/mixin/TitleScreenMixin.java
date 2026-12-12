package br.com.crowrvo.loki.title.mixin;

import br.com.crowrvo.loki.title.ui.TitleArt;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(TitleScreen.class)
abstract class TitleScreenMixin {
	@WrapWithCondition(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/TitleScreen;extractPanorama(Lnet/minecraft/client/gui/GuiGraphicsExtractor;F)V"))
	private boolean loki$backdrop(TitleScreen screen, GuiGraphicsExtractor g, float a) {
		return !TitleArt.backdrop(g);
	}
}
