package br.com.crowrvo.loki.hud.domain;

import java.util.regex.Pattern;

public final class AbilityNotices {
	private static final Pattern FAILURE = Pattern.compile(
			"This ability is on cooldown for \\d+s\\.|You do not have enough (?:mana|vitality)(?: to do this)?!?|NOT ENOUGH (?:MANA|VITALITY)");
	private static final Pattern SPACES = Pattern.compile("\\s{2,}");

	public static boolean failed(String plain) {
		return FAILURE.matcher(plain.strip()).matches();
	}

	public static boolean failedIn(String actionBar) {
		for (String segment : SPACES.split(actionBar.strip())) if (failed(segment)) return true;
		return false;
	}

	public static String key(String plain) {
		return plain.replaceAll("\\d+", "#");
	}

	private AbilityNotices() {}
}
