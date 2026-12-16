package br.com.crowrvo.loki.chronicle.ui;

import br.com.crowrvo.loki.chronicle.domain.Chronicle;
import br.com.crowrvo.loki.chronicle.domain.Chronicle.Group;
import br.com.crowrvo.loki.chronicle.infra.ChronicleTracker;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.shared.ui.Theme;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.List;
import java.util.Locale;

public final class ChronicleBoard {
	private static final int INK = 0xFF3B2614, TITLE_INK = 0xFF7A1E12, RULE = 0x403B2614;
	private static final int LINE_H = 10, BUTTON_H = 14, NOTE_TOP = 24, NOTE_BOTTOM = 12, NOTE_GAP = 8, SIDE = 8;
	private static final int[] INKS = {
			0xFF1A1008, 0xFF1E2A6B, 0xFF2E5A1E, 0xFF1E5A5A, 0xFF6B0F0F, 0xFF5A1E6B, 0xFF7A4A00, INK,
			0xFF6B5A44, 0xFF1E3E8B, 0xFF2E6B1E, 0xFF1E5E7A, 0xFF8B1E1E, 0xFF6B2E7A, 0xFF8A5A00, INK};

	public static int render(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, int scroll) {
		return render(g, font, x, y, w, h, scroll, "Chronicle", ChronicleTracker.view());
	}

	public record Button(String label, Runnable action) {}

	public interface Hits {
		void add(int x, int y, int w, int h, Runnable action);
	}

	public static int render(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, int scroll, String name, List<Group> groups) {
		return render(g, font, x, y, w, h, scroll, name, groups, List.of(), 0, 0, null);
	}

	public static int render(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, int scroll, String name, List<Group> groups,
			List<Button> buttons, int mx, int my, Hits hits) {
		if (Theme.saga()) return saga(g, font, x, y, w, h, scroll, name, groups, buttons, mx, my, hits);
		Theme.board(g, x, y, w, h);
		int sign = Math.min(w - 2 * SIDE, 140);
		Theme.noticeHeader(g, x + (w - sign) / 2, y + 4, sign);
		g.centeredText(font, name, x + w / 2, y + 10, Theme.GOLD);

		int top = y + Theme.NOTICE_HEADER_H + 8, bottom = y + h - 4;
		g.enableScissor(x, top, x + w, bottom);
		int ny = top - scroll;
		for (int i = 0; i < groups.size(); i++) {
			Group group = groups.get(i);
			Button button = i < buttons.size() ? buttons.get(i) : null;
			int nh = NOTE_TOP + group.lines().size() * LINE_H + NOTE_BOTTOM + (button != null ? BUTTON_H + 2 : 0);
			int nx = x + SIDE + (i % 2 == 0 ? 0 : 4), nw = w - 2 * SIDE - 4;
			if (ny + nh > top && ny < bottom) {
				note(g, font, group, nx, ny, nw, nh);
				if (button != null) {
					int bw = Math.min(nw - 2 * Theme.NOTICE_BORDER + 8, font.width(button.label()) + 16), bx = nx + (nw - bw) / 2, by = ny + nh - NOTE_BOTTOM - BUTTON_H + 2;
					boolean hover = mx >= bx && mx < bx + bw && my >= by && my < by + BUTTON_H && my >= top && my < bottom;
					Theme.button(g, bx, by, bw, BUTTON_H, hover, false);
					g.centeredText(font, button.label(), bx + bw / 2 + 1, by + 3, hover ? Theme.GOLD : 0xFFFFFFFF);
					if (hits != null && by >= top && by + BUTTON_H <= bottom) hits.add(bx, by, bw, BUTTON_H, button.action());
				}
			}
			ny += nh + NOTE_GAP;
		}
		g.disableScissor();

		int content = ny + scroll - top - NOTE_GAP, view = bottom - top, max = Math.max(0, content - view);
		if (max > 0) {
			int knob = Math.max(12, view * view / content), at = top + (view - knob) * Math.min(scroll, max) / max;
			g.fill(x + w - 4, top, x + w - 2, bottom, Theme.TRACK);
			g.fill(x + w - 4, at, x + w - 2, at + knob, Theme.KNOB);
		}
		return max;
	}

	private static final int SAGA_HEAD = 14, SAGA_GAP = 4, TEXT = 0xFFE9DFC8;

	private static int saga(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, int scroll, String name, List<Group> groups,
			List<Button> buttons, int mx, int my, Hits hits) {
		Component heading = Theme.title(Component.literal(name.toUpperCase(Locale.ROOT)));
		Theme.neon(g, font, heading, x + (w - font.width(heading)) / 2, y + 4, Theme.Glow.GOLD);
		Theme.divider(g, x + 8, y + 15, w - 16);
		int top = y + 24, bottom = y + h - 4, ix = x + 10, iw = w - 24;
		g.enableScissor(x, top, x + w, bottom);
		int ny = top - scroll;
		for (int i = 0; i < groups.size(); i++) {
			Group group = groups.get(i);
			Button button = i < buttons.size() ? buttons.get(i) : null;
			int nh = SAGA_HEAD + group.lines().size() * LINE_H + (button != null ? BUTTON_H + 4 : 0);
			if (ny + nh > top && ny < bottom) {
				boolean claim = group.title().equals("To claim");
				Theme.gem(g, ix, ny + 1, claim ? 0xFFFF7A2A : 0xFFC99A2E);
				Theme.neon(g, font, Theme.title(Component.literal(group.title())), ix + 10, ny + 1, claim ? Theme.Glow.FIRE : Theme.Glow.GOLD);
				int ly = ny + SAGA_HEAD;
				for (Chronicle.Line line : group.lines()) {
					Component value = light(font, line.value(), iw / 2);
					int vw = font.width(value);
					g.text(font, light(font, line.label(), iw - vw - 6), ix, ly, TEXT, false);
					g.text(font, value, ix + iw - vw, ly, TEXT, false);
					ly += LINE_H;
				}
				if (button != null) {
					int bw = Math.min(iw, font.width(button.label()) + 16), bx = ix + (iw - bw) / 2, by = ly + 2;
					boolean hover = mx >= bx && mx < bx + bw && my >= by && my < by + BUTTON_H && my >= top && my < bottom;
					Theme.button(g, bx, by, bw, BUTTON_H, hover, false);
					g.centeredText(font, button.label(), bx + bw / 2 + 1, by + 3, hover ? Theme.GOLD : 0xFFFFFFFF);
					if (hits != null && by >= top && by + BUTTON_H <= bottom) hits.add(bx, by, bw, BUTTON_H, button.action());
				}
				if (i < groups.size() - 1) Theme.divider(g, ix + iw / 6, ny + nh + SAGA_GAP / 2 - 1, iw * 2 / 3);
			}
			ny += nh + SAGA_GAP + Theme.DIVIDER_H;
		}
		g.disableScissor();
		int content = ny + scroll - top, view = bottom - top, max = Math.max(0, content - view);
		if (max > 0) {
			int knob = Math.max(12, view * view / content), at = top + (view - knob) * Math.min(scroll, max) / max;
			g.fill(x + w - 4, top, x + w - 3, bottom, Theme.TRACK);
			g.fill(x + w - 5, at, x + w - 2, at + knob, Theme.KNOB);
		}
		return max;
	}

	private static MutableComponent light(Font font, String legacy, int max) {
		MutableComponent out = Component.empty();
		String fitted = font.plainSubstrByWidth(ChatFormatting.stripFormatting(legacy), max);
		Component full = RawText.fromLegacy(legacy, '§');
		return fitted.length() >= ChatFormatting.stripFormatting(legacy).length() ? out.append(full) : out.append(Component.literal(fitted).withColor(TEXT));
	}

	private static void note(GuiGraphicsExtractor g, Font font, Group group, int x, int y, int w, int h) {
		Theme.notice(g, x, y, w, h);
		Theme.nail(g, x + w / 2, y + 6);
		int ix = x + Theme.NOTICE_BORDER - 4, iw = w - 2 * (Theme.NOTICE_BORDER - 4);
		Component title = Theme.title(Component.literal(group.title()));
		g.text(font, title, x + (w - font.width(title)) / 2, y + 12, TITLE_INK, false);
		g.fill(ix, y + 21, ix + iw, y + 22, RULE);
		int ly = y + NOTE_TOP;
		for (Chronicle.Line line : group.lines()) {
			Component value = ink(font, line.value(), iw / 2);
			int vw = font.width(value);
			g.text(font, ink(font, line.label(), iw - vw - 6), ix, ly, INK, false);
			g.text(font, value, ix + iw - vw, ly, INK, false);
			ly += LINE_H;
		}
		if (group.title().equals("To claim")) Theme.seal(g, x + w - 14, y + h - 12);
	}

	private static MutableComponent ink(Font font, String legacy, int max) {
		MutableComponent out = Component.empty();
		int color = INK, used = 0;
		StringBuilder run = new StringBuilder();
		for (int i = 0; i <= legacy.length(); i++) {
			boolean code = i < legacy.length() - 1 && legacy.charAt(i) == '§';
			if (i < legacy.length() && !code) {
				run.append(legacy.charAt(i));
				continue;
			}
			String part = font.plainSubstrByWidth(run.toString(), Math.max(0, max - used));
			out.append(Component.literal(part).withColor(color));
			used += font.width(part);
			if (part.length() < run.length()) break;
			run.setLength(0);
			if (!code) break;
			int k = "0123456789abcdef".indexOf(Character.toLowerCase(legacy.charAt(++i)));
			if (k >= 0) color = INKS[k];
			else if (Character.toLowerCase(legacy.charAt(i)) == 'r') color = INK;
		}
		return out;
	}


	private ChronicleBoard() {}
}
