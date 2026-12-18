package br.com.crowrvo.loki.hud;

import br.com.crowrvo.loki.hud.domain.HudLayout;
import br.com.crowrvo.loki.shared.config.Option;

public class HudConfig {
	@Option(name = "Enabled", desc = "Status HUD above the hotbar. Off: the vanilla HUD as usual.")
	public boolean enabled = true;

	@Option(name = "Health Bar", desc = "SkyBlock health from the action bar (vanilla hearts elsewhere), absorption in gold.")
	public boolean health = true;

	@Option(name = "Vitality Bar", desc = "SkyBlock vitality, above the health bar, when the action bar shows it.")
	public boolean vitality = true;

	@Option(name = "Rift Time Gauge", desc = "In the Rift, the time left (your real life there) as a gauge above the experience bar (move it with /loki hud), gray while paused.")
	public boolean riftTime = true;

	@Option(name = "Mana Bar", desc = "SkyBlock mana plus overflow (the overflow share tinted cyan). Outside SkyBlock it shows hunger.")
	public boolean mana = true;

	@Option(name = "Defense", desc = "SkyBlock defense next to the health bar (armor points elsewhere).")
	public boolean defense = true;

	@Option(name = "Experience Bar", desc = "Experience bar with the level in a gem.")
	public boolean experience = true;

	@Option(name = "Air Bar", desc = "Breath bar, shown only while underwater.")
	public boolean air = true;

	@Option(name = "Pressure Bar", desc = "Water pressure while diving, next to the air bar; shown only while Hypixel reports it.")
	public boolean pressure = true;

	@Option(name = "Drill Fuel Bar", desc = "Fuel of the drill in hand, next to the air and pressure bars.")
	public boolean drillFuel = true;

	@Option(name = "Watering Can Water Bar", desc = "Water of the watering can in hand, in a drawer chained to the mana like the drill fuel.")
	public boolean water = true;

	@Option(name = "Thermometer", desc = "Cold in the Glacite areas and heat in the Crystal Hollows, on an upright thermometer.")
	public boolean temperature = true;

	@Option(name = "Skinned Hotbar", desc = "The hotbar drawn in the skin's style (items stay vanilla).")
	public boolean hotbar = true;

	@Option(name = "Held Item Name", desc = "Name of the item you switch to, on a nameplate above the bars.")
	public boolean heldItem = true;

	@Option(name = "Ability Alerts", desc = "Ability cooldown and missing-mana messages leave the chat and show briefly above your resource bars. A failed ability also gives back the mana the bars took off ahead of time.")
	public boolean abilityAlerts = true;

	@Option(name = "Character Frame", desc = "Top-left plaque on SkyBlock: location, season date and time, purse and bits.")
	public boolean infoFrame = true;

	@Option(name = "Quest Tracker", desc = "Objective, slayer quest and event lines from the sidebar, on a plaque at the right edge.")
	public boolean tracker = true;

	@Option(name = "Hide Sidebar", desc = "Hide the SkyBlock scoreboard that the frame and tracker replace (other servers keep theirs).")
	public boolean hideSidebar = true;

	@Option(name = "Info Panels", desc = "Tab list info in panels opened by key: Character (C), Journal (J), Social (O).")
	public boolean panels = true;

	@Option(name = "Menu Bar", desc = "MMO style bar along the bottom edge: the hotbar in an ornate housing, info trays on each side and the SkyBlock Menu button. The other menus keep their keys (Controls > LOKI).")
	public boolean menuBar = true;

	@Option(name = "Hide Menu Slot", desc = "On SkyBlock, leaves the ninth hotbar slot (the SkyBlock Menu star) out: the bar's SkyBlock Menu button does the same.")
	public boolean hideMenuSlot = true;

	@Option(name = "Rune Glow", desc = "The medallions' runes glow softly (breathing in and out with Performance > HUD Animations).")
	public boolean runeGlow = true;

	@Option(name = "Numbers", desc = "Current / max values on the bars.")
	public boolean numbers = true;

	@Option(name = "Hide Vanilla Bars", desc = "Hide the vanilla hearts, hunger, armor, air and XP bar that these replace.")
	public boolean hideVanilla = true;

	@Option(name = "Clean Action Bar", desc = "Take health, defense and mana out of the action bar; anything else there still shows.")
	public boolean cleanActionBar = true;

	@Option(name = "Area Toast", desc = "When you walk into another place, its name leaves the action bar and shows as a toast at the top instead.")
	public boolean areaToast = true;

	@Option(name = "Tab Widget Hints", desc = "Once per session, a chat note with a clickable /widgets when a tab widget LOKI reads is turned off (Cookie Buff, Commissions, Powders, Pests, Visitors).")
	public boolean tabHints = true;

	@Option(name = "NPC Dialogue", desc = "When an NPC talks to you, the line also shows as an RPG dialogue box: the NPC's portrait (or face), name and words typed out. It never holds you: walking away from the NPC or opening a menu closes it. Move it with /loki hud.")
	public boolean npcDialogue = true;

	public HudLayout layout = new HudLayout();
	public String preset = "default";

	public int layoutVersion;
}
