package br.com.crowrvo.loki.shared.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;
import java.util.function.BooleanSupplier;

public class IntroScreen extends Screen {
	private static final int CARD_W = 118, CARD_H = 112, GAP = 8;

	public record Choice(String name, String desc, BooleanSupplier current, Runnable apply) {}

	public record Question(String title, String hint, List<Choice> choices) {}

	private final Screen parent;
	private final List<Question> questions;
	private final Runnable done;
	private int step, x0, y0;

	public IntroScreen(Screen parent, List<Question> questions, Runnable done) {
		super(Minecraft.getInstance(), Theme.font(), Component.literal("LOKI"));
		this.parent = parent;
		this.questions = questions;
		this.done = done;
	}

	private Question question() {
		return questions.get(step);
	}

	@Override
	protected void init() {
		int n = question().choices().size();
		x0 = (width - (n * CARD_W + (n - 1) * GAP)) / 2;
		y0 = (height - CARD_H) / 2 + 10;
	}

	private int cardX(int i) {
		return x0 + i * (CARD_W + GAP);
	}

	private int at(double mx, double my) {
		if (my < y0 || my >= y0 + CARD_H) return -1;
		for (int i = 0; i < question().choices().size(); i++) if (mx >= cardX(i) && mx < cardX(i) + CARD_W) return i;
		return -1;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		Question q = question();
		int n = q.choices().size();
		int pw = Math.max(n * CARD_W + (n - 1) * GAP, 2 * CARD_W + GAP) + 2 * Theme.PANEL_BORDER;
		Theme.panel(g, (width - pw) / 2, y0 - 58, pw, CARD_H + 58 + 40);
		g.centeredText(font, Theme.title("§6" + q.title()), width / 2, y0 - 30, Theme.GOLD);
		g.centeredText(font, Component.literal(q.hint()), width / 2, y0 - 17, Theme.GRAY);

		int hover = at(mouseX, mouseY);
		for (int i = 0; i < n; i++) {
			Choice c = q.choices().get(i);
			int x = cardX(i);
			Theme.button(g, x, y0, CARD_W, CARD_H, i == hover, c.current().getAsBoolean());
			g.centeredText(font, Theme.title("§6" + c.name()), x + CARD_W / 2, y0 + 10, i == hover ? Theme.YELLOW : Theme.GOLD);
			int ly = y0 + 28;
			for (FormattedCharSequence line : font.split(Component.literal(c.desc()), CARD_W - 14)) {
				g.text(font, line, x + 7, ly, Theme.WHITE, true);
				ly += font.lineHeight + 1;
			}
		}
		g.centeredText(font, Component.literal((step + 1) + " / " + questions.size() + "  ·  Esc keeps the rest as they are"), width / 2, y0 + CARD_H + 16, Theme.DARK_GRAY);
		super.extractRenderState(g, mouseX, mouseY, a);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		int i = at(event.x(), event.y());
		if (i < 0 || !Mouse.left(event)) return super.mouseClicked(event, doubleClick);
		question().choices().get(i).apply().run();
		UiSounds.click();
		if (++step < questions.size()) rebuildWidgets();
		else finish();
		return true;
	}

	@Override
	public void onClose() {
		finish();
	}

	private void finish() {
		done.run();
		Minecraft.getInstance().gui.setScreen(parent);
	}
}
