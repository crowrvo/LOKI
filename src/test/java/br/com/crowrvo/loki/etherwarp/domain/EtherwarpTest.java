package br.com.crowrvo.loki.etherwarp.domain;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EtherwarpTest {
	@Test
	void recognizesTheAbilityAndRange() {
		assertTrue(Etherwarp.ability(List.of("Ability: Instant Transmission RIGHT CLICK", "Ability: Ether Transmission SNEAK RIGHT CLICK")));
		assertFalse(Etherwarp.ability(List.of("Ability: Instant Transmission RIGHT CLICK")));
		assertEquals(57, Etherwarp.range(0));
		assertEquals(60, Etherwarp.range(3));
	}

	@Test
	void landsOnlyOnASolidBlockWithTwoFreeAbove() {
		assertTrue(Etherwarp.landable(true, true, true));
		assertFalse(Etherwarp.landable(true, true, false));
		assertFalse(Etherwarp.landable(false, true, true));
	}

	@Test
	void aWarpIsABigMoveRightAfterTheClick() {
		assertTrue(Etherwarp.warped(12, 300));
		assertFalse(Etherwarp.warped(1, 300));
		assertFalse(Etherwarp.warped(12, 2_000));
	}
}
