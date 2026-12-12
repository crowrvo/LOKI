package br.com.crowrvo.loki.sacks.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.shared.skyblock.infra.Menus;
import br.com.crowrvo.loki.shared.skyblock.ui.MenuRedesigns;

public final class SackMenus {
	public static void register() {
		MenuRedesigns.register(screen -> {
			if (!LokiClient.CONFIG.menus.sacks) return null;
			String title = Menus.title(screen);
			if (title.equals("Sack of Sacks")) return new RackView(screen);
			return title.endsWith("Sack") ? new SackView(screen) : null;
		});
	}

	private SackMenus() {}
}
