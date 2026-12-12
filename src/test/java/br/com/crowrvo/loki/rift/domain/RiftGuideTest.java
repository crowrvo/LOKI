package br.com.crowrvo.loki.rift.domain;

import br.com.crowrvo.loki.shared.skyblock.domain.MenuSlot;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class RiftGuideTest {
	private static final String JSON = """
			{"wyld_woods": [
			  {"id": "rift_porhtal", "name": "Talk to Porhtal", "description": "Porhtal knows a trick."},
			  {"id": "rift_eye_1", "name": "Eye: The Intruder", "description": "Find the eye."},
			  {"name": "Enigma Souls", "description": "x", "tasks": [
			    {"id": "rift_enigma_bark", "name": "Enigma: Tough Bark", "description": "Bark."}]},
			  {"id": "rift_trafficker", "name": "Wear the Wyld Armor Set", "description": "Armor."}
			 ],
			 "stillgore_chateau": [{"id": "rift_prince", "name": "Eye: The Prince", "description": "Eye."}]}
			""";

	@Test
	void flattensSubtasksAfterTheZoneTasks() {
		RiftGuide g = RiftGuide.parse(JSON);
		var zone = g.zone("wyld_woods");
		assertEquals("Wyld Woods", zone.name());
		assertEquals(List.of("rift_porhtal", "rift_eye_1", "rift_trafficker", "rift_enigma_bark"), zone.tasks().stream().map(RiftGuide.Task::id).toList());
		assertEquals("Stillgore Château", g.zone("stillgore_chateau").name());
	}

	@Test
	void zoneFromSidebarPlaces() {
		assertEquals("wyld_woods", RiftGuide.zoneAt(List.of("Rift Dimension", "§d §5 §dWizard Tower")));
		assertEquals("stillgore_chateau", RiftGuide.zoneAt(List.of("Stillgore Château")));
		assertEquals("west_village", RiftGuide.zoneAt(List.of("West Village")));
		assertNull(RiftGuide.zoneAt(List.of("Motes: 1")));
	}

	@Test
	void trackerLinesSkipDone() {
		RiftGuide g = RiftGuide.parse(JSON);
		var lines = g.lines(g.zone("wyld_woods"), Set.of("rift_porhtal"), 2);
		assertEquals(List.of("§dRift Guide §7· §fWyld Woods §7(1/4)", "§e• §fEye: The Intruder", "§e• §fWear the Wyld Armor Set"), lines);
		var all = Set.of("rift_porhtal", "rift_eye_1", "rift_trafficker", "rift_enigma_bark");
		assertEquals("§a✔ §fEverything here is done", g.lines(g.zone("wyld_woods"), all, 3).get(1));
	}

	@Test
	void readsTheGuideMenu() {
		RiftGuide g = RiftGuide.parse(JSON);
		var slots = List.of(
				new MenuSlot(10, "minecraft:paper", "§aTalk to Porhtal", List.of("§7Porhtal knows a trick.", "", "§a§lCOMPLETED")),
				new MenuSlot(11, "minecraft:paper", "§cEye: The Intruder", List.of("§7Find the eye.", "", "§c§lINCOMPLETE")),
				new MenuSlot(12, "minecraft:paper", "§7Something else", List.of()));
		var read = g.read("Rift Guide", slots);
		assertEquals(2, read.size());
		assertTrue(read.get("rift_porhtal"));
		assertFalse(read.get("rift_eye_1"));
		assertTrue(g.read("Wardrobe", slots).isEmpty());
	}
}
