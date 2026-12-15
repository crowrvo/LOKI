package br.com.crowrvo.loki.dungeon.domain;

import br.com.crowrvo.loki.dungeon.domain.DungeonLayout.DoorKind;
import br.com.crowrvo.loki.dungeon.domain.DungeonLayout.Kind;
import br.com.crowrvo.loki.dungeon.domain.DungeonLayout.Mark;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DungeonLayoutTest {
	private static final int ROOM = 16, GAP = 20, SX = 5, SY = 5;
	private final byte[] map = new byte[128 * 128];

	private void rect(int x, int y, int w, int h, int color) {
		for (int j = y; j < y + h; j++) for (int i = x; i < x + w; i++) map[i + j * 128] = (byte) color;
	}

	private void room(int c, int r, int color) {
		rect(SX + c * GAP, SY + r * GAP, ROOM, ROOM, color);
	}

	@Test
	void readsRoomsDoorsAndMarks() {
		room(0, 0, DungeonLayout.ENTRANCE);
		room(1, 0, DungeonLayout.NORMAL);
		room(2, 0, DungeonLayout.NORMAL);
		rect(SX + GAP + ROOM, SY, 4, ROOM, DungeonLayout.NORMAL);
		rect(SX + ROOM, SY + 6, 4, 4, DungeonLayout.NORMAL);
		rect(SX + GAP + ROOM + 1, SY + 7, 2, 2, DungeonLayout.WHITE);
		room(2, 1, DungeonLayout.BLOOD);
		rect(SX + 2 * GAP + 6, SY + ROOM, 4, 4, DungeonLayout.BLOOD);
		room(0, 1, DungeonLayout.UNOPENED);
		rect(SX + 7, SY + GAP + 7, 2, 2, DungeonLayout.WITHER);
		rect(SX + 6, SY + ROOM, 4, 4, DungeonLayout.WITHER);
		room(1, 1, (byte) 200 & 0xFF);

		DungeonLayout l = DungeonLayout.read(map);
		assertNotNull(l);
		assertEquals(16, l.room());
		assertEquals(SX, l.startX());
		assertEquals(SY, l.startY());
		assertEquals(4, l.rooms().size());
		var wide = l.rooms().stream().filter(r -> r.kind() == Kind.NORMAL).findFirst().orElseThrow();
		assertEquals(2, wide.cells().size());
		assertEquals(Mark.CLEARED, wide.mark());
		assertEquals(Mark.UNKNOWN, l.rooms().stream().filter(r -> r.kind() == Kind.UNOPENED).findFirst().orElseThrow().mark());
		assertEquals(3, l.doors().size());
		assertTrue(l.doors().contains(new DungeonLayout.Door(0, 0, false, DoorKind.NORMAL)));
		assertTrue(l.doors().contains(new DungeonLayout.Door(2, 0, true, DoorKind.BLOOD)));
		assertTrue(l.doors().contains(new DungeonLayout.Door(0, 0, true, DoorKind.WITHER)));
		assertEquals(SX + GAP * 0.5, l.mapX(-200 + 16));
	}

	@Test
	void noEntranceNoLayout() {
		assertNull(DungeonLayout.read(map));
		assertNull(DungeonLayout.read(null));
	}
}
