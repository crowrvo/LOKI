package br.com.crowrvo.loki.loot.domain;

import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class RngMeterTest {
	@Test
	void readsTheRngMeterWidget() {
		var tab = TabWidgets.parse(List.of("§d§lRNG Meter:", " §r§6Primordial Eye", " §r§d98,250§r§5/§r§d2,500,000", "§e§lStats:", " Ferocity: §r§c2"));
		RngMeter m = RngMeter.read(tab);
		assertEquals(new RngMeter("Primordial Eye", "6", 98_250, 2_500_000), m);
		assertEquals(0.0393, m.fraction(), 1e-9);
		assertEquals(2_401_750, m.left());
		assertNull(RngMeter.read(TabWidgets.parse(List.of("§e§lStats:", " Ferocity: §r§c2"))));
	}
}
