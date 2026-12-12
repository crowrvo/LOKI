package br.com.crowrvo.loki.title.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.hall.ui.HallArt;
import br.com.crowrvo.loki.shared.skyblock.MenusConfig;
import br.com.crowrvo.loki.shared.ui.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;

public final class TitleArt {
	private static final float LOGO_SCALE = 3f;
	private static final long START = System.currentTimeMillis();
	private static boolean broken;

	public static final int LOADING_BACKGROUND = 0xFF1A0F09, LOADING_BAR = 0xD8B060;

	public static boolean loading() {
		return LokiClient.CONFIG != null && LokiClient.CONFIG.menus.titleScreen && LokiClient.CONFIG.menus.skin == MenusConfig.Skin.NORSE;
	}

	public static boolean active() {
		return !broken && LokiClient.CONFIG != null && LokiClient.CONFIG.menus.titleScreen && !Theme.plain();
	}

	public static boolean onTitle() {
		return active() && Minecraft.getInstance().gui.screen() instanceof TitleScreen;
	}

	public static boolean backdrop(GuiGraphicsExtractor g) {
		if (!active()) return false;
		int w = g.guiWidth(), h = g.guiHeight();
		double t = Theme.menuMotion() ? (System.currentTimeMillis() - START) / 1000.0 : 4;
		try {
			HallArt.backdrop(g, w, h, t);
		} catch (RuntimeException e) {
			broken = true;
			return false;
		}
		g.fillGradient(0, 0, w, h / 3, 0xC0080408, 0x00080408);
		g.fillGradient(0, h * 2 / 3, w, h, 0x00080408, 0xD0080408);
		g.fill(0, 0, w, h, 0x30000010);
		return true;
	}

	public static boolean logo(GuiGraphicsExtractor g, int width, float alpha, int top) {
		if (!active()) return false;
		int a = Math.round(Math.max(0, Math.min(1, alpha)) * 255);
		if (a < 8) return true;
		g.pose().pushMatrix();
		g.pose().translate(width / 2f - Theme.LOGO_W * LOGO_SCALE / 2, top - 6);
		g.pose().scale(LOGO_SCALE, LOGO_SCALE);
		Theme.logo(g, 0, 0);
		g.pose().popMatrix();
		Font font = Theme.font();
		Component motto = Theme.title(Component.literal("Lots Of Kinda-Irrelevant Improvements"));
		g.text(font, motto, width / 2 - font.width(motto) / 2, top + Math.round(Theme.FIELD_H * LOGO_SCALE) - 2, a << 24 | 0xD8B060, true);
		return true;
	}

	private TitleArt() {}
}
