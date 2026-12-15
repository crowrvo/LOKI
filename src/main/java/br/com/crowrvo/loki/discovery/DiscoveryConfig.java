package br.com.crowrvo.loki.discovery;

import br.com.crowrvo.loki.shared.config.Option;

public class DiscoveryConfig {
	@Option(name = "New area cinematic", desc = "NEW AREA DISCOVERED! becomes a Norse banner: a dark band opening between gilded lines, drifting runes, the area's name carved in letter by letter with a sweep of light, and the things to do there from the chat. Replaces the Hypixel title; the chat block leaves the All tab and stays in the System tab as a log.")
	public boolean areas = true;

	@Option(name = "Things to do", desc = "List the tips the server sends with a new area (Talk to the Lazy Miner...) under the banner.")
	public boolean tips = true;

	@Option(name = "Sound", desc = "Play the discovery chimes.")
	public boolean sound = true;
}
