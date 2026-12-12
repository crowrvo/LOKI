package br.com.crowrvo.loki.waypoints.domain;

import br.com.crowrvo.loki.waypoints.domain.RiftSouls.Kind;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class RiftSoulsTest {
	private static RiftSouls bundled() throws IOException {
		try (var in = RiftSoulsTest.class.getResourceAsStream("/assets/loki/waypoints/rift.json")) {
			return RiftSouls.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
		}
	}

	@Test
	void bundlesEverySpotFromTheWiki() throws IOException {
		RiftSouls r = bundled();
		assertEquals(52, r.enigma().size());
		assertEquals(9, r.montezuma().size());
		FairySouls.Soul roy = r.enigma().stream().filter(s -> s.name().equals("Roy")).findFirst().orElseThrow().soul();
		assertEquals(-205, roy.x());
		assertEquals(49, roy.z());
		assertEquals(52, r.enigma().stream().map(s -> s.soul().key()).distinct().count());
	}

	@Test
	void recognisesTheFindMessages() {
		assertEquals(Kind.ENIGMA, RiftSouls.found("SOUL! You unlocked an Enigma Soul!"));
		assertEquals(Kind.ENIGMA, RiftSouls.found("You have already found this Enigma Soul!"));
		assertEquals(Kind.MONTEZUMA, RiftSouls.found("You found a piece of Montezuma's soul!"));
		assertNull(RiftSouls.found("SOUL! You found a Fairy Soul!"));
	}
}
