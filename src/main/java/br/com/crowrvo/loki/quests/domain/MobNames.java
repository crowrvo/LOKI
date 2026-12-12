package br.com.crowrvo.loki.quests.domain;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class MobNames {
	public static final int MAX = 2_000;

	private final TreeMap<String, String> names = new TreeMap<>();

	public boolean add(String raw) {
		String name = clean(raw);
		if (name == null || names.size() >= MAX) return false;
		return names.putIfAbsent(name.toLowerCase(Locale.ROOT), name) == null;
	}

	public boolean contains(String name) {
		return name != null && names.containsKey(name.strip().toLowerCase(Locale.ROOT));
	}

	public List<String> all() {
		return List.copyOf(names.values());
	}

	public List<String> matching(String query, int limit) {
		String q = query.strip().toLowerCase(Locale.ROOT);
		return Stream.concat(names.entrySet().stream().filter(e -> e.getKey().startsWith(q)),
						names.entrySet().stream().filter(e -> !e.getKey().startsWith(q) && e.getKey().contains(q)))
				.map(e -> e.getValue()).limit(limit).toList();
	}

	public static String clean(String raw) {
		if (raw == null) return null;
		List<String> words = new ArrayList<>(Arrays.asList(raw.strip().split(" +")));
		while (!words.isEmpty() && words.getFirst().length() < 2) words.removeFirst();
		while (!words.isEmpty() && words.getLast().length() < 2) words.removeLast();
		String name = words.stream().collect(Collectors.joining(" "));
		return name.length() >= 3 && name.length() <= 32 && name.matches("\\p{Lu}[\\p{L}' -]*") ? name : null;
	}
}
