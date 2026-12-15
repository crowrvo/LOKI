package br.com.crowrvo.loki.shared.skyblock.domain;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TextSearchTest {
	@Test
	void everyWordMustAppearInNameOrLore() {
		String[] words = TextSearch.words("  Sapphire  flawless ");
		assertTrue(TextSearch.matches(words, "§5 Flawless Sapphire Gemstone", List.of()));
		assertFalse(TextSearch.matches(words, "§5 Flawless Ruby Gemstone", List.of()));
		assertTrue(TextSearch.matches(TextSearch.words("mythos"), "§5Belt", List.of("§6Ability: Mythos' Might")));
		assertTrue(TextSearch.matches(TextSearch.words(""), "anything", List.of()));
		assertTrue(TextSearch.matches(TextSearch.words("MINING coal"), "Large Mining Sack\nMining\nCoal"));
	}
}
