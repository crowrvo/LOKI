package br.com.crowrvo.loki.combat.ui;

import br.com.crowrvo.loki.combat.infra.Combatants;

public final class Combat {
	public static void register() {
		Combatants.register();
		TargetFrame.register();
		DamageNumbers.register();
	}

	private Combat() {}
}
