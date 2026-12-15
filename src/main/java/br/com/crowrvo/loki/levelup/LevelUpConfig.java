package br.com.crowrvo.loki.levelup;

import br.com.crowrvo.loki.shared.config.Option;

public class LevelUpConfig {
	@Option(name = "Skill level up cinematic", desc = "A skill level up gets a rune ring, the old level cracking apart and the new one slamming in. Every 10th level and 50+ get the full loot celebration. The chat block leaves the All tab and stays in the System tab as a log.")
	public boolean skills = true;

	@Option(name = "Garden milestone cinematic", desc = "A crop milestone of the Garden gets the same cinematic as a skill level up. Every 10th milestone gets the full loot celebration. The chat block leaves the All tab and stays in the System tab as a log.")
	public boolean garden = true;

	@Option(name = "Bestiary milestone cinematic", desc = "A bestiary milestone gets the same cinematic as a skill level up. Every 10th milestone, which brings extra rewards, gets the full loot celebration. The chat block leaves the All tab and stays in the System tab as a log.")
	public boolean bestiary = true;

	@Option(name = "Skill XP", desc = "The \"+7.8 Mining (435/750)\" of the action bar becomes an XP bar: the skill, a bar filling up, the sum of a streak of gains, XP per hour and time to the next level. Removed from the action bar while on. Move it with /loki hud.")
	public boolean skillXp = true;

	@Option(name = "Collection toasts", desc = "Show collection level ups as a toast. The chat block leaves the All tab and stays in the System tab as a log.")
	public boolean collections = true;

	@Option(name = "Sound", desc = "Play the level up sounds.")
	public boolean sound = true;
}
