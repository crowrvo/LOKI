package br.com.crowrvo.loki.chat.domain;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChatBlocksTest {
	private static List<ChatBlocks.Verdict> run(ChatBlocks blocks, String... lines) {
		return java.util.Arrays.stream(lines).map(l -> blocks.feed(l, 0)).toList();
	}

	@Test
	void followsAnAreaBlockUntilTheNextMessage() {
		ChatBlocks blocks = new ChatBlocks();
		blocks.header(l -> l.equals("NEW AREA DISCOVERED!"));
		var v = run(blocks, "", " NEW AREA DISCOVERED!", "    Diamond Reserve", "", "   ■ Mine Diamond Ore.", "   ■ Travel even deeper...", "", "[Sacks] +2 items. (Last 5s.)");
		assertEquals(List.of(ChatBlocks.Verdict.OUTSIDE, ChatBlocks.Verdict.HEADER, ChatBlocks.Verdict.INSIDE, ChatBlocks.Verdict.INSIDE,
				ChatBlocks.Verdict.INSIDE, ChatBlocks.Verdict.INSIDE, ChatBlocks.Verdict.INSIDE, ChatBlocks.Verdict.OUTSIDE), v);
	}

	@Test
	void closesALevelUpAtItsBar() {
		ChatBlocks blocks = new ChatBlocks();
		blocks.header(l -> l.startsWith("SKILL LEVEL UP "));
		var v = run(blocks, "▬▬▬▬▬▬", "  SKILL LEVEL UP Mining 1", "", "  REWARDS", "   +100 Coins", "▬▬▬▬▬▬", "");
		assertEquals(List.of(ChatBlocks.Verdict.OUTSIDE, ChatBlocks.Verdict.HEADER, ChatBlocks.Verdict.INSIDE, ChatBlocks.Verdict.INSIDE,
				ChatBlocks.Verdict.INSIDE, ChatBlocks.Verdict.INSIDE, ChatBlocks.Verdict.OUTSIDE), v);
	}

	@Test
	void forgetsAStaleBlock() {
		ChatBlocks blocks = new ChatBlocks();
		blocks.header(l -> l.equals("TASK COMPLETE"));
		blocks.feed("  TASK COMPLETE", 0);
		assertEquals(ChatBlocks.Verdict.OUTSIDE, blocks.feed("    late", 5_000));
	}

	@Test
	void knowsWhatOpensABlock() {
		assertTrue(ChatBlocks.opener(""));
		assertTrue(ChatBlocks.opener("▬▬▬▬"));
		assertFalse(ChatBlocks.opener("Guild > hi"));
	}
}
