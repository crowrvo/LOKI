package br.com.crowrvo.loki.dev.mixin;

import br.com.crowrvo.loki.dev.infra.DataLog;
import net.minecraft.client.gui.Hud;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
abstract class DataLogHudMixin {
	@Inject(method = "setTitle", at = @At("HEAD"))
	private void loki$logTitle(Component title, CallbackInfo ci) {
		DataLog.title("TITLE", title);
	}

	@Inject(method = "setSubtitle", at = @At("HEAD"))
	private void loki$logSubtitle(Component subtitle, CallbackInfo ci) {
		DataLog.title("SUBTITLE", subtitle);
	}
}
