package br.com.crowrvo.loki.heart.domain;

import br.com.crowrvo.loki.heart.domain.HeartPage.Perk;
import br.com.crowrvo.loki.heart.domain.HeartPage.State;

import java.util.Map;

public final class HeartNodes {
	public record Art(String name, int w, int h) {}

	static final Map<String, int[]> SIZES = Map.ofEntries(
			Map.entry("forest_seed", new int[] {24, 24}), Map.entry("forest_leaf", new int[] {24, 24}),
			Map.entry("forest_apple", new int[] {24, 24}), Map.entry("forest_withered", new int[] {24, 24}),
			Map.entry("forest_rune_locked", new int[] {25, 26}), Map.entry("forest_rune", new int[] {25, 25}),
			Map.entry("forest_rune_selected", new int[] {25, 25}), Map.entry("forest_core_locked", new int[] {27, 27}),
			Map.entry("forest_core", new int[] {27, 28}), Map.entry("forest_stone", new int[] {21, 21}),
			Map.entry("forest_stone_locked", new int[] {21, 21}), Map.entry("forest_raven", new int[] {26, 27}),
			Map.entry("forest_squirrel", new int[] {25, 26}),
			Map.entry("mountain_ore", new int[] {24, 22}), Map.entry("mountain_mithril", new int[] {24, 22}),
			Map.entry("mountain_gemstone", new int[] {24, 22}), Map.entry("mountain_glacite", new int[] {24, 22}),
			Map.entry("mountain_token", new int[] {24, 22}), Map.entry("mountain_maxed", new int[] {24, 22}),
			Map.entry("mountain_cracked", new int[] {24, 22}), Map.entry("mountain_rune_locked", new int[] {26, 26}),
			Map.entry("mountain_rune", new int[] {26, 24}), Map.entry("mountain_rune_selected", new int[] {26, 24}),
			Map.entry("mountain_core_locked", new int[] {26, 24}), Map.entry("mountain_core", new int[] {26, 24}),
			Map.entry("mountain_stone", new int[] {24, 22}), Map.entry("mountain_stone_locked", new int[] {24, 22}),
			Map.entry("mountain_lantern", new int[] {22, 24}), Map.entry("mountain_pickaxes", new int[] {28, 22}));

	private HeartNodes() {}

	public static Art of(HeartKind kind, Perk p) {
		boolean forest = kind == HeartKind.FOREST, locked = p.state() == State.LOCKED;
		String piece;
		if (p.core()) piece = locked ? "core_locked" : "core";
		else if (p.ability()) piece = locked ? "rune_locked" : p.selected() ? "rune_selected" : "rune";
		else if (p.disabled()) piece = forest ? "withered" : "cracked";
		else if (forest) piece = switch (p.state()) {
			case LOCKED -> "seed";
			case UPGRADABLE -> "leaf";
			case MAXED -> "apple";
		};
		else piece = switch (p.state()) {
			case LOCKED -> "ore";
			case MAXED -> "maxed";
			case UPGRADABLE -> switch (p.costColor()) {
				case 'd' -> "gemstone";
				case 'b' -> "glacite";
				case '5' -> "token";
				default -> "mithril";
			};
		};
		return art(kind, piece);
	}

	public static double scale(HeartLayout l) {
		return Math.min(1, (l.radius() * 2 + 2) / 24.0);
	}

	public static Art tierStone(HeartKind kind, boolean unlocked) {
		return art(kind, unlocked ? "stone" : "stone_locked");
	}

	public static Art[] ornaments(HeartKind kind) {
		return kind == HeartKind.FOREST
				? new Art[] {art(kind, "raven"), art(kind, "squirrel")}
				: new Art[] {art(kind, "lantern"), art(kind, "pickaxes")};
	}

	private static Art art(HeartKind kind, String piece) {
		String name = (kind == HeartKind.FOREST ? "forest_" : "mountain_") + piece;
		int[] size = SIZES.get(name);
		return new Art(name, size[0], size[1]);
	}
}
