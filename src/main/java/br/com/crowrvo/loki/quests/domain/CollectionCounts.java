package br.com.crowrvo.loki.quests.domain;

import br.com.crowrvo.loki.shared.skyblock.domain.MenuSlot;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class CollectionCounts {
	private static final Pattern TOTAL = Pattern.compile("^Total [Cc]ollected: ([\\d,]+)");
	private static final Pattern TIER = Pattern.compile(" [IVXLCDM]+$");
	private static final Pattern TAB = Pattern.compile("^(.+?) [IVXLCDM]+: (MAX|[\\d,.]+[kKmMbB]?)(?:/[\\d,.]+[kKmMbB]?)?$");

	private final Map<String, Long> counts = new HashMap<>();

	public long get(String id) {
		return counts.getOrDefault(id, 0L);
	}

	public boolean put(String id, long count) {
		if (id == null || count <= get(id)) return false;
		counts.put(id, count);
		return true;
	}

	public boolean read(List<MenuSlot> slots, Function<String, String> idByName) {
		boolean changed = false;
		for (MenuSlot s : slots) {
			Long total = total(s.lore());
			if (total == null) continue;
			String name = TIER.matcher(s.name().replaceAll("§.", "").strip()).replaceFirst("");
			changed |= put(idByName.apply(name), total);
		}
		return changed;
	}

	public boolean merge(Map<String, Long> api) {
		boolean changed = false;
		for (var e : api.entrySet()) changed |= put(e.getKey().replace(':', '-'), e.getValue());
		return changed;
	}

	public boolean tab(List<String> lines, Function<String, String> idByName, Function<String, Long> maxOf) {
		boolean changed = false;
		for (String line : lines) {
			Matcher m = TAB.matcher(line.replaceAll("§.", "").strip());
			if (!m.matches()) continue;
			String id = idByName.apply(m.group(1));
			if (id == null) continue;
			Long count = m.group(2).equals("MAX") ? maxOf.apply(id) : atLeast(m.group(2));
			if (count != null) changed |= put(id, count);
		}
		return changed;
	}

	static Long atLeast(String shown) {
		String t = shown.replace(",", "");
		char unit = Character.toLowerCase(t.charAt(t.length() - 1));
		long mult = unit == 'k' ? 1_000 : unit == 'm' ? 1_000_000 : unit == 'b' ? 1_000_000_000 : 1;
		if (mult > 1) t = t.substring(0, t.length() - 1);
		try {
			if (mult == 1) return Long.parseLong(t);
			int dot = t.indexOf('.');
			double half = 0.5 * Math.pow(10, -(dot < 0 ? 0 : t.length() - dot - 1));
			return (long) Math.ceil((Double.parseDouble(t) - half) * mult);
		} catch (NumberFormatException e) {
			return null;
		}
	}

	static Long total(List<String> lore) {
		for (String line : lore) {
			Matcher m = TOTAL.matcher(line.replaceAll("§.", "").strip());
			if (m.find()) return Long.parseLong(m.group(1).replace(",", ""));
		}
		return null;
	}
}
