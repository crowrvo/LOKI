package br.com.crowrvo.loki.shared.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

public final class SearchField {
	private final Screen screen;
	private final EditBox box;
	private int x, y, w;

	public SearchField(Screen screen, String hint, String value, Consumer<String> changed) {
		this.screen = screen;
		box = new EditBox(Theme.font(), 0, 0, 100, 10, Component.literal("Search"));
		box.setBordered(false);
		box.setMaxLength(60);
		box.setTextColor(Theme.WHITE);
		box.setHint(Component.literal(hint).withColor(Theme.DARK_GRAY_ON_WOOD));
		box.setValue(value);
		box.setResponder(changed);
	}

	public void render(GuiGraphicsExtractor g, int x, int y, int w) {
		this.x = x;
		this.y = y;
		this.w = w;
		Theme.field(g, x, y, w, Theme.FIELD_H);
		box.setX(x + 6);
		box.setY(y + 5);
		box.setWidth(w - 12);
		box.extractRenderState(g, Mouse.x(), Mouse.y(), 0f);
	}

	public boolean click(double mx, double my) {
		boolean inside = mx >= x && my >= y && mx < x + w && my < y + Theme.FIELD_H;
		if (inside) focus();
		else blur();
		return inside;
	}

	public void focus() {
		box.setFocused(true);
		screen.setFocused(box);
	}

	public void blur() {
		box.setFocused(false);
		if (screen.getFocused() == box) screen.setFocused(null);
	}

	public boolean focused() {
		return box.isFocused();
	}

	public boolean key(KeyEvent event) {
		if (!box.isFocused()) return false;
		if (event.isEscape() || event.isConfirmation()) blur();
		else box.keyPressed(event);
		return true;
	}

	public boolean character(CharacterEvent event) {
		if (!box.isFocused()) return false;
		box.charTyped(event);
		return true;
	}
}
