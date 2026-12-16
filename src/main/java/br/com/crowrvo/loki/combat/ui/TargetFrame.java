package br.com.crowrvo.loki.combat.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.combat.infra.Combatants;
import br.com.crowrvo.loki.combat.infra.Combatants.Target;
import br.com.crowrvo.loki.hud.domain.HudElement;
import br.com.crowrvo.loki.hud.infra.HudLayouts;
import br.com.crowrvo.loki.hud.ui.HudPiece;
import br.com.crowrvo.loki.nameplates.domain.MobTag;
import br.com.crowrvo.loki.shared.ui.Theme;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;

public final class TargetFrame {
	private static final int W = HudElement.TARGET.width, H = HudElement.TARGET.height, FADE_MS = 4_000;
	private static Entity ghostOf;
	private static float ghost;
	private static long lastFrame;

	public static void register() {
		HudElementRegistry.attachElementBefore(VanillaHudElements.CROSSHAIR, Identifier.fromNamespaceAndPath("loki", "target"), (g, delta) -> render(g));
	}

	private static void render(GuiGraphicsExtractor g) {
		Target t = Combatants.target();
		long now = System.currentTimeMillis();
		if (!LokiClient.CONFIG.combat.targetFrame || !LokiClient.CONFIG.hud.enabled || Minecraft.getInstance().player == null || t == null) {
			HudLayouts.forget(HudElement.TARGET);
			ghostOf = null;
			return;
		}
		float alpha = Math.clamp(1 - (now - t.seenAt() - FADE_MS + 1_000) / 1_000f, 0, 1);
		if (alpha <= 0) {
			HudLayouts.forget(HudElement.TARGET);
			return;
		}
		MobTag tag = t.tag();
		float fraction = (float) tag.fraction();
		ghost(t.mob(), fraction, now);
		int[] xy = HudPiece.begin(g, HudElement.TARGET, W, H);
		int x = xy[0], y = xy[1];
		Font font = Theme.font();
		Component name = Theme.title((tag.level() < 0 ? "" : "§e" + tag.level() + " ") + "§" + tag.color() + tag.name());
		Theme.nameplate(g, x + 10, y, W - 20, alpha);
		int white = (int) (alpha * 255) << 24 | 0xFFFFFF;
		g.text(font, name, x + (W - font.width(name)) / 2, y + 4, white, true);
		int barY = y + Theme.NAMEPLATE_H + 2;
		if (tag.dead()) {
			Component slain = Theme.title("§8Slain");
			g.text(font, slain, x + (W - font.width(slain)) / 2, barY + 3, white, true);
		} else {
			Theme.hudBar(g, x, barY, W, ghost, 0xFFE8D8A8, fraction, health(fraction), false);
			String hp = tag.maxHealth() == null ? tag.health() : tag.health() + "§7/§f" + tag.maxHealth();
			Font vanilla = Minecraft.getInstance().font;
			g.text(vanilla, hp, x + (W - vanilla.width(hp)) / 2, barY + 3, white, true);
		}
		HudPiece.end(g);
	}

	private static void ghost(Entity mob, float fraction, long now) {
		if (mob != ghostOf || fraction > ghost || !Theme.hudMotion()) {
			ghostOf = mob;
			ghost = fraction;
		} else {
			ghost = Math.max(fraction, ghost - (now - lastFrame) / 1_500f);
		}
		lastFrame = now;
	}

	private static int health(float fraction) {
		return fraction > 0.5f ? 0xFF4CB04C : fraction > 0.25f ? 0xFFE0B030 : 0xFFC83C3C;
	}

	private TargetFrame() {}
}
