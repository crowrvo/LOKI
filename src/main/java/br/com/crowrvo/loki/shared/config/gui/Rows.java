package br.com.crowrvo.loki.shared.config.gui;

import br.com.crowrvo.loki.shared.config.Range;
import br.com.crowrvo.loki.shared.ui.Theme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

final class Rows {
	static final int OUTLINE = 0xFF1E1208;

	private Rows() {}

	static final class Toggle extends Row {
		Toggle(String name, String desc, int depth, Ref ref, Object def) {
			super(name, desc, depth);
			this.ref = ref;
			this.defaultValue = def;
		}

		@Override
		void renderControl(ConfigScreen s, GuiGraphicsExtractor g, Font font, int cx, int cy, int cw, int mx, int my) {
			boolean on = (boolean) ref.get();
			int sx = cx + cw - 24;
			String state = on ? "Enabled" : "Disabled";
			g.text(font, state, sx - 4 - font.width(state), cy + 2, on ? Theme.GREEN : Theme.RED, true);
			g.fill(sx, cy + 1, sx + 24, cy + 11, OUTLINE);
			g.fill(sx + 1, cy + 2, sx + 23, cy + 10, on ? Theme.GREEN_FILL : Theme.RED_FILL);
			int kx = on ? sx + 14 : sx;
			g.fill(kx, cy, kx + 10, cy + 12, OUTLINE);
			g.fill(kx + 1, cy + 1, kx + 9, cy + 11, Theme.KNOB);
		}

		@Override
		boolean click(ConfigScreen s, double mx, double my, int button) {
			if (super.click(s, mx, my, button)) return true;
			if (!inside(mx, my, controlX(), controlY(), controlW(), 12)) return false;
			ref.set(!(boolean) ref.get());
			s.changed(false);
			return true;
		}
	}

	static final class Text extends Row {
		final boolean regex;
		final Runnable remove;
		final String key;

		Text(String name, String desc, int depth, Ref ref, Object def, boolean regex, Runnable remove, String key) {
			super(name, desc, depth);
			this.ref = ref;
			this.defaultValue = def;
			this.regex = regex;
			this.remove = remove;
			this.key = key;
		}

		@Override
		boolean hasLabel() {
			return remove == null;
		}

		@Override
		int controlHeight(Font font) {
			return Theme.FIELD_H;
		}

		int boxW() {
			return controlW() - (remove != null ? Theme.ICON_BUTTON + 3 : 0);
		}

		boolean valid() {
			if (!regex) return true;
			try {
				Pattern.compile(String.valueOf(ref.get()));
				return true;
			} catch (PatternSyntaxException e) {
				return false;
			}
		}

		@Override
		void renderControl(ConfigScreen s, GuiGraphicsExtractor g, Font font, int cx, int cy, int cw, int mx, int my) {
			int bw = boxW();
			int h = Theme.FIELD_H;
			boolean hover = inside(mx, my, cx, cy, bw, h);
			if (!valid()) g.fill(cx - 1, cy - 1, cx + bw + 1, cy + h + 1, Theme.RED);
			else if (hover || s.isEditing(this)) g.fill(cx - 1, cy - 1, cx + bw + 1, cy + h + 1, Theme.GOLD_FILL);
			Theme.field(g, cx, cy, bw, h);
			if (!s.isEditing(this)) {
				String value = String.valueOf(ref.get());
				g.text(font, font.plainSubstrByWidth(value, bw - 12), cx + 6, cy + 5, Theme.WHITE, false);
			}
			if (remove != null) {
				int rx = cx + bw + 3;
				Theme.iconButton(g, font, rx, cy + 1, "✕", Theme.RED, inside(mx, my, rx, cy + 1, Theme.ICON_BUTTON, Theme.ICON_BUTTON));
			}
		}

		@Override
		boolean click(ConfigScreen s, double mx, double my, int button) {
			if (super.click(s, mx, my, button)) return true;
			if (remove != null && inside(mx, my, controlX() + boxW() + 3, controlY() + 1, Theme.ICON_BUTTON, Theme.ICON_BUTTON)) {
				remove.run();
				s.changed(true);
				return true;
			}
			if (!inside(mx, my, controlX(), controlY(), boxW(), Theme.FIELD_H)) return false;
			s.startEdit(this);
			return true;
		}
	}

	static final class Slider extends Row {
		private final Range range;
		private final boolean integer;

		Slider(String name, String desc, int depth, Ref ref, Object def, Range range, boolean integer) {
			super(name, desc, depth);
			this.ref = ref;
			this.defaultValue = def;
			this.range = range;
			this.integer = integer;
		}

		private double value() {
			return ((Number) ref.get()).doubleValue();
		}

		private int trackW() {
			return controlW() - 40;
		}

		@Override
		void renderControl(ConfigScreen s, GuiGraphicsExtractor g, Font font, int cx, int cy, int cw, int mx, int my) {
			int tw = trackW();
			double t = (value() - range.min()) / (range.max() - range.min());
			int fill = (int) (tw * Math.clamp(t, 0, 1));
			g.fill(cx - 1, cy + 4, cx + tw + 1, cy + 9, OUTLINE);
			g.fill(cx, cy + 5, cx + tw, cy + 8, Theme.TRACK);
			g.fill(cx, cy + 5, cx + fill, cy + 8, Theme.GOLD_FILL);
			g.fill(cx + fill - 3, cy, cx + fill + 4, cy + 13, OUTLINE);
			g.fill(cx + fill - 2, cy + 1, cx + fill + 3, cy + 12, Theme.KNOB);
			String text = integer ? String.valueOf((long) value()) : String.format("%.2f", value());
			g.text(font, text, cx + cw - font.width(text), cy + 2, Theme.YELLOW, true);
		}

		@Override
		boolean click(ConfigScreen s, double mx, double my, int button) {
			if (super.click(s, mx, my, button)) return true;
			if (!inside(mx, my, controlX() - 3, controlY(), trackW() + 6, 12)) return false;
			s.startDrag(this);
			drag(s, mx);
			return true;
		}

		@Override
		void drag(ConfigScreen s, double mx) {
			double t = Math.clamp((mx - controlX()) / trackW(), 0, 1);
			double v = range.min() + Math.round(t * (range.max() - range.min()) / range.step()) * range.step();
			v = Math.clamp(v, range.min(), range.max());
			Object current = ref.get();
			if (current instanceof Integer) ref.set((int) Math.round(v));
			else if (current instanceof Float) ref.set((float) v);
			else ref.set(v);
			s.changed(false);
		}
	}

	static final class Cycle extends Row {
		private final Object[] values;

		Cycle(String name, String desc, int depth, Ref ref, Object def, Object[] values) {
			super(name, desc, depth);
			this.ref = ref;
			this.defaultValue = def;
			this.values = values;
		}

		@Override
		void renderControl(ConfigScreen s, GuiGraphicsExtractor g, Font font, int cx, int cy, int cw, int mx, int my) {
			Theme.button(g, cx, cy, cw, 14, inside(mx, my, cx, cy, cw, 14), false);
			g.centeredText(font, String.valueOf(ref.get()), cx + cw / 2, cy + 3, Theme.YELLOW);
		}

		@Override
		int controlHeight(Font font) {
			return 14;
		}

		@Override
		boolean click(ConfigScreen s, double mx, double my, int button) {
			if (super.click(s, mx, my, button)) return true;
			if (!inside(mx, my, controlX(), controlY(), controlW(), 14)) return false;
			int i = List.of(values).indexOf(ref.get());
			ref.set(values[Math.floorMod(i + (button == 1 ? -1 : 1), values.length)]);
			s.changed(false);
			return true;
		}
	}

	static final class Chips extends Row {
		private final Enum<?>[] values;
		private final List<int[]> boxes = new ArrayList<>();

		Chips(String name, String desc, int depth, Ref ref, Object def, Enum<?>[] values) {
			super(name, desc, depth);
			this.ref = ref;
			this.defaultValue = def;
			this.values = values;
		}

		@SuppressWarnings("unchecked")
		private List<Object> list() {
			return (List<Object>) ref.get();
		}

		private void place(Font font, int cw) {
			boxes.clear();
			int x = 0, y = 0;
			for (Enum<?> v : values) {
				int w = font.width(v.toString()) + 10;
				if (x > 0 && x + w > cw) {
					x = 0;
					y += 17;
				}
				boxes.add(new int[]{x, y, w});
				x += w + 3;
			}
		}

		@Override
		int controlHeight(Font font) {
			place(font, CONTROL_W);
			return boxes.isEmpty() ? 14 : boxes.getLast()[1] + 14;
		}

		@Override
		void renderControl(ConfigScreen s, GuiGraphicsExtractor g, Font font, int cx, int cy, int cw, int mx, int my) {
			place(font, cw);
			List<Object> selected = list();
			for (int i = 0; i < values.length; i++) {
				int[] b = boxes.get(i);
				boolean on = selected.contains(values[i]);
				boolean hover = inside(mx, my, cx + b[0], cy + b[1], b[2], 14);
				Theme.button(g, cx + b[0], cy + b[1], b[2], 14, hover, on);
				g.text(font, values[i].toString(), cx + b[0] + 5, cy + b[1] + 3, on ? Theme.YELLOW : Theme.GRAY, true);
			}
		}

		@Override
		boolean click(ConfigScreen s, double mx, double my, int button) {
			if (super.click(s, mx, my, button)) return true;
			for (int i = 0; i < values.length; i++) {
				int[] b = boxes.get(i);
				if (!inside(mx, my, controlX() + b[0], controlY() + b[1], b[2], 14)) continue;
				List<Object> list = list();
				if (!list.remove(values[i])) list.add(values[i]);
				list.sort(Comparator.comparingInt(o -> ((Enum<?>) o).ordinal()));
				s.changed(false);
				return true;
			}
			return false;
		}
	}

	static final class Header extends Row {
		private final Supplier<String> title;
		final String key;
		private final Runnable up, down, remove;

		Header(Supplier<String> title, String desc, int depth, String key, Runnable up, Runnable down, Runnable remove) {
			super("", desc, depth);
			this.title = title;
			this.key = key;
			this.up = up;
			this.down = down;
			this.remove = remove;
		}

		@Override
		boolean hasLabel() {
			return false;
		}

		@Override
		boolean matches(String query) {
			return title.get().toLowerCase(Locale.ROOT).contains(query) || super.matches(query);
		}

		@Override
		int controlHeight(Font font) {
			return Theme.ICON_BUTTON;
		}

		private int buttonX(int i) {
			return controlX() + controlW() - (3 - i) * (Theme.ICON_BUTTON + 2);
		}

		@Override
		void renderControl(ConfigScreen s, GuiGraphicsExtractor g, Font font, int cx, int cy, int cw, int mx, int my) {
			int h = Theme.ICON_BUTTON;
			boolean hover = inside(mx, my, cx, cy, cw, h);
			g.fill(cx - 2, cy, cx + cw, cy + h, hover ? 0x38C99A2E : 0x20C99A2E);
			g.fill(cx - 2, cy + h - 1, cx + cw, cy + h, 0x80C99A2E);
			g.text(font, (s.isExpanded(this) ? "▾ " : "▸ ") + title.get(), cx + 2, cy + 4, hover ? Theme.YELLOW : Theme.GOLD, true);
			String[] icons = {"▲", "▼", "✕"};
			Runnable[] ops = {up, down, remove};
			for (int i = 0; i < 3; i++) {
				if (ops[i] == null) continue;
				int bx = buttonX(i);
				Theme.iconButton(g, font, bx, cy, icons[i], i == 2 ? Theme.RED : Theme.WHITE, inside(mx, my, bx, cy, Theme.ICON_BUTTON, Theme.ICON_BUTTON));
			}
		}

		@Override
		boolean click(ConfigScreen s, double mx, double my, int button) {
			if (!inside(mx, my, controlX(), controlY(), controlW(), Theme.ICON_BUTTON)) return false;
			Runnable[] ops = {up, down, remove};
			for (int i = 0; i < 3; i++) {
				if (ops[i] != null && inside(mx, my, buttonX(i), controlY(), Theme.ICON_BUTTON, Theme.ICON_BUTTON)) {
					ops[i].run();
					s.changed(true);
					return true;
				}
			}
			s.toggle(this);
			return true;
		}
	}

	static final class Button extends Row {
		private final String label;
		private final Runnable action;

		Button(String label, int depth, Runnable action) {
			super("", "", depth);
			this.label = label;
			this.action = action;
		}

		@Override
		boolean hasLabel() {
			return false;
		}

		@Override
		boolean matches(String query) {
			return false;
		}

		@Override
		void renderControl(ConfigScreen s, GuiGraphicsExtractor g, Font font, int cx, int cy, int cw, int mx, int my) {
			int w = font.width(label) + 14;
			Theme.button(g, cx, cy, w, 14, inside(mx, my, cx, cy, w, 14), false);
			g.text(font, label, cx + 7, cy + 3, Theme.GREEN, true);
		}

		@Override
		boolean click(ConfigScreen s, double mx, double my, int button) {
			if (!inside(mx, my, controlX(), controlY(), controlW(), 14)) return false;
			action.run();
			s.changed(true);
			return true;
		}
	}
}
