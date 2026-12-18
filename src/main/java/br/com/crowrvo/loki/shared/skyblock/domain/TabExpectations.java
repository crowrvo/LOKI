package br.com.crowrvo.loki.shared.skyblock.domain;

import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets.Section;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class TabExpectations {
	private static final Set<String> COMMISSION_AREAS = Set.of("Dwarven Mines", "Crystal Hollows", "Mineshaft");

	public static List<String> missing(String area, List<Section> tab, List<Section> footer) {
		if (area == null || tab.isEmpty() || Islands.in(Islands.RIFT, area) || Islands.dungeon(area, null)) return List.of();
		List<String> out = new ArrayList<>();
		if (TabWidgets.field(tab, null, "Cookie Buff") == null && footer.stream().noneMatch(s -> s.is("Cookie Buff"))) out.add("Cookie Buff");
		if (COMMISSION_AREAS.contains(area)) {
			expect(out, tab, "Commissions");
			expect(out, tab, "Powders");
		}
		if (Islands.in(Islands.GARDEN, area)) {
			expect(out, tab, "Pests");
			expect(out, tab, "Visitors");
		}
		return out;
	}

	private static void expect(List<String> out, List<Section> tab, String widget) {
		if (tab.stream().noneMatch(s -> s.is(widget))) out.add(widget);
	}

	private TabExpectations() {}
}
