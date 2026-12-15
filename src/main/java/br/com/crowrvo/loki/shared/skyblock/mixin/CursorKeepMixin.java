package br.com.crowrvo.loki.shared.skyblock.mixin;

import br.com.crowrvo.loki.LokiClient;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class CursorKeepMixin {
	@Unique
	private static final long LOKI_REOPEN_MS = 500;

	@Shadow
	@Final
	private Minecraft minecraft;
	@Shadow
	private double xpos;
	@Shadow
	private double ypos;
	@Shadow
	private boolean mouseGrabbed;

	@Unique
	private double loki$x, loki$y;
	@Unique
	private long loki$grabbedAt;
	@Unique
	private boolean loki$releasing;

	@Inject(method = "grabMouse", at = @At("HEAD"))
	private void loki$remember(CallbackInfo ci) {
		if (mouseGrabbed || !minecraft.isWindowActive()) return;
		loki$x = xpos;
		loki$y = ypos;
		loki$grabbedAt = System.currentTimeMillis();
	}

	@Inject(method = "releaseMouse", at = @At("HEAD"))
	private void loki$releasing(CallbackInfo ci) {
		loki$releasing = mouseGrabbed;
	}

	@Inject(method = "releaseMouse", at = @At("TAIL"))
	private void loki$restore(CallbackInfo ci) {
		if (!loki$releasing) return;
		loki$releasing = false;
		if (!LokiClient.CONFIG.menus.keepCursor || System.currentTimeMillis() - loki$grabbedAt > LOKI_REOPEN_MS) return;
		xpos = loki$x;
		ypos = loki$y;
		InputConstants.releaseMouse(minecraft.getWindow(), xpos, ypos);
	}
}
