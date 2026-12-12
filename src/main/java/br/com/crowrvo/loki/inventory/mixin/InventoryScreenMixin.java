package br.com.crowrvo.loki.inventory.mixin;

import br.com.crowrvo.loki.inventory.ui.InventoryScreens;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin {
	@Redirect(method = "extractBackground", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIII)V"))
	private void loki$background(GuiGraphicsExtractor g, RenderPipeline pipeline, Identifier texture, int x, int y, float u, float v,
			int w, int h, int tw, int th) {
		InventoryScreen self = (InventoryScreen) (Object) this;
		if (InventoryScreens.redesigned(self)) InventoryScreens.background(g, self);
		else g.blit(pipeline, texture, x, y, u, v, w, h, tw, th);
	}

	@Inject(method = "extractLabels", at = @At("HEAD"), cancellable = true)
	private void loki$labels(GuiGraphicsExtractor g, int xm, int ym, CallbackInfo ci) {
		if (InventoryScreens.redesigned((InventoryScreen) (Object) this)) ci.cancel();
	}
}
