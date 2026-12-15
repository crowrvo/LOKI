package br.com.crowrvo.loki.storage.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.shared.skyblock.infra.Menus;
import br.com.crowrvo.loki.shared.skyblock.ui.MenuRedesigns;
import br.com.crowrvo.loki.storage.domain.Storage;

public final class StorageMenus {
	public static void register() {
		MenuRedesigns.register(screen -> {
			if (!LokiClient.CONFIG.menus.storage) return null;
			String title = Menus.title(screen);
			if (Storage.overview(title)) return new StorageView(screen, null);
			Storage.Opened opened = Storage.opened(title);
			return opened == null ? null : new StorageView(screen, opened);
		});
	}

	private StorageMenus() {}
}
