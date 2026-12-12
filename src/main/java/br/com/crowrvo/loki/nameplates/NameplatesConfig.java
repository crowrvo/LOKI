package br.com.crowrvo.loki.nameplates;

import br.com.crowrvo.loki.shared.config.Option;
import br.com.crowrvo.loki.shared.config.Range;

public class NameplatesConfig {
	@Option(name = "Mob nameplates", desc = "Replaces the \"[Lv14] Skeleton 707/707❤\" tags above SkyBlock mobs with a plaque: level, name in its color and a health bar.")
	public boolean enabled = true;

	@Option(name = "Range (blocks)", desc = "Plaques farther than this are not drawn (the vanilla tag stays hidden).")
	@Range(min = 8, max = 64)
	public int range = 24;

	@Option(name = "Most plaques", desc = "Only the nearest mobs get a plaque; the rest keep no tag. Lower it where mobs crowd (slayer, dungeons) if the game stutters.")
	@Range(min = 5, max = 60)
	public int maxPlates = 20;

	@Option(name = "Health numbers", desc = "Write the health under the bar on nearby mobs.")
	public boolean numbers = true;
}
