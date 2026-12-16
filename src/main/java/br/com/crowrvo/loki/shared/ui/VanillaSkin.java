package br.com.crowrvo.loki.shared.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

final class VanillaSkin {
	private static final Identifier TOOLTIP = mc("tooltip/background"), TOOLTIP_FRAME = mc("tooltip/frame");
	private static final Identifier BUTTON = mc("widget/button"), BUTTON_HOVER = mc("widget/button_highlighted");
	private static final Identifier FIELD = mc("widget/text_field");
	static final Identifier HOTBAR = mc("hud/hotbar"), HOTBAR_SELECTION = mc("hud/hotbar_selection");
	static final int HOTBAR_W = 182, HOTBAR_H = 22;
	private static final int SLOT_FILL = 0xFF8B8B8B, SLOT_DARK = 0xFF373737, SLOT_LIGHT = 0xFFFFFFFF;

	static boolean draw(GuiGraphicsExtractor g, String path, int x, int y, int w, int h, float alpha) {
		switch (PlainSkin.style(path)) {
			case PANEL -> tooltip(g, x, y, w, h, alpha);
			case BUTTON -> blit(g, BUTTON, x, y, w, h, alpha);
			case HOVER, ON -> blit(g, BUTTON_HOVER, x, y, w, h, alpha);
			case WELL, FIELD -> blit(g, FIELD, x, y, w, h, alpha);
			case SLOT -> slot(g, x, y, w, h);
			default -> {
				return PlainSkin.draw(g, path, x, y, w, h, alpha);
			}
		}
		return true;
	}

	static void tooltip(GuiGraphicsExtractor g, int x, int y, int w, int h, float alpha) {
		blit(g, TOOLTIP, x - 6, y - 6, w + 12, h + 12, alpha);
		blit(g, TOOLTIP_FRAME, x - 6, y - 6, w + 12, h + 12, alpha);
	}

	static void slot(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		if (w <= 1 || h <= 1) return;
		g.fill(x, y, x + w, y + h, SLOT_FILL);
		g.fill(x, y, x + w - 1, y + 1, SLOT_DARK);
		g.fill(x, y + 1, x + 1, y + h - 1, SLOT_DARK);
		g.fill(x + 1, y + h - 1, x + w, y + h, SLOT_LIGHT);
		g.fill(x + w - 1, y + 1, x + w, y + h - 1, SLOT_LIGHT);
	}

	static void blit(GuiGraphicsExtractor g, Identifier sprite, int x, int y, int w, int h, float alpha) {
		if (w <= 0 || h <= 0) return;
		if (alpha >= 1) g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, w, h);
		else g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, w, h, alpha);
	}

	static Identifier mc(String path) {
		return Identifier.withDefaultNamespace(path);
	}

	private VanillaSkin() {}
}
