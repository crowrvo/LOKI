package br.com.crowrvo.loki.packs.mixin;

import br.com.crowrvo.loki.packs.infra.SkyModels;
import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SelectItemModelProperties.class)
public class SelectPropertiesMixin {
	@Inject(method = "bootstrap", at = @At("TAIL"))
	private static void loki$packSelects(CallbackInfo ci) {
		SkyModels.bootstrapSelects(SelectItemModelProperties.ID_MAPPER);
	}
}
