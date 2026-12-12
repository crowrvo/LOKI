package br.com.crowrvo.loki.title.mixin;

import br.com.crowrvo.loki.shared.ui.Theme;
import br.com.crowrvo.loki.title.ui.TitleArt;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractButton.class)
abstract class TitleButtonMixin {
	@Inject(method = "extractDefaultSprite", at = @At("HEAD"), cancellable = true)
	private void loki$button(GuiGraphicsExtractor g, CallbackInfo ci) {
		if (!TitleArt.onTitle()) return;
		AbstractButton b = (AbstractButton) (Object) this;
		Theme.button(g, b.getX(), b.getY(), b.getWidth(), b.getHeight(), b.active && (b.isHovered() || b.isFocused()), false);
		ci.cancel();
	}
}
