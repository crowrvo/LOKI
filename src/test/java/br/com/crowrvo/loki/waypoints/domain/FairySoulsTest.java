package br.com.crowrvo.loki.waypoints.domain;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class FairySoulsTest {
	private static final FairySouls SOULS = FairySouls.parse("""
			{"//": "comment", "Max Souls": 295, "hub": ["-106,85,-22", "10, 70, 10"], "lotus_atoll": ["1,70,-15"],
			 "foraging_2": ["-586,90,-26"], "foraging_3": ["-554,94,256"]}""");

	@Test
	void mapsTheTabAreaToTheNeuIsland() {
		assertEquals(2, SOULS.on("Hub").size());
		assertEquals(2, SOULS.on("Moonglade Marsh").size());
		assertEquals(1, SOULS.on("Lotus Atoll").size());
		assertEquals(0, SOULS.on("Private Island").size());
	}

	@Test
	void marksTheNearestSoulAndListsTheMissingOnes() {
		List<FairySouls.Soul> hub = SOULS.on("Hub");
		FairySouls.Soul near = FairySouls.nearest(hub, 11, 71, 9, 6);
		assertEquals("hub:10,70,10", near.key());
		assertNull(FairySouls.nearest(hub, 50, 70, 50, 6));
		assertEquals(List.of(hub.getFirst()), FairySouls.missing(hub, Set.of(near.key())));
	}
}
