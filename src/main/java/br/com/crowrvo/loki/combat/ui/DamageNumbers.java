package br.com.crowrvo.loki.combat.ui;

import br.com.crowrvo.loki.dungeon.infra.DungeonFocus;
import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.combat.domain.DamageTag;
import br.com.crowrvo.loki.combat.infra.Combatants;
import br.com.crowrvo.loki.combat.infra.Combatants.Hit;
import br.com.crowrvo.loki.shared.ui.Theme;
import br.com.crowrvo.loki.shared.ui.WorldProjection;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;

public final class DamageNumbers {
	private static final float LIFE_MS = 1_100f;
	private static final int[] CRIT = {0xFFFFF3B0, 0xFFFFD24A, 0xFFFFAA00, 0xFFFF7A2A};

	public static void register() {
		HudElementRegistry.attachElementBefore(VanillaHudElements.CROSSHAIR, Identifier.fromNamespaceAndPath("loki", "damage"), (g, delta) -> render(g));
	}

	private static void render(GuiGraphicsExtractor g) {
		if (!LokiClient.CONFIG.combat.damageNumbers || DungeonFocus.hidesWorld()) return;
		long now = System.currentTimeMillis();
		boolean motion = Theme.hudMotion();
		Font font = Theme.font();
		for (Hit h : Combatants.hits()) {
			float age = Math.min((now - h.bornAt()) / LIFE_MS, 1);
			if (age >= 1) continue;
			float[] s = WorldProjection.screen(g, h.at());
			if (s == null) continue;
			DamageTag t = h.tag();
			float pop = motion ? 1 + 0.6f * Math.max(0, 1 - age * 6) : 1;
			float scale = (t.crit() ? 1.5f : 1f) * pop;
			float rise = motion ? age * 18 : 0;
			int alpha = Math.round(255 * Math.clamp((1 - age) * 3, 0, 1));
			Component text = Component.literal(t.text(LokiClient.CONFIG.combat.shortNumbers));
			int color = t.crit() ? CRIT[(int) (now / 90 % CRIT.length)] : rgb(t.color());
			if (!motion && t.crit()) color = CRIT[1];
			g.pose().pushMatrix();
			g.pose().translate(s[0], s[1] - rise);
			g.pose().scale(scale, scale);
			int w = font.width(text);
			if (t.crit()) g.text(font, Component.literal("✧"), -w / 2 - 8, -4, alpha << 24 | 0xFFE8A0, true);
			g.text(font, text, -w / 2, -4, alpha << 24 | (color & 0xFFFFFF), true);
			if (t.crit()) g.text(font, Component.literal("✧"), w / 2 + 2, -4, alpha << 24 | 0xFFE8A0, true);
			g.pose().popMatrix();
		}
	}

	private static int rgb(char code) {
		ChatFormatting f = ChatFormatting.getByCode(code);
		TextColor c = f == null || code == '7' ? null : TextColor.fromLegacyFormat(f);
		return c == null ? 0xF2EAD8 : c.getValue();
	}

	private DamageNumbers() {}
}
