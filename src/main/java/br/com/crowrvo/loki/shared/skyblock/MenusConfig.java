package br.com.crowrvo.loki.shared.skyblock;

import br.com.crowrvo.loki.shared.config.Option;
import br.com.crowrvo.loki.shared.config.Retired;

public class MenusConfig {
	public enum SkyBlockMenu {FULL, MINIMAL, OFF}

	@Option(name = "SkyBlock Menu", desc = "The SkyBlock Menu as a Norse great hall: every button is something in the hall, with its progress, timers and pet shown at a glance. Minimal: a small board of icons where the chest was. Off: the Hypixel menu. Full falls back to Minimal on small screens.")
	public SkyBlockMenu skyblockMenu = SkyBlockMenu.FULL;

	@Option(name = "Escape Opens SkyBlock Menu", desc = "On SkyBlock, Escape opens the SkyBlock Menu with the game's own options at the bottom (Options, Game Menu, Disconnect). Shift+Escape, or Escape again while the menu is still coming, opens the Minecraft pause menu.")
	public boolean escapeMenu = true;

	@Option(name = "Profiles", desc = "Profile Management as a character select: a card per profile with gear, skills and progress, local nicknames and crests, and a hold-to-confirm delete.")
	public boolean profiles = true;

	@Option(name = "Profile Viewer", desc = "/pv <player> and \"View profile\" in the chat menu open LOKI's own viewer: skills, dungeons, slayers, gear and every profile, read through the LOKI server (no login, cached). Off: /pv goes to the server and the chat menu runs Chat > Menu > Profile Command.")
	public boolean viewer = true;

	@Option(name = "Heart of the Mountain / Forest", desc = "Draw the whole perk tree at once (Nidavellir, the forge in the mountain; Yggdrasil, the world tree). Tiers you have scrolled past stay visible; only the open page can be clicked.")
	public boolean heart = true;

	@Option(name = "Wardrobe / Equipment Sets", desc = "The wardrobe and the equipment sets as a rack of outfits: each set in a column with its pieces, the worn one framed in gold; click a set to wear or take it off. Tab switches to the Hypixel menu to move pieces in or out.")
	public boolean wardrobe = true;

	@Option(name = "Loadouts", desc = "Loadouts as a character sheet: what you wear on the left (armor, equipment, pet, trees, power stone, tuning) and a card per loadout with its armor and pet. Tab switches to the Hypixel menu.")
	public boolean loadouts = true;

	public enum Shops {GOLEMFORGE, ALL, OFF}

	@Option(name = "NPC Shops", desc = "NPC shops as a Norse merchant's stall: the shopkeeper's portrait, a card per offer with what it costs and whether you can afford it (purse, inventory, sacks), stock left, your pack to sell from and the buyback chest. Clicks go to the shop's own slots; Tab switches to the Hypixel menu. Golemforge: only the shops on Golemforge for now.")
	public Shops shops = Shops.GOLEMFORGE;

	@Option(name = "Sacks", desc = "The Sack of Sacks and every sack as a storeroom: sacks grouped by skill with what each holds, its worth and its most valuable items (learned when you open it); inside a sack, a tile per item with amount, capacity bar and worth, sorted by amount, value or name, empty ones hidden on demand. Click picks up, right-click a stack; Tab switches to the Hypixel menu.")
	public boolean sacks = true;

	@Option(name = "Storage", desc = "The Storage menu, the ender chest and every backpack as one board: every page you have opened is shown at once (remembered per profile), the open one framed in gold and usable like the Hypixel menu, with your pack below. Click another page to open it (one command per click); the search dims everything that does not match, on every page. Tab switches to the Hypixel menu.")
	public boolean storage = true;

	@Option(name = "Keep Cursor Between Menus", desc = "When a menu closes and the next one opens right after (clicking through Hypixel menus), the cursor stays where it was instead of jumping to the middle of the screen.")
	public boolean keepCursor = true;

	public enum Skin {
		SAGA, PLAIN, VANILLA,
		@Retired NORSE
	}

	@Option(name = "Skin", desc = "Saga: drawn like LOKI's announcements: dark bands with old-gold lines, gems at the corners and rune-carved titles, no artwork needed. Plain: every feature stays, drawn as flat boxes with the Minecraft font; icons stay, the Great Hall uses the Minimal board and the Heart tree drops its painted backdrop. Vanilla: like Plain, but with Minecraft's own buttons, text fields, slots, hotbar and tooltip boxes.")
	public Skin skin = Skin.SAGA;

	@Option(name = "Norse Font", desc = "Rune-carved letters in everything LOKI draws: HUD, bottom bar, panels, menus, the Codex and this screen. Off: the Minecraft font. Item tooltips and the chat messages keep the Minecraft font.")
	public boolean norseFont = true;

	@Option(name = "Title Screen", desc = "The title screen becomes the Great Hall at night: fires burning, stars in the window, the LOKI emblem and carved buttons. Needs the Norse artwork, retired until the new art is ready.")
	public boolean titleScreen = true;
}
