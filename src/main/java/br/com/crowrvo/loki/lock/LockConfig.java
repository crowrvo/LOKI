package br.com.crowrvo.loki.lock;

import br.com.crowrvo.loki.shared.config.Option;

public class LockConfig {
	@Option(name = "Item lock", desc = "Press the lock key (L) over an item in any inventory to lock it: it can no longer be dropped, thrown out of a menu, sold to an NPC, salvaged or put in a trade. Items with a SkyBlock UUID stay locked wherever they go; stackables lock their inventory slot instead.")
	public boolean enabled = true;

	@Option(name = "Lock marks", desc = "Mark locked items with a bright notch in the middle of each slot edge.")
	public boolean padlocks = true;
}
