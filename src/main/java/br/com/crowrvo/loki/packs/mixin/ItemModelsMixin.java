package br.com.crowrvo.loki.packs.mixin;

import br.com.crowrvo.loki.packs.infra.SkyModels;
import net.minecraft.client.renderer.item.ItemModels;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemModels.class)
public class ItemModelsMixin {
	@Inject(method = "bootstrap", at = @At("TAIL"))
	private static void loki$packModels(CallbackInfo ci) {
		SkyModels.bootstrapModels(ItemModels.ID_MAPPER);
	}
}
