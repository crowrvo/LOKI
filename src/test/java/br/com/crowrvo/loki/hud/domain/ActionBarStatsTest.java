package br.com.crowrvo.loki.hud.domain;

import br.com.crowrvo.loki.hud.domain.ActionBarStats.Stat;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ActionBarStatsTest {
	@Test
	void fullStatLine() {
		var s = ActionBarStats.parse("1,234/1,500❤     512❈ Defense     300/450✎ Mana");
		assertEquals(1234, s.health());
		assertEquals(1500, s.maxHealth());
		assertEquals(512, s.defense());
		assertEquals(300, s.mana());
		assertEquals(450, s.maxMana());
		assertEquals(0, s.overflowMana());
		assertEquals("", s.rest());
	}

	@Test
	void overflowManaAndAbsorption() {
		var s = ActionBarStats.parse("2,100/1,500❤     800/800✎ 120ʬ");
		assertEquals(2100, s.health());
		assertEquals(120, s.overflowMana());
		assertFalse(s.hasDefense());
	}

	@Test
	void keepsWhatIsNotAStat() {
		var s = ActionBarStats.parse("1500/1500❤     +12.5 Farming (1.2%)     300/300✎ Mana");
		assertEquals("+12.5 Farming (1.2%)", s.rest());
		assertTrue(s.hasMana());
	}

	@Test
	void abilityCostReplacesDefense() {
		var s = ActionBarStats.parse("1500/1500❤     -50 Mana (Instant Transmission)     250/300✎ Mana");
		assertFalse(s.hasDefense());
		assertEquals("-50 Mana (Instant Transmission)", s.rest());
	}

	@Test
	void cleanKeepsOtherSegmentsAndColours() {
		assertEquals("§3+12.5 Farming (1.2%)",
				ActionBarStats.clean("§c1500/1500❤     §3+12.5 Farming (1.2%)     §b300/300✎ Mana", ActionBarStats.all()));
		assertEquals("", ActionBarStats.clean("§c1500/1500❤     §a512§a❈ Defense     §b300/300✎ §3120ʬ", ActionBarStats.all()));
		assertEquals("§a512§a❈ Defense", ActionBarStats.clean("§c1500/1500❤     §a512§a❈ Defense     §b300/300✎ Mana", EnumSet.of(Stat.HEALTH, Stat.MANA, Stat.OVERFLOW)));
	}

	@Test
	void hypixelGlyphsAndVitality() {
		var s = ActionBarStats.parse("4,677/4,302+120▃     685     555/555 400     121/121");
		assertEquals(4677, s.health());
		assertEquals(4302, s.maxHealth());
		assertEquals(685, s.defense());
		assertEquals(555, s.mana());
		assertEquals(400, s.overflowMana());
		assertEquals(121, s.vitality());
		assertEquals(121, s.maxVitality());
		assertEquals("", s.rest());
		assertEquals("", ActionBarStats.clean("§c4,677/4,302     §a685     §b555/555 §3400     §c121/121", ActionBarStats.all()));
	}

	@Test
	void pressure() {
		var s = ActionBarStats.parse("§c4,677/4,302❤     §9Pressure: ❍13%     §b555/555✎ Mana".replaceAll("§.", ""));
		assertEquals(13, s.pressure());
		assertEquals("", s.rest());
		assertEquals(ActionBarStats.NONE, ActionBarStats.parse("1500/1500❤").pressure());
		assertEquals("", ActionBarStats.clean("§c1500/1500❤     §9Pressure: §f%13%", ActionBarStats.all()));
	}

	@Test
	void drillFuelAndCost() {
		var s = ActionBarStats.parse("4,567/4,302❤     113/3k Drill Fuel     684❈");
		assertEquals(113, s.fuel());
		assertEquals(3000, s.maxFuel());
		assertEquals(ActionBarStats.NONE, s.mana());
		assertEquals("", s.rest());
		assertEquals(1500, ActionBarStats.parse("1/2❤     1,500/20,000 Drill Fuel").fuel());
		assertEquals(50, ActionBarStats.parse("1/2❤     -50 Mana (Instant Transmission)").manaCost());
	}

	@Test
	void wateringCanWater() {
		var s = ActionBarStats.parse("3,896/3,553❤     5,000/5k Water     348❈");
		assertEquals(5000, s.water());
		assertEquals(5000, s.maxWater());
		assertEquals(ActionBarStats.NONE, s.fuel());
		assertEquals("", s.rest());
	}

	@Test
	void notAStatLine() {
		assertNull(ActionBarStats.parse("You are now in the Hub"));
	}

	@Test
	void placeOnEnteringArea() {
		String legacy = "\u00a763,296/2,921     \u00a7220,962/25k Drill Fuel     \u00a77\uE067 \u00a7eFarm";
		assertEquals("Farm", ActionBarStats.place(legacy.replaceAll("\u00a7.", "")));
		assertNull(ActionBarStats.place("3,296/2,921     20,962/25k Drill Fuel"));
		assertEquals("\u00a763,296/2,921", ActionBarStats.clean(legacy, EnumSet.of(Stat.FUEL, Stat.PLACE)));
	}
}
