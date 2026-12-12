package br.com.crowrvo.loki.rift;

import br.com.crowrvo.loki.shared.config.Option;
import br.com.crowrvo.loki.shared.config.Range;

public class RiftConfig {
	@Option(name = "Rift panel", desc = "A HUD piece in the Rift (move it with /loki hud): motes with how many you gain per hour (restarts after you spend motes or stop for 5 minutes), timecharms, Enigma Souls and Montezuma from the tab, and the Blood Effigies of Stillgore Château from the sidebar.")
	public boolean panel = true;

	@Option(name = "Rift Guide", desc = "The tasks of the Rift zone you are in, from the NEU Rift Guide, in the Quests tracker. Done tasks are learned when you open the Rift Guide menu, from your Enigma Souls, or by hand: /loki rift guide lists them, /loki rift guide done <n> ticks one.")
	public boolean guide = true;

	@Option(name = "Guide tasks shown", desc = "How many unfinished tasks of the zone the tracker lists.")
	@Range(min = 1, max = 10)
	public int guideTasks = 3;

	@Option(name = "Effigy waypoints", desc = "In Stillgore Château, marks the six Blood Effigies (positions from the Hypixel SkyBlock Wiki) through walls, with the distance, while the sidebar shows an intact one.")
	public boolean effigies = true;
}
