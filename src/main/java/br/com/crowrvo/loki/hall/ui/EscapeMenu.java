package br.com.crowrvo.loki.hall.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.shared.skyblock.MenusConfig;
import br.com.crowrvo.loki.shared.skyblock.infra.WorldInfo;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.shared.ui.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;

import java.util.List;

public final class EscapeMenu {
	private static final long RETRY_MS = 1500;
	private static long sentAt;

	public static boolean open(boolean shift, boolean repeat) {
		Minecraft mc = Minecraft.getInstance();
		MenusConfig c = LokiClient.CONFIG.menus;
		long now = System.currentTimeMillis();
		if (repeat) return now - sentAt < RETRY_MS;
		if (shift || !c.escapeMenu || c.skyblockMenu == MenusConfig.SkyBlockMenu.OFF || mc.player == null
				|| mc.gui.screen() != null || !WorldInfo.skyBlockSidebar() || now - sentAt < RETRY_MS) return false;
		sentAt = now;
		if (mc.player.isUsingItem()) mc.gameMode.releaseUsingItem(mc.player);
		mc.player.connection.sendCommand("sbmenu");
		return true;
	}

	static void opened() {
		sentAt = 0;
	}

	record Action(String label, int color, Runnable run) {}

	static final int H = 15, GAP = 3;

	static final List<Action> ACTIONS = List.of(
			new Action("Options", Theme.WHITE, () -> leave(() -> LokiClient.openScreen(new OptionsScreen(null, Minecraft.getInstance().options)))),
			new Action("Game Menu", Theme.WHITE, () -> leave(() -> LokiClient.openScreen(new PauseScreen(true)))),
			new Action("Disconnect", Theme.RED, () -> leave(EscapeMenu::disconnect)));

	static int width(Font font) {
		int w = -GAP;
		for (Action a : ACTIONS) w += font.width(a.label) + 10 + GAP;
		return w;
	}

	static int draw(HallScreen.View view, GuiGraphicsExtractor g, Font font, int x, int y, int mx, int my) {
		for (Action a : ACTIONS) {
			Component text = RawText.fromLegacy(a.label, '§');
			int w = font.width(text) + 10;
			boolean hover = mx >= x && my >= y && mx < x + w && my < y + H;
			Theme.button(g, x, y, w, H, hover, false);
			g.text(font, text, x + 5, y + 4, hover ? Theme.YELLOW : a.color, true);
			view.addAction(x, y, w, H, a.run);
			x += w + GAP;
		}
		return x - GAP;
	}

	private static void leave(Runnable then) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null) mc.player.closeContainer();
		then.run();
	}

	private static void disconnect() {
		Minecraft mc = Minecraft.getInstance();
		mc.getReportingContext().draftReportHandled(mc, new PauseScreen(true), () -> mc.disconnectFromWorld(ClientLevel.DEFAULT_QUIT_MESSAGE), true);
	}

	private EscapeMenu() {}
}
