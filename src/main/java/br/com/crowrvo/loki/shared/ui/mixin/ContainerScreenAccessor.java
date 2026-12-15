package br.com.crowrvo.loki.shared.ui.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.components.inventory.SlotGroup;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.List;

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
	SlotWidget loki$hoveredWidget();

	@Accessor("slotGroups")
	List<SlotGroup> loki$slotGroups();

	@Invoker("extractSlots")
	void loki$extractSlots(GuiGraphicsExtractor g);

}
