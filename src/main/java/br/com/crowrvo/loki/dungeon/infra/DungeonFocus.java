package br.com.crowrvo.loki.dungeon.infra;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.dungeon.DungeonConfig;
import br.com.crowrvo.loki.hud.domain.HudElement;
import br.com.crowrvo.loki.shared.skyblock.infra.WorldInfo;

public final class DungeonFocus {
	public static boolean active() {
		return LokiClient.CONFIG.dungeon.focus && WorldInfo.inDungeon();
	}

	public static boolean hides(HudElement e) {
		DungeonConfig c = LokiClient.CONFIG.dungeon;
		return c.focus && !c.keep.contains(e) && WorldInfo.inDungeon();
	}

	public static boolean hidesBar() {
		return !LokiClient.CONFIG.dungeon.menuBar && active();
	}

	public static boolean hidesWorld() {
		return !LokiClient.CONFIG.dungeon.world && active();
	}

	private DungeonFocus() {}
}
