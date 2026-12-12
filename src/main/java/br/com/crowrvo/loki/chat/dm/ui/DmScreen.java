package br.com.crowrvo.loki.chat.dm.ui;

import br.com.crowrvo.loki.chat.dm.domain.Conversations;
import br.com.crowrvo.loki.chat.dm.domain.Conversations.Conversation;
import br.com.crowrvo.loki.shared.ui.Theme;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public final class DmScreen extends Screen {
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
	private static final int LIST_W = 112;
	private static final int SIDE = 10, TOP = 26, BOTTOM = 24;
	private static final int ROW_H = 16;
	private static final int MAX_COMMAND = 256;

	private final Conversations dms;
	private String selected;
	private EditBox input;
	private int scroll;
	private int x0, y0, x1, y1;

	public DmScreen(Conversations dms, String selected) {
		super(Minecraft.getInstance(), Theme.font(), Component.literal("Direct Messages"));
		this.dms = dms;
		this.selected = selected != null ? dms.get(selected).name
				: dms.list().stream().findFirst().map(c -> c.name).orElse(null);
	}

	@Override
	protected void init() {
		int w = Math.min(width - 20, 440);
		int h = Math.min(height - 20, 260);
		x0 = (width - w) / 2;
		y0 = (height - h) / 2;
		x1 = x0 + w;
		y1 = y0 + h;
		String draft = input != null ? input.getValue() : "";
		input = new EditBox(font, chatX() + 2, y1 - BOTTOM - Theme.FIELD_H + 5, x1 - SIDE - 14 - chatX(), 10, Component.literal("Message"));
		input.setBordered(false);
		input.setValue(draft);
		addRenderableWidget(input);
		setInitialFocus(input);
		select(selected);
	}

	private int chatX() {
		return x0 + LIST_W + 6;
	}

	private int listTop() {
		return y0 + TOP + 6;
	}

	private void select(String name) {
		selected = name;
		scroll = 0;
		dms.setOpen(name);
		input.setMaxLength(name == null ? 0 : MAX_COMMAND - "msg  ".length() - name.length());
	}

	private void send() {
		String text = input.getValue().trim();
		if (selected == null || text.isEmpty() || minecraft.player == null) return;
		minecraft.player.connection.sendCommand("msg " + selected + " " + text);
		input.setValue("");
		scroll = 0;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		Theme.panel(g, x0, y0, x1 - x0, y1 - y0);
		g.text(font, Component.literal("Direct Messages").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), x0 + Theme.PANEL_BORDER + 4, y0 + (Theme.PANEL_EDGE + TOP) / 2 - 4, Theme.WHITE, true);
		Theme.inset(g, x0 + SIDE, y0 + TOP, LIST_W - SIDE, y1 - BOTTOM - y0 - TOP);
		Theme.inset(g, chatX() - 6, y0 + TOP, x1 - SIDE - chatX() + 6, input.getY() - 9 - y0 - TOP);
		Theme.field(g, input.getX() - 6, input.getY() - 5, input.getWidth() + 12, Theme.FIELD_H);
		drawList(g, mouseX, mouseY);
		drawConversation(g);
		super.extractRenderState(g, mouseX, mouseY, a);
	}

	private void drawList(GuiGraphicsExtractor g, int mouseX, int mouseY) {
		List<Conversation> list = dms.list();
		if (list.isEmpty()) {
			g.text(font, "No DMs yet", x0 + SIDE + 8, listTop() + 2, Theme.GRAY, false);
			return;
		}
		int y = listTop();
		for (Conversation c : list) {
			if (y + ROW_H > y1 - BOTTOM - 4) break;
			boolean current = c.name.equalsIgnoreCase(selected);
			boolean hover = mouseX >= x0 + SIDE && mouseX < x0 + LIST_W && mouseY >= y && mouseY < y + ROW_H;
			Theme.button(g, x0 + SIDE + 6, y, LIST_W - SIDE - 12, ROW_H - 1, hover, current);
			g.text(font, c.name, x0 + SIDE + 12, y + 4, current ? Theme.YELLOW : Theme.WHITE, true);
			if (c.unread > 0) {
				String n = String.valueOf(c.unread);
				int bx = x0 + LIST_W - 12 - font.width(n) - 4;
				g.fill(bx, y + 3, x0 + LIST_W - 12, y + ROW_H - 4, Theme.RED_FILL);
				g.text(font, n, bx + 2, y + 4, Theme.WHITE, true);
			}
			y += ROW_H;
		}
	}

	private void drawConversation(GuiGraphicsExtractor g) {
		if (selected == null) {
			g.text(font, "Start one with /loki dm <player>", chatX() + 2, y0 + TOP + 6, Theme.GRAY, false);
			return;
		}
		g.text(font, Component.literal("✉ ").withStyle(ChatFormatting.LIGHT_PURPLE).append(Component.literal(selected).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)), chatX() + 2, y0 + TOP + 6, Theme.WHITE, true);
		g.fill(chatX(), y0 + TOP + 17, x1 - SIDE - 6, y0 + TOP + 18, 0x80C99A2E);

		int top = y0 + TOP + 21;
		int bottom = input.getY() - 12;
		List<FormattedCharSequence> lines = lines(x1 - SIDE - 10 - chatX());
		int visible = Math.max(1, (bottom - top) / font.lineHeight);
		scroll = Math.clamp(scroll, 0, Math.max(0, lines.size() - visible));

		g.enableScissor(chatX(), top, x1 - SIDE - 6, bottom);
		int y = bottom - font.lineHeight;
		for (int i = lines.size() - 1 - scroll; i >= 0 && y > top - font.lineHeight; i--, y -= font.lineHeight) {
			g.text(font, lines.get(i), chatX(), y, 0xFFFFFFFF);
		}
		g.disableScissor();
	}

	private List<FormattedCharSequence> lines(int width) {
		List<FormattedCharSequence> out = new ArrayList<>();
		for (Conversations.Message m : dms.get(selected).messages) {
			MutableComponent line = Component.literal(m.time().format(TIME) + " ").withStyle(ChatFormatting.DARK_GRAY)
					.append(Component.literal(m.incoming() ? selected : "You")
							.withStyle(m.incoming() ? ChatFormatting.AQUA : ChatFormatting.GREEN))
					.append(Component.literal(": ").withStyle(ChatFormatting.GRAY))
					.append(Component.literal(m.body()).withStyle(ChatFormatting.WHITE));
			out.addAll(font.split(line, width));
		}
		return out;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.x() >= x0 + SIDE && event.x() < x0 + LIST_W && event.y() >= listTop()) {
			int row = (int) (event.y() - listTop()) / ROW_H;
			List<Conversation> list = dms.list();
			if (row < list.size()) {
				select(list.get(row).name);
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		scroll += (int) Math.signum(scrollY) * 3;
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.isConfirmation() && input.isFocused()) {
			send();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void removed() {
		dms.setOpen(null);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
