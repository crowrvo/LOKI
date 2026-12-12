package br.com.crowrvo.loki.fishing;

import br.com.crowrvo.loki.shared.config.Option;

public class FishingConfig {
	@Option(name = "Rare sea creature alert", desc = "When a legendary sea creature surfaces you get a banner, and a mythic one (Thunder, Lord Jawbus, Ragnarok, Titanoboa...) gets thunder and a red flash. Double hooks are marked.")
	public boolean rareAlert = true;

	@Option(name = "Mythic only", desc = "Only alert for mythic sea creatures.")
	public boolean mythicOnly = false;
}
