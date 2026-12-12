package br.com.crowrvo.loki.wardrobe.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.shared.skyblock.infra.Menus;
import br.com.crowrvo.loki.shared.skyblock.ui.MenuRedesigns;

public final class Wardrobes {
	public static void register() {
		MenuRedesigns.register(screen -> {
			String title = Menus.title(screen);
			var menus = LokiClient.CONFIG.menus;
			if (menus.wardrobe && (title.contains("Armor Sets") || title.contains("Equipment Sets") || title.startsWith("Wardrobe")))
				return new SetsScreen(screen);
			if (menus.loadouts && title.contains("Loadouts")) return new LoadoutScreen(screen);
			return null;
		});
	}

	private Wardrobes() {}
}
