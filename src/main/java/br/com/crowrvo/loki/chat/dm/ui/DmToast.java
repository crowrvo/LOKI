package br.com.crowrvo.loki.chat.dm.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.hud.ui.MenuBar;
import br.com.crowrvo.loki.shared.ui.Theme;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class DmToast {
	private static final long SHOW_MS = 3000;
	private static final long FADE_MS = 300;
	private static final int MAX_BODY_W = 200;

	private static String player;
	private static String body;
	private static int pending;
	private static long shownAt;
	private static int x, y, w, h;

	public static void register() {
		HudElementRegistry.attachElementAfter(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath("loki", "dm_toast"),
				(g, delta) -> render(g));
	}

	public static void show(String from, String text) {
		pending = visible() && from.equalsIgnoreCase(player) ? pending + 1 : 1;
		player = from;
		body = text;
		shownAt = System.currentTimeMillis();
	}

	private static boolean visible() {
		return player != null && System.currentTimeMillis() - shownAt < SHOW_MS;
	}

	public static boolean click(double mx, double my) {
		if (!visible() || mx < x || mx >= x + w || my < y || my >= y + h) return false;
		LokiClient.openDms(player);
		player = null;
		return true;
	}

	private static void render(GuiGraphicsExtractor g) {
		if (!visible()) return;
		Minecraft mc = Minecraft.getInstance();
		Font font = Theme.font();
		long age = System.currentTimeMillis() - shownAt;
		float alpha = Math.min(1f, Math.min(age, SHOW_MS - age) / (float) FADE_MS);

		String count = pending > 1 ? " (" + pending + ")" : "";
		String shown = font.width(body) > MAX_BODY_W ? font.plainSubstrByWidth(body, MAX_BODY_W) + "…" : body;
		Component text = Component.literal("✉ ").withStyle(ChatFormatting.LIGHT_PURPLE)
				.append(Component.literal(player + count).withStyle(ChatFormatting.LIGHT_PURPLE))
				.append(Component.literal(": ").withStyle(ChatFormatting.GRAY))
				.append(Component.literal(shown).withStyle(ChatFormatting.GRAY));

		boolean chatOpen = mc.gui.hud.getChat().isChatFocused();
		double pct = chatOpen ? mc.options.chatHeightFocused().get() : mc.options.chatHeightUnfocused().get();
		int chatH = (int) (ChatComponent.getHeight(pct) * mc.options.chatScale().get());
		w = font.width(text) + 10;
		h = 15;
		x = 2;
		y = g.guiHeight() - MenuBar.chatBottom() - chatH - h - 4;

		Theme.framePurple(g, x, y, w, h, alpha);
		g.text(font, text, x + 5, y + 4, argb(0xFF, alpha, 0xFFFFFF), true);
	}

	private static int argb(int a, float alpha, int rgb) {
		return (Math.max(4, (int) (a * alpha)) << 24) | rgb;
	}

	private DmToast() {}
}
