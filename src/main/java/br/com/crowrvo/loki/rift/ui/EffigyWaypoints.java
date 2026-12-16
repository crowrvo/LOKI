package br.com.crowrvo.loki.rift.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.rift.domain.RiftStatus;
import br.com.crowrvo.loki.rift.infra.RiftWatch;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.shared.ui.Theme;
import br.com.crowrvo.loki.shared.ui.WorldProjection;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

import java.util.List;

final class EffigyWaypoints {
	private static final List<Vec3> SPOTS = List.of(new Vec3(150.5, 73, 95.5), new Vec3(193.5, 87, 119.5), new Vec3(235.5, 104, 147.5),
			new Vec3(240.5, 123, 118.5), new Vec3(262.5, 93, 94.5), new Vec3(293.5, 90, 134.5));
	private static final int COLOR = 0xFFE03030;

	static void register() {
		HudElementRegistry.attachElementBefore(VanillaHudElements.CROSSHAIR, Identifier.fromNamespaceAndPath("loki", "effigies"), (g, delta) -> render(g));
	}

	private static void render(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		RiftStatus s = RiftWatch.status();
		if (mc.player == null || !LokiClient.CONFIG.rift.effigies || s.intactEffigies() == 0) return;
		Font font = Theme.font();
		Vec3 eye = mc.player.position();
		for (Vec3 spot : SPOTS) {
			float[] at = WorldProjection.screen(g, spot.add(0, 1.5, 0));
			if (at == null) continue;
			int x = Math.round(at[0]), y = Math.round(at[1]);
			Theme.gem(g, x - 3, y - 3, COLOR);
			var text = RawText.fromLegacy("§cEffigy §7" + Math.round(eye.distanceTo(spot)) + "m", '§');
			g.text(font, text, x - font.width(text) / 2, y + 6, 0xE0FFFFFF, true);
		}
	}

	private EffigyWaypoints() {}
}
