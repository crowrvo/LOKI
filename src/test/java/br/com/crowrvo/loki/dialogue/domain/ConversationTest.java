package br.com.crowrvo.loki.dialogue.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ConversationTest {
	@Test
	void readsNpcLinesAsSeenInTheDataLog() {
		Conversation.Line l = Conversation.parse("§e[NPC] §r§dElizabeth§r§f: §rThe project is now §a62% §rcomplete!", 0);
		assertEquals("Elizabeth", l.speaker());
		assertEquals("§d", l.color());
		assertEquals("The project is now §a62% §rcomplete!", l.text());
		assertEquals("The project is now 62% complete!", l.plain());
		assertFalse(l.phone());

		Conversation.Line call = Conversation.parse("§e[NPC] §r§aHoppity§r§f: §r§b✆ §rWhat's up, §bCrowrvo§f?", 0);
		assertTrue(call.phone());
		assertEquals("What's up, §bCrowrvo§f?", call.text());

		Conversation.Line plain = Conversation.parse("§e[NPC] Scorpius' Lawyer§r§f: §rWhy not take a look at what's on offer?", 0);
		assertEquals("Scorpius' Lawyer", plain.speaker());
		assertEquals("§e", plain.color());

		assertNull(Conversation.parse("§a[VIP] Someone§f: §e[NPC] fake: hi", 0));
	}

	@Test
	void keepsTheLastLinesOfOneSpeakerAndExpires() {
		Conversation c = new Conversation();
		assertTrue(c.add(Conversation.parse("§e[NPC] §r§bDon Expresso§r§f: §rFEED ME", 0)));
		assertFalse(c.add(Conversation.parse("§e[NPC] §r§bDon Expresso§r§f: §rI HUNGER", 1_000)));
		assertEquals(2, c.lines().size());
		assertTrue(c.add(Conversation.parse("§e[NPC] §r§dElizabeth§r§f: §rHi", 2_000)));
		assertEquals(1, c.lines().size());
		assertFalse(c.over(2_000 + 44 + 3_000));
		assertTrue(c.over(2_000 + 45 + 3_000));
		assertEquals(0, Conversation.typed(c.last(), 2_000));
		assertEquals(2, Conversation.typed(c.last(), 60_000));
	}

	@Test
	void holdsTheOptionsUntilChosenOrTheNpcTalksAgain() {
		Conversation c = new Conversation();
		assertTrue(Conversation.prompt("Select an option: [Yeah, it's in the SkyBlock Menu] [I don't know where it is, no] "));
		c.offer(java.util.List.of(new Conversation.Option("Yeah", "/selectnpcoption a")), 0);
		assertTrue(c.options().isEmpty(), "no options without a speaker");
		c.add(Conversation.parse("§e[NPC] Crafter Carrie§r§f: §rYou do know where the §aRecipe Book §fis, right?", 0));
		c.offer(java.util.List.of(new Conversation.Option("Yeah", "/selectnpcoption a"), new Conversation.Option("No", "/selectnpcoption b")), 3_000);
		assertEquals(2, c.options().size());
		assertFalse(c.over(20_000));
		assertTrue(c.over(33_001));
		c.add(Conversation.parse("§e[NPC] Crafter Carrie§r§f: §rThat's correct!", 5_000));
		assertTrue(c.options().isEmpty());
	}
}
