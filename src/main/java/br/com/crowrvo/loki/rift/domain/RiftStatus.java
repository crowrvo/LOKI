package br.com.crowrvo.loki.rift.domain;

import br.com.crowrvo.loki.shared.skyblock.domain.Sidebar;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets.Section;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record RiftStatus(long motes, Progress timecharms, Progress enigma, Progress montezuma, List<Boolean> effigies) {
	public static final RiftStatus EMPTY = new RiftStatus(-1, Progress.NONE, Progress.NONE, Progress.NONE, List.of());

	private static final Pattern FRACTION = Pattern.compile("^(\\d+)/(\\d+)");
	private static final Pattern NUMBER = Pattern.compile("^[\\d,]+");

	public record Progress(int have, int total) {
		public static final Progress NONE = new Progress(-1, -1);

		public boolean known() {
			return total > 0;
		}

		public boolean complete() {
			return known() && have >= total;
		}
	}

	public static RiftStatus read(List<Section> tab, Sidebar sidebar) {
		return new RiftStatus(motes(sidebar.currencies().get("Motes")), progress(TabWidgets.field(tab, null, "Timecharms")),
				progress(TabWidgets.field(tab, null, "Enigma Souls")), progress(TabWidgets.field(tab, null, "Montezuma")), effigies(sidebar));
	}

	static long motes(String legacy) {
		if (legacy == null) return -1;
		Matcher m = NUMBER.matcher(TabWidgets.strip(legacy).strip());
		return m.find() ? Long.parseLong(m.group().replace(",", "")) : -1;
	}

	static Progress progress(String value) {
		if (value == null) return Progress.NONE;
		Matcher m = FRACTION.matcher(value);
		return m.find() ? new Progress(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2))) : Progress.NONE;
	}

	static List<Boolean> effigies(Sidebar sidebar) {
		for (List<String> group : sidebar.groups()) {
			for (String line : group) {
				int colon = line.indexOf(':');
				if (colon < 0 || !TabWidgets.strip(line).strip().startsWith("Effigies:")) continue;
				List<Boolean> out = new ArrayList<>();
				char color = 'f';
				for (int i = colon + 1; i < line.length(); i++) {
					char c = line.charAt(i);
					if (c == '§' && i + 1 < line.length()) color = line.charAt(++i);
					else if (!Character.isWhitespace(c)) out.add(color != '7' && color != '8');
				}
				return List.copyOf(out);
			}
		}
		return List.of();
	}

	public long intactEffigies() {
		return effigies.stream().filter(b -> b).count();
	}
}
