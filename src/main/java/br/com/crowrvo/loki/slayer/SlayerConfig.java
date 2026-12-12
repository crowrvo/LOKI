package br.com.crowrvo.loki.slayer;

import br.com.crowrvo.loki.shared.config.Option;

public class SlayerConfig {
	@Option(name = "Slayer tracker", desc = "A HUD piece (move it with /loki hud) for slayer quests: boss and tier, quest progress, boss timer, kills this session with average and best time, bosses and XP per hour, and XP to the next level. /loki slayer reset starts a new session.")
	public boolean enabled = true;
}
