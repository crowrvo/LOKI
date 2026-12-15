package br.com.crowrvo.loki.quests;

import br.com.crowrvo.loki.shared.config.Option;
import br.com.crowrvo.loki.shared.config.Range;

public class QuestsConfig {
	@Option(name = "Island chapters", desc = "Shows the open chapter of an island (Golemforge...) in the Quests tracker: progress and the next tasks. It learns the tasks when you open the chapter menu and ticks them from the TASK COMPLETE messages.")
	public boolean chapters = true;

	@Option(name = "Tasks shown", desc = "How many unfinished tasks of a chapter the tracker lists.")
	@Range(min = 1, max = 10)
	public int maxTasks = 3;

	@Option(name = "Show everywhere", desc = "Keep unfinished chapters in the tracker on every island, not only on their own.")
	public boolean everywhere = false;

	@Option(name = "Task animation", desc = "Plays a short scene when a chapter task is completed (TASK COMPLETE): a seal stamped with a check, the task and its rewards. CHAPTER COMPLETE gets a bigger one with rays and a fanfare. The chat block leaves the All tab and stays in the System tab as a log.")
	public boolean taskCinematic = true;

	@Option(name = "My quests", desc = "Your own objectives in the Quests tracker, kept per profile: /loki quest opens the quest log to create and manage them (or /loki quest add <text>, list, done <n>, remove <n>, clear). Start with an amount and an item name (/loki quest add 160 Enchanted Diamond) and it counts what you own everywhere, like the Supercrafter; '500 Zombie kills' counts the mobs you hit that die, 'Zombie bestiary' follows the bestiary family.")
	public boolean goals = true;
}
