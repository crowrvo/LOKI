package br.com.crowrvo.loki.shared.skyblock.domain;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public final class TextSearch {
	public static String[] words(String query) {
		String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
		return q.isEmpty() ? new String[0] : q.split("\\s+");
	}

	public static boolean matches(String[] words, String name, List<String> lore) {
		if (words.length == 0) return true;
		return matches(words, TabWidgets.strip(name) + "\n" + String.join("\n", lore.stream().map(TabWidgets::strip).toList()));
	}

	public static boolean matches(String[] words, String text) {
		if (words.length == 0) return true;
		String t = TabWidgets.strip(text).toLowerCase(Locale.ROOT);
		return Arrays.stream(words).allMatch(t::contains);
	}

	private TextSearch() {}
}
