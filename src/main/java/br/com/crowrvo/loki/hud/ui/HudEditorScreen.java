package br.com.crowrvo.loki.hud.ui;

import br.com.crowrvo.loki.shared.ui.Mouse;
import com.mojang.blaze3d.platform.InputConstants;
import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.hud.domain.HudElement;
import br.com.crowrvo.loki.hud.domain.HudLayout;
import br.com.crowrvo.loki.hud.infra.HudLayouts;
import br.com.crowrvo.loki.shared.ui.Theme;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;


import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class HudEditorScreen extends Screen {
	private static final int BUTTON_H = 16, BAR_Y = 4, OUTLINE = 0xFFE0A82E, FILL = 0x30E0A82E, FILL_HOVER = 0x60E0A82E;

	private record Button(String label, int x, int w, Runnable action) {}

	private final Screen parent;
	private final List<Button> buttons = new ArrayList<>();
	private List<String> presets;
	private int preset;
	private EditBox name;
	private String status = "";
	private long statusUntil;
	private HudElement dragging;
	private int grabX, grabY;
	private boolean grid = true;
	private static final int GRID = 5;

	public HudEditorScreen(Screen parent) {
		super(Minecraft.getInstance(), Theme.font(), Component.literal("HUD Editor"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		presets = HudLayouts.presets();
		preset = Math.max(0, presets.indexOf(LokiClient.CONFIG.hud.preset));
		buttons.clear();
		int nameW = 90, presetW = 96;
		int total = 16 + presetW + 16 + 4 + 44 + 10 + nameW + 4 + 40 + 10 + 44 + 4 + 40;
		int x = (width - total) / 2;
		buttons.add(new Button("<", x, 16, () -> cycle(-1)));
		x += 16 + presetW;
		buttons.add(new Button(">", x, 16, () -> cycle(1)));
		x += 20;
		buttons.add(new Button("Apply", x, 44, this::apply));
		x += 54;
		name = new EditBox(font, x + 4, BAR_Y + 4, nameW - 8, 10, Component.literal("Preset name"));
		name.setBordered(false);
		name.setMaxLength(32);
		name.setHint(Component.literal("New preset...").withStyle(ChatFormatting.DARK_GRAY));
		addRenderableWidget(name);
		x += nameW + 4;
		buttons.add(new Button("Save", x, 40, this::save));
		x += 50;
		buttons.add(new Button("Reset", x, 44, () -> {
			String fit = HudLayouts.fitting(width);
			HudLayouts.apply(fit);
			preset = presets.indexOf(fit);
			flash("Back to the default layout");
		}));
		x += 48;
		buttons.add(new Button("Done", x, 40, this::onClose));
	}

	private int presetX() {
		return buttons.getFirst().x + 16;
	}

	private void cycle(int step) {
		preset = Math.floorMod(preset + step, presets.size());
	}

	private void apply() {
		HudLayouts.apply(presets.get(preset));
		flash("Applied " + presets.get(preset));
	}

	private void save() {
		String n = HudLayouts.sanitize(name.getValue());
		if (n.isEmpty()) {
			flash("Type a name first");
			return;
		}
		if (HudLayouts.isBuiltIn(n)) {
			flash(n + " is a built-in preset");
			return;
		}
		try {
			HudLayouts.save(n);
			presets = HudLayouts.presets();
			preset = presets.indexOf(n);
			name.setValue("");
			flash("Saved " + n);
		} catch (IOException e) {
			flash("Could not save: " + e.getMessage());
		}
	}

	private void flash(String text) {
		status = text;
		statusUntil = System.currentTimeMillis() + 2500;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		if (dragging != null) {
			if (grid) {
				for (int gx = 0; gx < width; gx += GRID * 4) g.fill(gx, 0, gx + 1, height, 0x14FFFFFF);
				for (int gy = 0; gy < height; gy += GRID * 4) g.fill(0, gy, width, gy + 1, 0x14FFFFFF);
			}
			g.fill(width / 2, 0, width / 2 + 1, height, 0x40FFFFFF);
			g.fill(0, height / 2, width, height / 2 + 1, 0x40FFFFFF);
		}
		HudElement hover = dragging != null ? dragging : at(mouseX, mouseY);
		for (HudElement e : HudElement.values()) {
			if (e == HudElement.DEFENSE && !Theme.saga()) continue;
			int[] b = HudLayouts.box(e, width, height);
			g.fill(b[0], b[1], b[0] + b[2], b[1] + b[3], e == hover ? FILL_HOVER : FILL);
			g.outline(b[0], b[1], b[2], b[3], OUTLINE);
			int ly = b[1] + 2 + font.lineHeight > height ? b[1] - font.lineHeight - 1 : b[1] + 2;
			g.text(font, e.label, b[0] + 3, ly, e == hover ? Theme.YELLOW : Theme.WHITE, true);
			float s = HudLayouts.scale(e);
			if (s != 1 || e == hover) {
				String scale = "x" + s;
				g.text(font, scale, b[0] + b[2] - font.width(scale) - 2, ly, Theme.GRAY, true);
			}
		}

		Theme.inset(g, buttons.getFirst().x - 6, BAR_Y - 3, buttons.getLast().x + 46 - buttons.getFirst().x + 6, BUTTON_H + 6);
		for (Button b : buttons) {
			boolean over = inside(mouseX, mouseY, b.x, BAR_Y, b.w, BUTTON_H);
			Theme.button(g, b.x, BAR_Y, b.w, BUTTON_H, over, false);
			g.text(font, b.label, b.x + (b.w - font.width(b.label)) / 2 + 1, BAR_Y + 4, over ? Theme.YELLOW : Theme.WHITE, true);
		}
		String current = presets.get(preset);
		boolean applied = current.equals(LokiClient.CONFIG.hud.preset);
		String label = font.plainSubstrByWidth(current, 90);
		g.text(font, label, presetX() + (96 - font.width(label)) / 2, BAR_Y + 4, applied ? Theme.GOLD : Theme.GRAY, true);
		Theme.field(g, name.getX() - 4, BAR_Y - 1, name.getWidth() + 8, Theme.FIELD_H);
		String hint = System.currentTimeMillis() < statusUntil ? status : "Drag to move · scroll to resize · right click: x1 · G: grid " + (grid ? "on" : "off") + " · Esc saves";
		g.text(font, hint, (width - font.width(hint)) / 2, BAR_Y + BUTTON_H + 7, Theme.GRAY, true);
		super.extractRenderState(g, mouseX, mouseY, a);
	}

	private HudElement at(double mx, double my) {
		HudElement found = null;
		for (HudElement e : HudElement.values()) {
			if (e == HudElement.DEFENSE && !Theme.saga()) continue;
			int[] b = HudLayouts.box(e, width, height);
			if (inside(mx, my, b[0], b[1], b[2], b[3])) found = e;
		}
		return found;
	}

	private static boolean inside(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x(), my = event.y();
		if (name.isMouseOver(mx, my)) return super.mouseClicked(event, doubleClick);
		setFocused(null);
		for (Button b : buttons) {
			if (inside(mx, my, b.x, BAR_Y, b.w, BUTTON_H)) {
				b.action.run();
				return true;
			}
		}
		HudElement e = at(mx, my);
		if (e != null && Mouse.right(event)) {
			resize(e, 1f);
			return true;
		}
		if (e != null && Mouse.left(event)) {
			int[] b = HudLayouts.box(e, width, height);
			dragging = e;
			grabX = (int) mx - b[0];
			grabY = (int) my - b[1];
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (dragging == null) return super.mouseDragged(event, dx, dy);
		int[] b = HudLayouts.box(dragging, width, height);
		int x = Math.clamp((int) event.x() - grabX, 0, width - b[2]), y = Math.clamp((int) event.y() - grabY, 0, height - b[3]);
		if (grid) {
			x = Math.clamp(HudLayout.snap(x, GRID), 0, width - b[2]);
			y = Math.clamp(HudLayout.snap(y, GRID), 0, height - b[3]);
		}
		HudLayouts.move(dragging, HudLayout.at(x, y, b[2], b[3], width, height, HudLayouts.scale(dragging)));
		return true;
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double dx, double dy) {
		HudElement e = dragging != null ? dragging : at(mx, my);
		if (e == null || dy == 0) return super.mouseScrolled(mx, my, dx, dy);
		resize(e, HudLayout.step(HudLayouts.scale(e), dy > 0 ? 1 : -1));
		return true;
	}

	private void resize(HudElement e, float scale) {
		int[] b = HudLayouts.box(e, width, height);
		int cx = b[0] + b[2] / 2, cy = b[1] + b[3] / 2;
		float k = scale / HudLayouts.scale(e);
		int w = Math.round(b[2] * k), h = Math.round(b[3] * k);
		int x = Math.clamp(cx - w / 2, 0, Math.max(0, width - w)), y = Math.clamp(cy - h / 2, 0, Math.max(0, height - h));
		HudLayouts.move(e, HudLayout.at(x, y, w, h, width, height, scale));
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		dragging = null;
		return super.mouseReleased(event);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (!name.isFocused() && event.key() == InputConstants.KEY_G) {
			grid = !grid;
			return true;
		}
		if (name.isFocused() && event.isConfirmation()) {
			save();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void removed() {
		LokiClient.CONFIG.save();
	}

	@Override
	public void onClose() {
		minecraft.gui.setScreen(parent);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
