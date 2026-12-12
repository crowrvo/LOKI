package br.com.crowrvo.loki.hud.mixin;

import net.minecraft.client.gui.Hud;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Hud.class)
public interface HudAccessor {
	@Accessor("toolHighlightTimer")
	int loki$toolHighlightTimer();

	@Accessor("lastToolHighlight")
	ItemStack loki$lastToolHighlight();

	@Accessor("overlayMessageString")
	Component loki$overlayMessage();
}
