package br.com.crowrvo.loki.waypoints;

import br.com.crowrvo.loki.shared.config.Option;

public class WaypointsConfig {
	@Option(name = "Fairy soul waypoints", desc = "Marks every fairy soul on the island you have not collected yet (positions from the NEU repo), through walls, with the distance. Collected ones are learned from the \"You found a Fairy Soul\" and \"already found\" messages. Also /loki souls.")
	public boolean fairySouls = false;

	@Option(name = "Enigma soul waypoints", desc = "In the Rift, marks every Enigma Soul you have not found yet (positions from the Hypixel SkyBlock Wiki), through walls, with the distance. Found ones are learned from the find message; /loki rift found marks the nearest by hand, /loki rift toggles both Rift markers.")
	public boolean enigmaSouls = false;

	@Option(name = "Montezuma waypoints", desc = "In the Rift, marks the Montezuma soul pieces you have not found yet (positions from the wiki).")
	public boolean montezuma = false;
}
