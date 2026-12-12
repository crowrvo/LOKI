package br.com.crowrvo.loki.packs.mixin;

import br.com.crowrvo.loki.packs.infra.SkyModels;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperties;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.core.WritableRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ConditionalItemModelProperties.class)
public class ConditionalPropertiesMixin {
	@Inject(method = "bootstrap", at = @At("TAIL"))
	private static void loki$packConditions(WritableRegistry<MapCodec<? extends ConditionalItemModelProperty>> registry, CallbackInfo ci) {
		SkyModels.bootstrapConditions(registry);
	}
}
