package br.com.crowrvo.loki.dev.mixin;

import br.com.crowrvo.loki.dev.infra.DataLog;
import br.com.crowrvo.loki.shared.text.RawText;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.network.protocol.game.ClientboundBossEventPacket;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;
import java.util.UUID;

@Mixin(BossHealthOverlay.class)
abstract class DataLogBossMixin {
	@Shadow @Final private Map<UUID, LerpingBossEvent> events;

	@Inject(method = "update", at = @At("TAIL"))
	private void loki$logBossBars(ClientboundBossEventPacket packet, CallbackInfo ci) {
		for (LerpingBossEvent e : events.values()) DataLog.once("BOSSBAR", RawText.toLegacy(e.getName()));
	}
}
