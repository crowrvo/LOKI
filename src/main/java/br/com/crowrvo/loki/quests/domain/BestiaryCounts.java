package br.com.crowrvo.loki.quests.domain;

import br.com.crowrvo.loki.shared.skyblock.domain.MenuSlot;
import br.com.crowrvo.loki.viewer.domain.Bestiary;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class BestiaryCounts {
	private static final Pattern TAB = Pattern.compile("^(.+?) (?:\\d+|[IVXLCDM]+): (MAX|[\\d,.]+[kKmMbB]?)(?:/[\\d,.]+[kKmMbB]?)?$");
	private static final Pattern KILLS = Pattern.compile("^Kills: ([\\d,]+)$");
	private static final Pattern TIER = Pattern.compile(" (?:\\d+|[IVXLCDM]+)$");

	private final Map<String, Long> kills = new HashMap<>();

	public long get(String family) {
		return family == null ? 0 : kills.getOrDefault(key(family), 0L);
	}

	public boolean put(String family, long count) {
		if (family == null || family.isBlank() || count <= get(family)) return false;
		kills.put(key(family), count);
		return true;
	}

	public boolean tab(List<String> lines, Function<String, Long> maxOf) {
		boolean changed = false;
		for (String line : lines) {
			Matcher m = TAB.matcher(line.replaceAll("§.", "").strip());
			if (!m.matches()) continue;
			Long count = m.group(2).equals("MAX") ? maxOf.apply(m.group(1)) : CollectionCounts.atLeast(m.group(2));
			if (count != null) changed |= put(m.group(1), count);
		}
		return changed;
	}

	public boolean read(List<MenuSlot> slots) {
		boolean changed = false;
		for (MenuSlot s : slots) {
			Long n = kills(s.lore());
			if (n != null) changed |= put(TIER.matcher(s.name().replaceAll("§.", "").strip()).replaceFirst(""), n);
		}
		return changed;
	}

	public boolean merge(List<Bestiary.Island> islands, Map<String, Long> api) {
		boolean changed = false;
		for (Bestiary.Island island : islands)
			for (Bestiary.Row row : Bestiary.rows(island, api)) changed |= put(row.family().name(), row.kills());
		return changed;
	}

	public static Bestiary.Family family(List<Bestiary.Island> islands, String name) {
		for (Bestiary.Island island : islands)
			for (Bestiary.Family f : island.families()) if (f.name().equalsIgnoreCase(name.strip())) return f;
		for (Bestiary.Island island : islands)
			for (Bestiary.Family f : island.families()) if (Goals.sameMob(name, f.name()) && Goals.sameMob(f.name(), name)) return f;
		return null;
	}

	public static long[] tiers(Bestiary.Family f) {
		return Arrays.copyOf(f.tiers(), f.maxTier());
	}

	static Long kills(List<String> lore) {
		for (String line : lore) {
			Matcher m = KILLS.matcher(line.replaceAll("§.", "").strip());
			if (m.matches()) return Long.parseLong(m.group(1).replace(",", ""));
		}
		return null;
	}

	private static String key(String family) {
		return family.strip().toLowerCase(Locale.ROOT);
	}
}
