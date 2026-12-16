package br.com.crowrvo.loki.packs.ui;

import br.com.crowrvo.loki.packs.infra.ArmorLooks;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.ItemStack;

public final class PackArmor {
	private PackArmor() {}

	public static <S> boolean render(EquipmentClientInfo.LayerType type, Model<? super S> model, S state, ItemStack stack, PoseStack pose,
			SubmitNodeCollector nodes, int light, int outline, int order) {
		if (type != EquipmentClientInfo.LayerType.HUMANOID && type != EquipmentClientInfo.LayerType.HUMANOID_LEGGINGS) return false;
		ArmorLooks.Layers layers = ArmorLooks.of(stack, null);
		if (layers == null) return false;
		boolean glint = stack.hasFoil();
		int next = order;
		for (int i = 0; i < layers.textures().size(); i++) {
			var texture = layers.textures().get(i);
			var renderType = glint ? RenderTypes.armorCutoutNoCullGlint(texture) : RenderTypes.armorCutoutNoCull(texture);
			nodes.order(next++).submitModel(model, state, pose, renderType, light, OverlayTexture.NO_OVERLAY, ARGB.opaque(layers.colors()[i]), null, outline);
			glint = false;
		}
		return true;
	}
}
