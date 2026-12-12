package br.com.crowrvo.loki.chat.dm.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConversationsTest {
	private static final LocalTime T = LocalTime.NOON;

	@Test
	void groupsByPlayerIgnoringRankAndCase() {
		Conversations dms = new Conversations();
		assertNotNull(dms.record("From [MVP+] Alex: hey", T));
		assertNotNull(dms.record("To [MVP+] alex: hi: how are you?", T));
		assertNotNull(dms.record("From Steve: yo", T));

		var alex = dms.get("ALEX");
		assertEquals("Alex", alex.name);
		assertEquals(2, alex.messages.size());
		assertTrue(alex.messages.get(0).incoming());
		assertFalse(alex.messages.get(1).incoming());
		assertEquals("hi: how are you?", alex.messages.get(1).body());
	}

	@Test
	void ignoresNonDmLines() {
		Conversations dms = new Conversations();
		assertNull(dms.record("From now on you will receive notifications.", T));
		assertNull(dms.record("Guild > [VIP] Steve: hi", T));
		assertTrue(dms.list().isEmpty());
	}

	@Test
	void unreadOnlyForIncomingOutsideTheOpenConversation() {
		Conversations dms = new Conversations();
		dms.record("From Alex: 1", T);
		dms.record("To Alex: 2", T);
		dms.record("From Steve: 3", T);
		assertEquals(2, dms.unread());

		dms.setOpen("alex");
		assertEquals(1, dms.unread());
		dms.record("From Alex: 4", T);
		assertEquals(1, dms.unread());

		dms.setOpen(null);
		dms.record("From Alex: 5", T);
		assertEquals(2, dms.unread());
	}

	@Test
	void mostRecentConversationFirst() {
		Conversations dms = new Conversations();
		dms.record("From Alex: 1", T);
		dms.record("From Steve: 2", T);
		dms.record("From Alex: 3", T);
		assertEquals("Alex", dms.list().get(0).name);
	}
}
