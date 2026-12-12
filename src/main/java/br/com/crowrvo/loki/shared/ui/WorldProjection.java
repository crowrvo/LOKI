package br.com.crowrvo.loki.shared.ui;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.phys.Vec3;

public final class WorldProjection {
	public static float[] screen(GuiGraphicsExtractor g, Vec3 at) {
		Minecraft mc = Minecraft.getInstance();
		Camera camera = mc.gameRenderer.mainCamera();
		Vec3 rel = at.subtract(camera.position());
		var forward = camera.forwardVector();
		if (rel.x * forward.x() + rel.y * forward.y() + rel.z * forward.z() <= 0.1) return null;
		Vec3 ndc = mc.gameRenderer.projectPointToScreen(at);
		if (Math.abs(ndc.x) > 1.2 || Math.abs(ndc.y) > 1.2) return null;
		return new float[]{(float) ((ndc.x + 1) / 2 * g.guiWidth()), (float) ((1 - ndc.y) / 2 * g.guiHeight())};
	}

	private WorldProjection() {}
}
