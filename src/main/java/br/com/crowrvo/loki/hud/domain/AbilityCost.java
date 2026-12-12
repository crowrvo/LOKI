package br.com.crowrvo.loki.hud.domain;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record AbilityCost(int mana, int vitality) {
	public static final AbilityCost NONE = new AbilityCost(0, 0);

	private static final Pattern ABILITY = Pattern.compile("Ability: .*?\\b((?:SNEAK )?(?:RIGHT|LEFT) CLICK)\\s*$");
	private static final Pattern COST = Pattern.compile("^(Mana|Vitality) Cost: ([\\d,]+)");

	public static AbilityCost of(List<String> lore, boolean rightClick, boolean sneaking) {
		String click = rightClick ? "RIGHT CLICK" : "LEFT CLICK";
		AbilityCost plain = null, sneak = null;
		String current = null;
		int mana = 0, vitality = 0;
		for (String line : lore) {
			Matcher a = ABILITY.matcher(line);
			if (a.find()) {
				if (current != null) {
					if (current.equals(click)) plain = new AbilityCost(mana, vitality);
					if (current.equals("SNEAK " + click)) sneak = new AbilityCost(mana, vitality);
				}
				current = a.group(1);
				mana = vitality = 0;
				continue;
			}
			Matcher c = COST.matcher(line.trim());
			if (current != null && c.find()) {
				int value = Integer.parseInt(c.group(2).replace(",", ""));
				if (c.group(1).equals("Mana")) mana = value;
				else vitality = value;
			}
		}
		if (current != null) {
			if (current.equals(click)) plain = new AbilityCost(mana, vitality);
			if (current.equals("SNEAK " + click)) sneak = new AbilityCost(mana, vitality);
		}
		if (sneaking && sneak != null) return sneak;
		return plain != null ? plain : NONE;
	}
}
