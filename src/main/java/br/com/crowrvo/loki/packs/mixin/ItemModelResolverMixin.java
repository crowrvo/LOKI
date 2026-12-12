package br.com.crowrvo.loki.packs.mixin;

import br.com.crowrvo.loki.packs.infra.SkyModels;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemModelResolver.class)
public class ItemModelResolverMixin {
	@ModifyExpressionValue(method = {"appendItemLayers", "shouldPlaySwapAnimation", "swapAnimationScale"},
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;get(Lnet/minecraft/core/component/DataComponentType;)Ljava/lang/Object;"))
	private Object loki$packModel(Object original, @Local(argsOnly = true) ItemStack stack) {
		return original == null || original instanceof Identifier ? SkyModels.resolve((Identifier) original, stack) : original;
	}
}
