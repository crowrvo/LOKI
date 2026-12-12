package br.com.crowrvo.loki.packs.mixin;

import br.com.crowrvo.loki.packs.infra.SkyModels;
import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperties;
import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperty;
import net.minecraft.core.WritableRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SelectItemModelProperties.class)
public class SelectPropertiesMixin {
	@Inject(method = "bootstrap", at = @At("TAIL"))
	private static void loki$packSelects(WritableRegistry<SelectItemModelProperty.Type<?, ?>> registry, CallbackInfo ci) {
		SkyModels.bootstrapSelects(registry);
	}
}
