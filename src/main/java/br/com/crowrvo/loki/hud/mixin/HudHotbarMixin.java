package br.com.crowrvo.loki.hud.mixin;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.hud.HudConfig;
import br.com.crowrvo.loki.hud.ui.MenuBar;
import br.com.crowrvo.loki.shared.ui.Theme;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Hud.class)
public abstract class HudHotbarMixin {
	@Unique private static final Identifier HOTBAR = Identifier.withDefaultNamespace("hud/hotbar");
	@Unique private static final Identifier SELECTION = Identifier.withDefaultNamespace("hud/hotbar_selection");

	@WrapOperation(method = "extractItemHotbar", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
	private void loki$norseHotbar(GuiGraphicsExtractor g, GuiPipeline pipeline, Identifier sprite, int x, int y, int w, int h,
			Operation<Void> original) {
		HudConfig c = LokiClient.CONFIG.hud;
		if (c.enabled && c.hotbar) {
			if (sprite.equals(HOTBAR)) {
				Theme.hotbar(g, x, y, MenuBar.hotbarSlots());
				return;
			}
			if (sprite.equals(SELECTION)) {
				Theme.hotbarSelection(g, x, y);
				return;
			}
		}
		original.call(g, pipeline, sprite, x, y, w, h);
	}

	@WrapOperation(method = "extractItemHotbar", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/Hud;extractSlot(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IILnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;I)V"))
	private void loki$hideMenuSlot(Hud hud, GuiGraphicsExtractor g, int x, int y, Player player, ItemStack stack,
			int seed, Operation<Void> original) {
		if (MenuBar.hotbarSlots() == 8 && x == g.guiWidth() / 2 - 90 + 8 * 20 + 2) return;
		original.call(hud, g, x, y, player, stack, seed);
	}
}
