package br.com.crowrvo.loki.hall.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MirrorGlassTest {
	private static MirrorGlass of(String... rows) {
		return MirrorGlass.of(rows[0].length(), rows.length, (x, y) -> rows[y].charAt(x) == '#');
	}

	@Test
	void findsTheEnclosedHole() {
		MirrorGlass g = of(
				"..###..",
				".#...#.",
				"#.....#",
				"#.....#",
				".#####.");
		assertEquals(1, g.x());
		assertEquals(1, g.y());
		assertEquals(5, g.w());
		assertEquals(3, g.h());
		assertFalse(g.glass(0, 0));
		assertTrue(g.glass(1, 0));
		assertTrue(g.glass(2, 2));
		assertTrue(g.rim(0, 1));
		assertFalse(g.rim(2, 1));
	}

	@Test
	void openFrameHasNoGlass() {
		assertSame(MirrorGlass.NONE, of("#.#", "#.#", "###"));
	}
}
