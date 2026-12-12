package br.com.crowrvo.loki.shared.ui;

import br.com.crowrvo.loki.shared.config.Option;
import br.com.crowrvo.loki.shared.config.Range;

public class SoundsConfig {
	@Option(name = "Interface sounds", desc = "Wood knocks on LOKI buttons and redesigned menus, a page turn when a LOKI screen opens.")
	public boolean interfaceSounds = true;

	@Option(name = "Volume", desc = "Volume of every LOKI sound: interface, toasts, loot celebrations and level ups. On top of the game's own volume.")
	@Range(min = 0, max = 100)
	public int volume = 80;
}
