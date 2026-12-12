package br.com.crowrvo.loki.shared.ui;

import br.com.crowrvo.loki.LokiClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

public class PresetScreen extends Screen {
	private static final int CARD_W = 118, CARD_H = 112, GAP = 8;

	private record Card(PerformanceConfig.Preset preset, String name, String desc) {}

	private static final List<Card> CARDS = List.of(
			new Card(PerformanceConfig.Preset.QUALITY, "Quality", "Every flame, rune and ripple alive: liquid bars, live hearth fire, fireflies and stars."),
			new Card(PerformanceConfig.Preset.BALANCED, "Balanced", "The HUD you always see stands still; menus keep their fire and life. Recommended."),
			new Card(PerformanceConfig.Preset.LIGHT, "Light", "Everything still: the same Norse look with no animation, for weaker machines."));

	private final Screen parent;
	private int x0, y0;

	public PresetScreen(Screen parent) {
		super(Minecraft.getInstance(), Theme.font(), Component.literal("LOKI"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		x0 = (width - (CARDS.size() * CARD_W + (CARDS.size() - 1) * GAP)) / 2;
		y0 = (height - CARD_H) / 2 + 10;
	}

	private int cardX(int i) {
		return x0 + i * (CARD_W + GAP);
	}

	private int at(double mx, double my) {
		if (my < y0 || my >= y0 + CARD_H) return -1;
		for (int i = 0; i < CARDS.size(); i++) if (mx >= cardX(i) && mx < cardX(i) + CARD_W) return i;
		return -1;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		int pw = CARDS.size() * CARD_W + (CARDS.size() - 1) * GAP + 2 * Theme.PANEL_BORDER;
		Theme.panel(g, x0 - Theme.PANEL_BORDER, y0 - 58, pw, CARD_H + 58 + 40);
		Component title = Theme.title("§6How should LOKI move?");
		g.centeredText(font, title, width / 2, y0 - 30, Theme.GOLD);
		g.centeredText(font, Component.literal("Change it any time in Config > Performance."), width / 2, y0 - 17, Theme.GRAY);

		int hover = at(mouseX, mouseY);
		for (int i = 0; i < CARDS.size(); i++) {
			Card c = CARDS.get(i);
			int x = cardX(i);
			Theme.button(g, x, y0, CARD_W, CARD_H, i == hover, c.preset == PerformanceConfig.Preset.BALANCED);
			g.centeredText(font, Theme.title("§6" + c.name), x + CARD_W / 2, y0 + 10, i == hover ? Theme.YELLOW : Theme.GOLD);
			int ly = y0 + 28;
			for (FormattedCharSequence line : font.split(Component.literal(c.desc), CARD_W - 14)) {
				g.text(font, line, x + 7, ly, Theme.WHITE, true);
				ly += font.lineHeight + 1;
			}
		}
		super.extractRenderState(g, mouseX, mouseY, a);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		int i = at(event.x(), event.y());
		if (i < 0 || event.button() != 0) return super.mouseClicked(event, doubleClick);
		choose(CARDS.get(i).preset);
		return true;
	}

	@Override
	public void onClose() {
		choose(LokiClient.CONFIG.performance.preset);
	}

	private void choose(PerformanceConfig.Preset preset) {
		PerformanceConfig cfg = LokiClient.CONFIG.performance;
		cfg.apply(preset);
		cfg.chosen = true;
		LokiClient.CONFIG.save();
		Minecraft.getInstance().gui.setScreen(parent);
	}
}
