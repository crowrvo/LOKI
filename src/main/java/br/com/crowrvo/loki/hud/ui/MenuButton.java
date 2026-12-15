package br.com.crowrvo.loki.hud.ui;

import com.mojang.blaze3d.platform.InputConstants;
import br.com.crowrvo.loki.shared.skyblock.domain.Islands;

import java.util.List;
import java.util.Set;

public enum MenuButton {
	CHARACTER(InputConstants.KEY_C, InfoHud.Panel.CHARACTER),
	JOURNAL(InputConstants.KEY_J, InfoHud.Panel.JOURNAL),
	SOCIAL(InputConstants.KEY_O, InfoHud.Panel.SOCIAL),
	SKYBLOCK_MENU(InputConstants.UNKNOWN.getValue(), "sbmenu"),
	HEART(InputConstants.KEY_K,
			new Variant("heart_of_the_mountain", "hotm", Islands.MINING),
			new Variant("heart_of_the_forest", "hotf", Islands.FORAGING)),
	SKILLS(InputConstants.KEY_U, "skills"),
	COLLECTIONS(InputConstants.KEY_Y, "collection"),
	PETS(InputConstants.KEY_H, "pets"),
	STORAGE(InputConstants.KEY_B, "storage"),
	WARDROBE(InputConstants.UNKNOWN.getValue(), "wardrobe"),
	EQUIPMENT(InputConstants.UNKNOWN.getValue(), "equipment"),
	CALENDAR(InputConstants.UNKNOWN.getValue(), "calendar"),
	BAZAAR(InputConstants.UNKNOWN.getValue(), "bz"),
	AUCTION_HOUSE(InputConstants.UNKNOWN.getValue(), "ah"),
	FAST_TRAVEL(InputConstants.UNKNOWN.getValue(), "warp"),
	ACCESSORY_BAG(InputConstants.UNKNOWN.getValue(), "accessories"),
	TRADES(InputConstants.UNKNOWN.getValue(), "trades"),
	QUIVER(InputConstants.UNKNOWN.getValue(), "quiver"),
	SETTINGS(InputConstants.UNKNOWN.getValue(), "settings"),
	GARDEN(InputConstants.UNKNOWN.getValue(), new Variant("garden", "desk", Islands.GARDEN));

	public record Variant(String icon, String command, Set<String> areas) {
		boolean matches(String area) {
			return areas.isEmpty() || Islands.in(areas, area);
		}
	}

	final int defaultKey;
	final InfoHud.Panel panel;
	final List<Variant> variants;

	MenuButton(int defaultKey, InfoHud.Panel panel) {
		this.defaultKey = defaultKey;
		this.panel = panel;
		this.variants = List.of(new Variant(name().toLowerCase(), null, Set.of()));
	}

	MenuButton(int defaultKey, String command) {
		this.defaultKey = defaultKey;
		this.panel = null;
		this.variants = List.of(new Variant(name().toLowerCase(), command, Set.of()));
	}

	MenuButton(int defaultKey, Variant... variants) {
		this.defaultKey = defaultKey;
		this.panel = null;
		this.variants = List.of(variants);
	}

	public Variant in(String area) {
		for (Variant v : variants) {
			if (v.matches(area)) return v;
		}
		return null;
	}
}
