package br.com.crowrvo.loki.hall.mixin;

import br.com.crowrvo.loki.hall.ui.EscapeMenu;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(KeyboardHandler.class)
abstract class EscapeMixin {
	@Redirect(method = "keyPress", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;pauseGame(Z)V"))
	private void loki$escape(Minecraft mc, boolean suppressMenu, long handle, int action, KeyEvent event) {
		if (suppressMenu || !EscapeMenu.open(event.hasShiftDown(), action != InputConstants.PRESS)) mc.pauseGame(suppressMenu);
	}
}
