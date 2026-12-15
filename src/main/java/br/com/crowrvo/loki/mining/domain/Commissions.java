package br.com.crowrvo.loki.mining.domain;

import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets.Section;

import java.util.ArrayList;
import java.util.List;

public final class Commissions {
	public record Commission(String name, double percent, boolean done) {}

	public static List<Commission> read(List<Section> tab) {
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

	public static List<String> lines(List<Commission> commissions) {
		List<String> out = new ArrayList<>();
		long done = commissions.stream().filter(Commission::done).count();
		out.add("§6Commissions §7(" + done + "/" + commissions.size() + ")");
		for (Commission c : commissions) {
			if (c.done()) out.add("§a✔ §7" + c.name() + " §aDONE");
			else out.add("§e• §f" + c.name() + " §e" + percent(c.percent()) + "%");
		}
		return out;
	}

	private static String percent(double p) {
		return p == Math.floor(p) ? String.valueOf((long) p) : String.valueOf(p);
	}

	private static double parse(String s) {
		try {
			return Double.parseDouble(s.strip());
		} catch (NumberFormatException e) {
			return -1;
		}
	}

	private Commissions() {}
}
