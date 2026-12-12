package br.com.crowrvo.loki.garden;

import br.com.crowrvo.loki.shared.config.Option;

public class GardenConfig {
	@Option(name = "Garden panel", desc = "A HUD piece on the Garden (move it with /loki hud): pests alive and their plots, spray, repellent and cooldown, the visitor queue in rarity colors and Jacob's Contest.")
	public boolean panel = true;

	@Option(name = "Visitor offer value", desc = "On a visitor's Accept Offer: what the required items cost at Bazaar/BIN, what the reward items are worth and the coins paid per copper.")
	public boolean offerValue = true;

	@Option(name = "Garden alerts", desc = "A toast when the visitor queue fills up and one minute before Jacob's Contest starts.")
	public boolean alerts = true;
}
