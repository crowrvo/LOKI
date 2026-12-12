package br.com.crowrvo.loki.loot.domain;

import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class LootDrops {
	public enum Kind {
		PEST("Pest drop", 0), CATCH("Catch", 1), RARE("RARE DROP!", 1), PET("PET DROP!", 2), VERY_RARE("VERY RARE DROP!", 2),
		CRAZY_RARE("CRAZY RARE DROP!", 3), INSANE("INSANE DROP!", 4), PRAY("PRAY TO RNGESUS DROP!", 4), DYE("DYE!", 5);

		public final String label;
		public final int weight;

		Kind(String label, int weight) {
			this.label = label;
			this.weight = weight;
		}
	}

	public record Drop(Kind kind, String header, String name, char color, int count, int magicFind, String finder) {}

	public enum Tier {TOAST, NOTABLE, CRAZY, INSANE, RNGESUS, LIFETIME}

	private static final List<String> HEADERS = List.of("PRAY TO RNGESUS DROP!", "CRAZY RARE DROP!", "VERY RARE DROP!", "INSANE DROP!",
			"RARE DROP!", "PET DROP!", "RARE REWARD!", "OUTSTANDING CATCH!", "GREAT CATCH!", "GOOD CATCH!");
	private static final Pattern MAGIC_FIND = Pattern.compile("\\(\\+(\\d+)% ✯ Magic Find\\)");
	private static final Pattern PEST = Pattern.compile("^You received (\\d+)x (.+?) for killing an? .+!$");
	private static final Pattern COUNT_BEFORE = Pattern.compile("^(\\d+)x (.+)$"), COUNT_AFTER = Pattern.compile("^(.+?) ?\\(?x(\\d+)\\)?$");

	private static final Pattern DYE = Pattern.compile("^(?:[A-Z][A-Z' ]*!+ )?(?:\\[[^\\]]+] )?(\\w{1,16}) (?:has )?(?:found|dropped|obtained|got) (?:an? |the )?(.+? Dye)(?: #[\\d,]+)?[.!]?$");

	public static Tier tier(Drop drop, String id, double value, Set<String> lifetime, double lifetimeValue, double fanfareValue) {
		if (drop.kind() == Kind.DYE || id != null && (id.startsWith("DYE_") || lifetime.contains(id)) || lifetimeValue > 0 && value >= lifetimeValue)
			return Tier.LIFETIME;
		return switch (drop.kind()) {
			case PRAY -> Tier.RNGESUS;
			case INSANE -> Tier.INSANE;
			case CRAZY_RARE -> Tier.CRAZY;
			default -> fanfareValue > 0 && value >= fanfareValue ? Tier.CRAZY
					: drop.kind() == Kind.VERY_RARE || drop.kind() == Kind.PET ? Tier.NOTABLE : Tier.TOAST;
		};
	}

	public static Drop parse(String legacy) {
		String plain = strip(legacy).strip();
		Matcher dye = DYE.matcher(plain);
		if (dye.find()) {
			String name = dye.group(2);
			return new Drop(Kind.DYE, Kind.DYE.label, name, color(legacy, legacy.indexOf(name.split(" ")[0])), 1, -1, dye.group(1));
		}
		Matcher pest = PEST.matcher(plain);
		if (pest.find()) return new Drop(Kind.PEST, Kind.PEST.label, pest.group(2), color(legacy, legacy.indexOf(pest.group(2).split(" ")[0])), Integer.parseInt(pest.group(1)), -1, null);
		for (String header : HEADERS) {
			if (!plain.startsWith(header)) continue;
			int at = legacy.indexOf(header.substring(header.lastIndexOf(' ') + 1));
			String rest = at < 0 ? "" : legacy.substring(at + header.length() - header.lastIndexOf(' ') - 1);
			String text = strip(rest).strip();
			Matcher mf = MAGIC_FIND.matcher(text);
			int magicFind = mf.find() ? Integer.parseInt(mf.group(1)) : -1;
			text = MAGIC_FIND.matcher(text).replaceAll("").strip();
			if (text.startsWith("You found ")) text = text.replaceFirst("^You found (an? )?", "");
			text = text.replaceAll("\\s*\\(\\+?[\\d.,]+\\)$", "").replaceAll("[.!]$", "").strip();
			if (text.startsWith("(") && text.endsWith(")")) text = text.substring(1, text.length() - 1).strip();
			int count = 1;
			Matcher before = COUNT_BEFORE.matcher(text), after = COUNT_AFTER.matcher(text);
			if (before.find()) {
				count = Integer.parseInt(before.group(1));
				text = before.group(2);
			} else if (after.find()) {
				count = Integer.parseInt(after.group(2));
				text = after.group(1);
			}
			if (text.isEmpty()) return null;
			return new Drop(kind(header), header, text, color(rest, rest.indexOf(text.split(" ")[0])), count, magicFind, null);
		}
		return null;
	}

	private static Kind kind(String header) {
		return switch (header) {
			case "PRAY TO RNGESUS DROP!" -> Kind.PRAY;
			case "CRAZY RARE DROP!" -> Kind.CRAZY_RARE;
			case "VERY RARE DROP!" -> Kind.VERY_RARE;
			case "INSANE DROP!" -> Kind.INSANE;
			case "PET DROP!" -> Kind.PET;
			case "OUTSTANDING CATCH!", "GREAT CATCH!", "GOOD CATCH!" -> Kind.CATCH;
			default -> Kind.RARE;
		};
	}

	static char color(String legacy, int upTo) {
		char color = 'f';
		for (int i = 0; i + 1 < legacy.length() && (upTo < 0 || i < upTo); i++) {
			if (legacy.charAt(i) != '§') continue;
			char c = Character.toLowerCase(legacy.charAt(i + 1));
			if ("0123456789abcdef".indexOf(c) >= 0) color = c;
		}
		return color;
	}

	public static String strip(String legacy) {
		return legacy.replaceAll("§x(§[0-9a-fA-F]){6}", "").replaceAll("§.", "");
	}

	private LootDrops() {}
}
