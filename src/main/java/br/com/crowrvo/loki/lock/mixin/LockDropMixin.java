package br.com.crowrvo.loki.lock.mixin;

import br.com.crowrvo.loki.lock.infra.LockGuard;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiPlayerGameMode.class)
abstract class LockDropMixin {
	@Inject(method = "dropItem", at = @At("HEAD"), cancellable = true)
	private void loki$guard(LocalPlayer player, boolean all, CallbackInfo ci) {
		if (!LockGuard.allowDrop()) ci.cancel();
	}
}
