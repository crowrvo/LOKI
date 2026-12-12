package br.com.crowrvo.loki.packs.ui;

import br.com.crowrvo.loki.packs.infra.ArmorLooks;
import br.com.crowrvo.loki.packs.infra.CatsPacks;
import br.com.crowrvo.loki.packs.infra.PackSettings;
import br.com.crowrvo.loki.packs.infra.SkyModels;
import net.fabricmc.loader.api.FabricLoader;

public final class Packs {
	private Packs() {}

	public static void register() {
		if (FabricLoader.getInstance().isModLoaded("catharsis")) return;
		CatsPacks.unpackAll();
		PackSettings.register();
		SkyModels.register();
		ArmorLooks.register();
	}
}
