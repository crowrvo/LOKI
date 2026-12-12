package br.com.crowrvo.loki.codex.domain;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WikiTextTest {
	private static final String PAGE = """
			{{Infobox/Item|id = TEST_ROCK}}
			The '''Test Rock''' is a rock.

			== Obtaining ==
			Dropped by [[Rock Golem]]s.
			=== Mining ===
			Found while mining.

			== Usage ==
			Nothing.
			== Variants ==
			=== Shiny Rock ===
			Bought from {{NPC|Bob}}.
			""";

	@Test
	void picksTheObtainingSectionWithItsSubsections() {
		String s = WikiText.section(PAGE, null);
		assertTrue(s.startsWith("Dropped by"));
		assertTrue(s.contains("=== Mining ===") && !s.contains("Usage"));
	}

	@Test
	void followsARedirectIntoASection() {
		assertEquals("Bought from {{NPC|Bob}}.", WikiText.section(PAGE, "Shiny_Rock"));
		assertTrue(WikiText.section(PAGE, "Missing").startsWith("Dropped by"), "an unknown anchor falls back to Obtaining");
	}

	@Test
	void fallsBackToTheLead() {
		assertEquals("The '''Test Rock''' is a rock.", WikiText.section("The '''Test Rock''' is a rock.\n== Usage ==\nx", null));
		assertEquals("A '''Rock''' is a pest.", WikiText.section("{{About|the pest}}\n{{Infobox/Mob\n|stats = {{Stat|hp}}\n}}\n[[File:Rock.png]]\nA '''Rock''' is a pest.\n== Drops ==", null));
		assertNull(WikiText.section("== Usage ==\nx", null));
		assertNull(WikiText.section(null, null));
	}

	@Test
	void splitsTheParsedBatchBackIntoText() {
		String html = """
				<div class="mw-parser-output"><div class="mw-heading mw-heading2"><h2 id="LOKI0">LOKI0</h2></div>
				<p>The LOKIPAGE drops from <a href="/w/Rock_Golem">Rock Golems</a> &amp; has a 1&#32;in&#160;5 chance.&#xe067;</p>
				<table class="wikitable"><tr><td>recipe grid</td></tr></table>
				<div class="mw-heading mw-heading3"><h3 id="Crafting">Crafting</h3></div>
				<div class="mw-heading mw-heading3"><h3 id="Shops">Shops</h3></div>
				<ul><li>Sold by Bob<sup class="reference">[1]</sup></li><li>Sold by Ann</li></ul>
				<div class="mw-heading mw-heading2"><h2 id="LOKI1">LOKI1</h2></div>
				<table><tr><td>only a table</td></tr></table>
				</div>""";
		List<String> out = WikiText.split(html, List.of("Test Rock", "Other"));
		assertEquals("The Test Rock drops from Rock Golems & has a 1 in 5 chance.\n§6Shops\n• Sold by Bob\n• Sold by Ann", out.get(0));
		assertNull(out.get(1));
	}

	@Test
	void batchesUnderNumberedHeadings() {
		String b = WikiText.batch(List.of("a", "b"));
		assertTrue(b.contains("== LOKI0 ==\na") && b.contains("== LOKI1 ==\nb") && b.startsWith("__NOTOC__"));
	}
}
