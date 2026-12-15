package br.com.crowrvo.loki.dungeon;

import br.com.crowrvo.loki.hud.domain.HudElement;
import br.com.crowrvo.loki.shared.config.Option;

import java.util.ArrayList;
import java.util.List;

public class DungeonConfig {
	@Option(name = "Dungeon Focus", desc = "Inside a dungeon, LOKI clears the screen: only the pieces below stay, everything else (bottom bar, trackers, panels, nameplates...) hides until you leave. Off: everything shows as anywhere else.")
	public boolean focus = true;

	@Option(name = "Kept in Dungeons", desc = "HUD pieces that stay on screen inside a dungeon.")
	public List<HudElement> keep = new ArrayList<>(List.of(HudElement.HEALTH, HudElement.DEFENSE, HudElement.PARTY, HudElement.DUNGEON_MAP));

	@Option(name = "Menu Bar in Dungeons", desc = "Keep the bottom bar (trays and SkyBlock Menu button) inside dungeons. Off: the hotbar alone.")
	public boolean menuBar = false;

	@Option(name = "Nameplates & Damage in Dungeons", desc = "Keep mob nameplates and damage numbers inside dungeons. Off: the game's own tags show.")
	public boolean world = false;

	@Option(name = "Dungeon Map", desc = "The dungeon map as a HUD piece, read from the map item in your hotbar (no world scanning): rooms recolored by type, doors, ✔/✖/? marks, you and your team as arrows, and time, secrets and crypts below. Move it with /loki hud.")
	public boolean map = true;
}
