package br.com.crowrvo.loki.mining;

import br.com.crowrvo.loki.shared.config.Option;

public class MiningConfig {
	@Option(name = "Mining panel", desc = "A HUD piece in the mines (move it with /loki hud): commissions with progress bars and each powder with how much you gain per hour. The rate restarts after you spend powder or stop for 5 minutes.")
	public boolean panel = true;
}
