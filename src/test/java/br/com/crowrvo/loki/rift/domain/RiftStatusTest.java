package br.com.crowrvo.loki.rift.domain;

import br.com.crowrvo.loki.shared.skyblock.domain.Sidebar;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RiftStatusTest {
	@Test
	void readsTabAndSidebar() {
		var tab = TabWidgets.parse(List.of(
				"§b§lGood to know:",
				" Visited Rift: §r§e105 times",
				" Lifetime Motes: §r§d942,589",
				" Timecharms: §r§c7/8",
				" Enigma Souls: §r§548/52",
				" Montezuma: §r§99/9"));
		var sidebar = Sidebar.parse(List.of("§f      §r§f§j", "§fMotes: §5284,295§r§5§i", "§f        §r§f§h"));
		RiftStatus s = RiftStatus.read(tab, sidebar);
		assertEquals(284_295, s.motes());
		assertEquals(new RiftStatus.Progress(7, 8), s.timecharms());
		assertFalse(s.timecharms().complete());
		assertEquals(new RiftStatus.Progress(48, 52), s.enigma());
		assertTrue(s.montezuma().complete());
		assertTrue(s.effigies().isEmpty());
	}

	@Test
	void effigiesByColor() {
		var sidebar = Sidebar.parse(List.of("§fEffigies: §c⧯§c⧯§7⧯§c⧯§7⧯§c⧯"));
		RiftStatus s = RiftStatus.read(List.of(), sidebar);
		assertEquals(List.of(true, true, false, true, false, true), s.effigies());
		assertEquals(4, s.intactEffigies());
		assertEquals(-1, s.motes());
		assertFalse(s.timecharms().known());
	}
}
