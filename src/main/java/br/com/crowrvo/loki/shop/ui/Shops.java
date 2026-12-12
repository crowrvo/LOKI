package br.com.crowrvo.loki.shop.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.shared.skyblock.MenusConfig;
import br.com.crowrvo.loki.shared.skyblock.ui.MenuRedesigns;

public final class Shops {
	public static void register() {
		MenuRedesigns.register(screen -> LokiClient.CONFIG.menus.shops == MenusConfig.Shops.OFF || screen.getMenu().slots.size() < 54 ? null : new ShopScreen(screen));
	}

	private Shops() {}
}
