package br.com.crowrvo.loki.packs;

import br.com.crowrvo.loki.shared.config.Option;

public class PacksConfig {
	@Option(name = "SkyBlock texture packs", desc = "Read packs made for Catharsis (FurfSky Reborn and others): item textures by SkyBlock id and armor textures. Packed .cats.zip packs are unpacked into a folder next to them; enable that folder in Resource Packs. Pack options: /loki pack.")
	public boolean enabled = true;

	@Option(name = "Armor textures", desc = "Use the pack's armor textures on players wearing SkyBlock armor.")
	public boolean armor = true;

	@Option(name = "Override server pack", desc = "Use the pack's item texture even when the Hypixel resource pack already gives the item one.")
	public boolean overrideServer = false;
}
