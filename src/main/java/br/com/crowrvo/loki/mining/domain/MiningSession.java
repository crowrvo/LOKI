package br.com.crowrvo.loki.mining.domain;

import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets.Section;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class MiningSession {
	public static final List<String> POWDERS = List.of("Mithril", "Gemstone", "Glacite");
	private static final long IDLE_MS = 5 * 60_000, MIN_MS = 60_000;

	public record Commission(String name, double percent, boolean done) {}

	private final Map<String, Long> base = new LinkedHashMap<>(), last = new LinkedHashMap<>();
	private final Map<String, Long> startedAt = new LinkedHashMap<>(), changedAt = new LinkedHashMap<>();

	public static Map<String, Long> powders(List<Section> tab) {
		Map<String, Long> out = new LinkedHashMap<>();
		for (String p : POWDERS) {
			String value = TabWidgets.field(tab, "Powders", p);
			if (value == null) continue;
			try {
				out.put(p, Long.parseLong(value.replace(",", "").strip()));
			} catch (NumberFormatException ignored) {
			}
		}
		return out;
	}

	public static List<Commission> commissions(List<Section> tab) {
		List<Commission> out = new ArrayList<>();
		for (Section s : tab) {
			if (!s.is("Commissions")) continue;
			for (String line : s.lines()) {
				String plain = TabWidgets.strip(line).strip();
				int colon = plain.lastIndexOf(':');
				if (colon <= 0) continue;
				String value = plain.substring(colon + 1).strip();
				boolean done = value.equals("DONE");
				double percent = done ? 100 : value.endsWith("%") ? parse(value.substring(0, value.length() - 1)) : -1;
				if (percent >= 0) out.add(new Commission(plain.substring(0, colon).strip(), percent, done));
			}
		}
		return out;
	}

	public void update(Map<String, Long> powders, long now) {
		powders.forEach((name, value) -> {
			Long previous = last.get(name);
			boolean idle = changedAt.containsKey(name) && now - changedAt.get(name) > IDLE_MS;
			if (previous == null || value < previous || idle && !value.equals(previous)) {
				base.put(name, value);
				startedAt.put(name, now);
			}
			if (previous == null || !value.equals(previous)) changedAt.put(name, now);
			last.put(name, value);
		});
	}

	public double perHour(String powder, long now) {
		Long b = base.get(powder), l = last.get(powder), s = startedAt.get(powder), c = changedAt.get(powder);
		if (b == null || l == null || s == null || l <= b) return 0;
		long end = c != null && now - c > IDLE_MS ? c : now;
		long elapsed = end - s;
		return elapsed < MIN_MS ? 0 : (l - b) * 3_600_000.0 / elapsed;
	}

	public long gained(String powder) {
		Long b = base.get(powder), l = last.get(powder);
		return b == null || l == null ? 0 : Math.max(0, l - b);
	}

	public long current(String powder) {
		return last.getOrDefault(powder, -1L);
	}

	private static double parse(String text) {
		try {
			return Double.parseDouble(text.replace(",", ""));
		} catch (NumberFormatException e) {
			return -1;
		}
	}
}
