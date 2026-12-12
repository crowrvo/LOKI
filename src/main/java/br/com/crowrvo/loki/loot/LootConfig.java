package br.com.crowrvo.loki.loot;

import br.com.crowrvo.loki.shared.config.Option;
import br.com.crowrvo.loki.shared.config.Range;

import java.util.ArrayList;
import java.util.List;

public class LootConfig {
	@Option(name = "Loot toasts", desc = "RARE DROP, PET DROP, CRAZY RARE DROP and catches pop up at the top of the screen with the item, its rarity color and its price.")
	public boolean enabled = true;

	@Option(name = "Sea creature catches", desc = "Also GOOD, GREAT and OUTSTANDING CATCH while fishing.")
	public boolean catches = true;

	@Option(name = "Garden pest drops", desc = "Also the \"You received 66x ... for killing a Slug\" drops from Garden pests.")
	public boolean pests = false;

	@Option(name = "Minimum value (k coins)", desc = "Only drops worth at least this much (in thousands of coins). Drops without a price always show. 0 shows everything.")
	@Range(min = 0, max = 100000, step = 10)
	public int minValueK = 0;

	@Option(name = "Fanfare from (k coins)", desc = "Drops worth this much or more (or CRAZY RARE and better) play a fanfare instead of the bell.")
	@Range(min = 0, max = 1000000, step = 100)
	public int fanfareK = 1000;

	@Option(name = "Celebrations", desc = "Big drops get a show instead of a toast, and it grows with the drop: CRAZY RARE gets a banner, INSANE thunder and embers, PRAY TO RNGESUS god rays and falling runes, and a drop of a lifetime (dyes, the list below, or worth the value below) blacks out the screen before it explodes.")
	public boolean celebrations = true;

	@Option(name = "Drops of a lifetime", desc = "Item ids that always get the biggest celebration. Every dye (DYE_*) already does.")
	public List<String> lifetime = new ArrayList<>(List.of("OVERFLUX_CAPACITOR", "JUDGEMENT_CORE", "NECRON_HANDLE", "SHARD_OF_THE_SHREDDED", "SCYTHE_BLADE", "DARK_CLAYMORE", "TITANIC_EXP_BOTTLE"));

	@Option(name = "Lifetime from (M coins)", desc = "Any drop worth this much (in millions) is a drop of a lifetime. 0 turns it off.")
	@Range(min = 0, max = 10000, step = 10)
	public int lifetimeM = 100;

	@Option(name = "Other players' dyes", desc = "Hypixel announces dye drops to the whole lobby: show the ones found by other players as a quiet toast.")
	public boolean othersDyes = true;

	@Option(name = "Sound", desc = "Play a sound with each loot toast.")
	public boolean sound = true;
}
