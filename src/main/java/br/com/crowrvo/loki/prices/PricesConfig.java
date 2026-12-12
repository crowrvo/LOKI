package br.com.crowrvo.loki.prices;

import br.com.crowrvo.loki.shared.config.Option;

public class PricesConfig {
	@Option(name = "Tooltip prices", desc = "Adds the price to every SkyBlock item tooltip: Bazaar instant buy and sell, or the lowest Buy It Now on the Auction House. Bazaar from the Hypixel API every 5 minutes, BIN from Coflnet every 10 minutes.")
	public boolean tooltip = true;

	@Option(name = "Stack total", desc = "For stacks, also show the price of the whole stack.")
	public boolean stackTotal = true;

	@Option(name = "Craft costs", desc = "In the Codex Breakdown and on pinned crafts: what is still missing costs at Bazaar/BIN prices, and whether each step is cheaper to buy or to craft from what is below it.")
	public boolean craftCosts = true;
}
