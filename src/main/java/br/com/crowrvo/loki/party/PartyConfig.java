package br.com.crowrvo.loki.party;

import br.com.crowrvo.loki.shared.config.Option;

public class PartyConfig {
	@Option(name = "Party frame", desc = "A party frame on the HUD (move it with /loki hud): every member with face, rank color, leader gem and whether they are in your lobby; in a dungeon, their class and the health the dungeon sidebar shows. Read from the party messages in chat; type /pl once to sync a party you were already in.")
	public boolean enabled = true;

	@Option(name = "Show myself", desc = "Also list yourself in the frame.")
	public boolean showSelf = false;
}
