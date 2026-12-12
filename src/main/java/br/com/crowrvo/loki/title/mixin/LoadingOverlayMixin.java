package br.com.crowrvo.loki.title.mixin;

import br.com.crowrvo.loki.title.ui.TitleArt;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.util.ARGB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.function.IntSupplier;

@Mixin(LoadingOverlay.class)
abstract class LoadingOverlayMixin {
	@Redirect(method = "extractRenderState", at = @At(value = "INVOKE", target = "Ljava/util/function/IntSupplier;getAsInt()I"))
	private int loki$background(IntSupplier brand) {
		return TitleArt.loading() ? TitleArt.LOADING_BACKGROUND : brand.getAsInt();
	}

	@Redirect(method = "extractProgressBar", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/ARGB;color(IIII)I"))
	private int loki$bar(int alpha, int r, int g, int b) {
		return TitleArt.loading() ? alpha << 24 | TitleArt.LOADING_BAR : ARGB.color(alpha, r, g, b);
	}
}
