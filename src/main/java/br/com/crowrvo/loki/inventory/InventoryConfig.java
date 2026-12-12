package br.com.crowrvo.loki.inventory;

import br.com.crowrvo.loki.inventory.ui.QuickAccess;
import br.com.crowrvo.loki.shared.config.Option;
import br.com.crowrvo.loki.shared.config.Range;

import java.util.ArrayList;
import java.util.List;

public class InventoryConfig {
	@Option(name = "Norse inventory", desc = "Redraw the inventory (E) in carved wood and antique gold: armor sockets, the paper doll in its well, the crafting grid with a rune arrow.")
	public boolean redesign = true;

	@Option(name = "Chronicle", desc = "Left of the Norse inventory: Booster Cookie, God Potion and effects with their time left, the Lottery buff, forges, bank interest, commissions, the current event, rewards waiting to be claimed and your account at a glance. Timers keep counting with the tab closed.")
	public boolean chronicle = true;

	@Option(name = "Chronicle alerts", desc = "A bell and a notice at the top of the screen when a Chronicle timer ends: Booster Cookie, God Potion, other effects, and forge slots that are ready. Needs the Chronicle.")
	public boolean chronicleAlerts = true;

	@Option(name = "Journal", desc = "A Journal tab beside the Chronicle that writes down, per profile and per day, your notable drops, skill, collection and slayer level ups, rare sea creatures and fairy souls.")
	public boolean journal = true;

	@Option(name = "Equipment", desc = "Beside the paper doll in the Norse inventory: your necklace, cloak, belt and gloves, as last seen in the Equipment or Loadouts menu. Click one to open /equipment.")
	public boolean equipment = true;

	@Option(name = "Supercrafter", desc = "Keeps count of what you own: inventory, sacks (open /sacks once to sync them) and every ender chest page and backpack you open. Recipes show what you have of each ingredient and break enchanted materials down to what is still to farm; pin a craft to follow it on the HUD while you farm.")
	public boolean supercrafter = true;

	@Option(name = "Codex", desc = "Recipe browser beside every container: search all SkyBlock items, R for the hovered item's recipe, U for its uses. Data from the NotEnoughUpdates repo, downloaded once a day (restart to apply).")
	public boolean codex = true;

	@Option(name = "Rarity backgrounds", desc = "Tints every slot of every container with the rarity of its item (common white to mythic pink), read from the item lore. Norse skin: a soft wash with a brighter shelf under the item.")
	public boolean rarityBackground = true;

	@Option(name = "Rarity opacity", desc = "How strong the rarity tint is, in percent.")
	@Range(min = 10, max = 80, step = 5)
	public int rarityOpacity = 35;

	public boolean hideChronicle;

	public boolean hideCodex;

	public List<String> codexFavorites = new ArrayList<>();

	@Option(name = "Quick Access", desc = "Buttons under the Norse inventory that open SkyBlock menus in one click (storage, sacks, fast travel, auction house...). The first ones go under the frame, the rest above it. Empty to hide.")
	public List<QuickAccess.Button> quickAccess = new ArrayList<>(List.of(QuickAccess.Button.STORAGE, QuickAccess.Button.SACKS,
			QuickAccess.Button.FAST_TRAVEL, QuickAccess.Button.AUCTION_HOUSE, QuickAccess.Button.BAZAAR, QuickAccess.Button.PETS,
			QuickAccess.Button.LOADOUTS, QuickAccess.Button.ACCESSORY_BAG, QuickAccess.Button.TRADES, QuickAccess.Button.CRAFTING));
}
