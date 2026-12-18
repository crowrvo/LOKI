package br.com.crowrvo.loki.etherwarp;

import br.com.crowrvo.loki.shared.config.Option;

public class EtherwarpConfig {
	@Option(name = "Target highlight", desc = "While you sneak holding an item with Ether Transmission, outlines the block you would warp to: green when you can land there, red when it is out of range or the two blocks above it are not free.")
	public boolean highlight = true;

	@Option(name = "Warp ding", desc = "A note plays when an etherwarp lands.")
	public boolean ding = true;
}
