package br.com.crowrvo.loki.hud.ui;

import br.com.crowrvo.loki.dungeon.infra.DungeonFocus;
import br.com.crowrvo.loki.hud.domain.HudElement;
import br.com.crowrvo.loki.hud.infra.HudLayouts;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class HudPiece {
	private static boolean hidden;

	public static int[] begin(GuiGraphicsExtractor g, HudElement e, int w, int h) {
		int[] xy = HudLayouts.place(e, w, h, g.guiWidth(), g.guiHeight());
		float s = HudLayouts.scale(e);
		g.pose().pushMatrix();
		hidden = DungeonFocus.hides(e);
		if (hidden) {
			HudLayouts.forget(e);
			g.enableScissor(0, 0, 0, 0);
		} else if (s != 1) {
			g.pose().translate(xy[0], xy[1]);
			g.pose().scale(s, s);
			g.pose().translate(-xy[0], -xy[1]);
		}
		return xy;
	}

	public static void end(GuiGraphicsExtractor g) {
		if (hidden) g.disableScissor();
		hidden = false;
		g.pose().popMatrix();
	}

	private HudPiece() {}
}
