package br.com.crowrvo.loki.hud.domain;

import br.com.crowrvo.loki.hud.domain.HudLayout.Anchor;
import br.com.crowrvo.loki.hud.domain.HudLayout.Pos;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class HudLayoutTest {
	@Test
	void offsetsPointInwardFromTheAnchor() {
		assertArrayEquals(new int[]{4, 400 - 43 - 28}, HudLayout.place(new Pos(Anchor.BOTTOM_LEFT, 4, 28), 112, 43, 640, 400));
		assertArrayEquals(new int[]{640 - 112 - 4, 400 - 32 - 42}, HudLayout.place(new Pos(Anchor.BOTTOM_RIGHT, 4, 42), 112, 32, 640, 400));
		assertArrayEquals(new int[]{(640 - 182) / 2 + 10, (400 - 22) / 2 - 5}, HudLayout.place(new Pos(Anchor.CENTER, 10, -5), 182, 22, 640, 400));
	}

	@Test
	void droppedBoxAnchorsToItsThirdAndStaysPut() {
		for (int[] box : new int[][]{{4, 329}, {300, 360}, {520, 10}, {250, 180}, {600, 200}}) {
			Pos p = HudLayout.at(box[0], box[1], 40, 20, 640, 400);
			assertArrayEquals(box, HudLayout.place(p, 40, 20, 640, 400), p.toString());
		}
		assertEquals(Anchor.BOTTOM_LEFT, HudLayout.at(4, 329, 112, 43, 640, 400).anchor);
		assertEquals(Anchor.TOP_RIGHT, HudLayout.at(520, 10, 100, 20, 640, 400).anchor);
	}

	@Test
	void scaleStepsSnapsAndOldLayoutsReadAsOne() {
		assertEquals(1.1f, HudLayout.step(1f, 1));
		assertEquals(HudLayout.MIN_SCALE, HudLayout.step(0.6f, -3));
		assertEquals(HudLayout.MAX_SCALE, HudLayout.step(1.95f, 1));
		assertEquals(1f, HudLayout.scale(new Gson().fromJson("{\"anchor\":\"TOP\",\"x\":1,\"y\":2}", Pos.class)));
		assertEquals(1f, HudLayout.scale(new Pos()));
		assertEquals(10, HudLayout.snap(12, 5));
		assertEquals(15, HudLayout.snap(13, 5));
		assertEquals(13, HudLayout.snap(13, 1));
		assertEquals(1.5f, HudLayout.at(0, 0, 10, 10, 100, 100, 1.5f).scale);
	}

	@Test
	void builtInPresetsCoverEveryElement() throws Exception {
		for (String name : new String[]{"default", "classic"}) {
			try (var in = getClass().getResourceAsStream("/assets/loki/hud_presets/" + name + ".json")) {
				assertNotNull(in, name);
				Map<String, Pos> map = new Gson().fromJson(new InputStreamReader(in, StandardCharsets.UTF_8),
						new TypeToken<LinkedHashMap<String, Pos>>() {}.getType());
				for (String e : new String[]{"HEALTH", "MANA", "GAUGES", "TEMPERATURE", "EXPERIENCE", "CHARACTER", "QUESTS"}) {
					assertNotNull(map.get(e), name + " lacks " + e);
					assertNotNull(map.get(e).anchor, name + "." + e);
				}
			}
		}
	}
}
