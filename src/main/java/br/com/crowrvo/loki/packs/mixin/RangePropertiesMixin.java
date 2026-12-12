package br.com.crowrvo.loki.packs.mixin;

import br.com.crowrvo.loki.packs.infra.SkyModels;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RangeSelectItemModelProperties.class)
public class RangePropertiesMixin {
	@Inject(method = "bootstrap", at = @At("TAIL"))
	private static void loki$packRanges(CallbackInfo ci) {
		SkyModels.bootstrapRanges(RangeSelectItemModelProperties.ID_MAPPER);
	}
}
