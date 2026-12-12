package br.com.crowrvo.loki.shared.config.gui;

import br.com.crowrvo.loki.shared.ui.Theme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

abstract class Row {
	static final int CONTROL_W = 150;
	static final int INDENT = 10;
	private static final int RESET_W = 10;

	final String name;
	final String desc;
	final int depth;
	String crumb = "";
	boolean showCrumb;
	Row parent;
	Ref ref;
	Object defaultValue;

	int top;
	int x, y, width, height;
	private List<FormattedCharSequence> descLines = List.of();

	Row(String name, String desc, int depth) {
		this.name = name;
		this.desc = desc;
		this.depth = depth;
	}

	boolean hasLabel() {
		return true;
	}

	int controlHeight(Font font) {
		return 12;
	}

	void layout(Font font, int x, int width) {
		this.x = x;
		this.width = width;
		descLines = hasLabel() && !desc.isEmpty() ? font.split(Component.literal(desc), labelWidth()) : List.of();
		int label = hasLabel() ? 10 + descLines.size() * font.lineHeight : 0;
		if (showCrumb) label += font.lineHeight;
		height = Math.max(label, controlHeight(font)) + 8;
	}

	int indent() {
		return depth * INDENT;
	}

	int labelWidth() {
		return width - indent() - CONTROL_W - RESET_W - 16;
	}

	int controlX() {
		return hasLabel() ? x + width - CONTROL_W - 4 : x + indent() + 4;
	}

	int controlW() {
		return hasLabel() ? CONTROL_W : width - indent() - 8;
	}

	int controlY() {
		return y + 4 + (showCrumb && !hasLabel() ? 9 : 0);
	}

	void render(ConfigScreen s, GuiGraphicsExtractor g, Font font, int mx, int my) {
		int ty = y + 4;
		if (showCrumb && !crumb.isEmpty()) {
			g.text(font, crumb, x + indent() + 4, ty, Theme.DARK_GRAY_ON_WOOD, false);
			ty += font.lineHeight;
		}
		if (hasLabel()) {
			g.text(font, name, x + indent() + 4, ty, Theme.WHITE, true);
			ty += 10;
			for (FormattedCharSequence line : descLines) {
				g.text(font, line, x + indent() + 4, ty, Theme.GRAY, false);
				ty += font.lineHeight;
			}
			if (canReset()) {
				int rx = controlX() - RESET_W - 2;
				boolean hover = inside(mx, my, rx, controlY(), RESET_W, 12);
				g.text(font, "↺", rx + 1, controlY() + 2, hover ? Theme.YELLOW : Theme.GRAY, true);
			}
		}
		renderControl(s, g, font, controlX(), controlY(), controlW(), mx, my);
	}

	abstract void renderControl(ConfigScreen s, GuiGraphicsExtractor g, Font font, int cx, int cy, int cw, int mx, int my);

	boolean click(ConfigScreen s, double mx, double my, int button) {
		if (hasLabel() && canReset() && inside(mx, my, controlX() - RESET_W - 2, controlY(), RESET_W, 12)) {
			ref.set(copy(defaultValue));
			s.changed(false);
			return true;
		}
		return false;
	}

	void drag(ConfigScreen s, double mx) {
	}

	boolean canReset() {
		return ref != null && defaultValue != null && !Objects.equals(ref.get(), defaultValue);
	}

	boolean matches(String query) {
		return name.toLowerCase(Locale.ROOT).contains(query) || desc.toLowerCase(Locale.ROOT).contains(query);
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	static Object copy(Object value) {
		return value instanceof List list ? new ArrayList<>(list) : value;
	}

	static boolean inside(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}
}
