package br.com.crowrvo.loki.hud.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AbilityNoticesTest {
	@Test
	void cooldownFromChat() {
		assertTrue(AbilityNotices.failed("This ability is on cooldown for 3s."));
		assertTrue(AbilityNotices.failed("You do not have enough mana to do this!"));
		assertFalse(AbilityNotices.failed("Profile switch on cooldown! Try again in 00m26s!"));
		assertEquals(AbilityNotices.key("This ability is on cooldown for 1s."), AbilityNotices.key("This ability is on cooldown for 11s."));
	}

	@Test
	void missingManaOnActionBar() {
		assertTrue(AbilityNotices.failedIn("1,500/1,500❤     NOT ENOUGH MANA     120/450✎ Mana"));
		assertFalse(AbilityNotices.failedIn("1,500/1,500❤     120/450✎ Mana"));
	}
}
