package br.com.crowrvo.loki.chat.tabs.domain;

import br.com.crowrvo.loki.chat.domain.MessageKind;
import br.com.crowrvo.loki.chat.tabs.TabConfig;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChatTabTest {
	@Test
	void hideWinsOverTypesAndExtraRegex() {
		TabConfig config = new TabConfig();
		config.kinds = List.of(MessageKind.GUILD);
		config.patterns = List.of("RARE DROP");
		config.hide = List.of("^Guild > .VIP. ", "(");
		ChatTab tab = new ChatTab(config);
		MessageKind other = MessageKind.PUBLIC;
		assertTrue(tab.shows(MessageKind.GUILD, "hello"));
		assertTrue(tab.shows(other, "RARE DROP! Shard"));
		assertFalse(tab.shows(MessageKind.GUILD, "Guild > [VIP] spam"));
		assertFalse(tab.shows(other, "nothing"));
	}
}
