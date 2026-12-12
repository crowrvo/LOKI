package br.com.crowrvo.loki.combat;

import br.com.crowrvo.loki.shared.config.Option;
import br.com.crowrvo.loki.shared.config.Range;

public class CombatConfig {
	@Option(name = "Target frame", desc = "A frame at the top of the screen (move it with /loki hud) for the mob you hit or aim at: level, name in its color and health, read from its own Hypixel tag. Stays a few seconds after the last hit.")
	public boolean targetFrame = true;

	@Option(name = "Damage numbers", desc = "Redraws the damage that pops out of mobs: rune font, rising and fading, crits bigger in gold. Only what you could see anyway: hits behind blocks are not drawn.")
	public boolean damageNumbers = true;

	@Option(name = "Short numbers", desc = "Write big damage as 12.3k and 1.5M.")
	public boolean shortNumbers = true;

	@Option(name = "Most numbers", desc = "How many damage numbers can be on screen at once; the oldest go first.")
	@Range(min = 5, max = 60)
	public int maxNumbers = 25;
}
