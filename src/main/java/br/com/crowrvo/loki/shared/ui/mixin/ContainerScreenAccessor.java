package br.com.crowrvo.loki.shared.ui.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractContainerScreen.class)
public interface ContainerScreenAccessor {
	@Accessor("leftPos")
	int loki$left();

	@Accessor("topPos")
	int loki$top();

	@Accessor("imageWidth")
	int loki$width();

	@Accessor("imageHeight")
	int loki$height();

	@Invoker("getHoveredSlot")
	Slot loki$slotAt(double x, double y);

	@Invoker("extractSlots")
	void loki$extractSlots(GuiGraphicsExtractor g, int mouseX, int mouseY);
}
