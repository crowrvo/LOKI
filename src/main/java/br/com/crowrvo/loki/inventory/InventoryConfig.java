package br.com.crowrvo.loki.inventory;

import br.com.crowrvo.loki.inventory.ui.QuickAccess;
import br.com.crowrvo.loki.shared.config.Option;
import br.com.crowrvo.loki.shared.config.Range;

import java.util.ArrayList;
import java.util.List;

public class InventoryConfig {
	@Option(name = "Trim inventory", desc = "The inventory (E) drops the off-hand slot, the recipe book and the potion effects, making room for the Chronicle and the Codex.")
	public boolean redesign = true;

	@Option(name = "Equipment", desc = "Your necklace, cloak, belt and gloves beside the player in the inventory (read from /equipment and loadouts). Click one to open /equipment.")
	public boolean equipment = true;

	@Option(name = "Chronicle", desc = "Left of the inventory: Booster Cookie, God Potion and effects with their time left, the Lottery buff, forges, bank interest, commissions, the current event, rewards waiting to be claimed and your account at a glance. Timers keep counting with the tab closed.")
	public boolean chronicle = true;

	@Option(name = "Chronicle alerts", desc = "A bell and a notice at the top of the screen when a Chronicle timer ends: Booster Cookie, God Potion, other effects, and forge slots that are ready. Needs the Chronicle.")
	public boolean chronicleAlerts = true;

	@Option(name = "Journal", desc = "A Journal tab beside the Chronicle that writes down, per profile and per day, your notable drops, skill, collection and slayer level ups, rare sea creatures and fairy souls.")
	public boolean journal = true;

	@Option(name = "Supercrafter", desc = "Keeps count of what you own: inventory, sacks (open /sacks once to sync them) and every ender chest page and backpack you open. Recipes show what you have of each ingredient and break enchanted materials down to what is still to farm; pin a craft to follow it on the HUD while you farm.")
	public boolean supercrafter = true;

	@Option(name = "Codex", desc = "Recipe browser beside every container: search all SkyBlock items, R for the hovered item's recipe, U for its uses. Data from the NotEnoughUpdates repo, downloaded once a day (restart to apply).")
	public boolean codex = true;

	@Option(name = "Codex opacity", desc = "How opaque the Codex and Chronicle panel backgrounds are, in percent. Lower to see the world behind them.")
	@Range(min = 0, max = 100, step = 5)
	public int codexOpacity = 100;

	@Option(name = "Rarity corners", desc = "Corner brackets on every slot, colored by the item's rarity (common white to mythic pink), read from the item lore.")
	public boolean rarityBackground = true;

	public boolean hideChronicle;

	public boolean hideCodex;

	public List<String> codexFavorites = new ArrayList<>();

	@Option(name = "Quick Access", desc = "Buttons around the inventory that open SkyBlock menus in one click (storage, sacks, fast travel, auction house...). Each one picks its side. Empty to hide.")
	public List<QuickButton> quickButtons = new ArrayList<>(List.of(
			QuickButton.of(QuickAccess.Button.PETS, QuickButton.Side.ABOVE), QuickButton.of(QuickAccess.Button.STATS, QuickButton.Side.ABOVE),
			QuickButton.of(QuickAccess.Button.LOADOUTS, QuickButton.Side.ABOVE), QuickButton.of(QuickAccess.Button.STORAGE, QuickButton.Side.ABOVE),
			QuickButton.of(QuickAccess.Button.SACKS, QuickButton.Side.ABOVE),
			QuickButton.of(QuickAccess.Button.FAST_TRAVEL, QuickButton.Side.BELOW), QuickButton.of(QuickAccess.Button.AUCTION_HOUSE, QuickButton.Side.BELOW),
			QuickButton.of(QuickAccess.Button.BAZAAR, QuickButton.Side.BELOW), QuickButton.of(QuickAccess.Button.ACCESSORY_BAG, QuickButton.Side.BELOW),
			QuickButton.of(QuickAccess.Button.WARDROBE, QuickButton.Side.BELOW)));
}
