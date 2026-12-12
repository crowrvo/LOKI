package br.com.crowrvo.loki.dev;

import br.com.crowrvo.loki.shared.config.Option;

public class DevConfig {
	@Option(name = "Record Menus", desc = "Save every SkyBlock menu you open (title and items with lore) to config/loki/menus, to study and redesign them.")
	public boolean recordMenus = false;

	@Option(name = "Data Log", desc = "Log what the server shows (chat, action bar, titles, boss bars, tab, sidebar, nametags, held items...) to logs/loki, one file per day, kept 14 days.")
	public boolean dataLog = true;
}
