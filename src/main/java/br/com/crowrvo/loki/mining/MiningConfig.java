package br.com.crowrvo.loki.mining;

import br.com.crowrvo.loki.shared.config.Option;

public class MiningConfig {
	@Option(name = "Commissions", desc = "In the Dwarven Mines, the commissions from the tab show as a group in the Quests tracker, with the progress of each one.")
	public boolean commissions = true;
}
