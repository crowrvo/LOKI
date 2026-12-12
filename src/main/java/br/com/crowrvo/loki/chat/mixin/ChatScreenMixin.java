package br.com.crowrvo.loki.chat.mixin;

import br.com.crowrvo.loki.chat.ui.ChatOverlay;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatScreen.class)
public abstract class ChatScreenMixin {
	@Inject(method = "extractRenderState", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/components/CommandSuggestions;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V"))
	private void loki$tabsUnderSuggestions(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		ChatOverlay.drawTabs((ChatScreen) (Object) this, graphics);
	}
}
