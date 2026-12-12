package br.com.crowrvo.loki.discovery.mixin;

import br.com.crowrvo.loki.discovery.ui.AreaCinematic;
import net.minecraft.client.gui.Hud;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
abstract class AreaTitleMixin {
	@Inject(method = "setTitle", at = @At("HEAD"), cancellable = true)
	private void loki$areaTitle(Component title, CallbackInfo ci) {
		if (AreaCinematic.onTitle(title)) ci.cancel();
	}

	@Inject(method = "setSubtitle", at = @At("HEAD"), cancellable = true)
	private void loki$areaSubtitle(Component subtitle, CallbackInfo ci) {
		if (!AreaCinematic.onSubtitle(subtitle)) return;
		ci.cancel();
		((Hud) (Object) this).clearTitles();
	}
}
