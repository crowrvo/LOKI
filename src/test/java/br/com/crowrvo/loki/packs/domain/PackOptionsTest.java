package br.com.crowrvo.loki.packs.domain;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PackOptionsTest {
	private static final String FURFSKY = """
			[{"type":"tab","title":"Info","options":[{"type":"information","title":"Read me","description":""}]},
			 {"type":"tab","title":"Items","options":[
			   {"type":"boolean","id":"item_melee","title":"Melee Weapons","description":"","default":true},
			   {"type":"boolean","id":"emissive","title":{"text":"","extra":[{"text":"x","font":"fsr_assets:config"},{"text":" Emissive"}]},"default":false}]},
			 {"type":"tab","title":"Armor","options":[
			   {"type":"dropdown","id":"armor_icon","title":"Icons","options":[{"value":"on","text":"On"},{"value":"tint"},{"value":"off"}]}]}]
			""";

	@Test
	void readsTogglesAndDropdownsWithTheirDefaults() {
		PackOptions o = new PackOptions();
		o.define("furfsky", JsonParser.parseString(FURFSKY).getAsJsonArray());
		var opts = o.options().get("furfsky");
		assertEquals(List.of("item_melee", "emissive", "armor_icon"), List.copyOf(opts.keySet()));
		assertEquals("Emissive", opts.get("emissive").title());
		assertEquals("Armor", opts.get("armor_icon").tab());
		assertEquals(List.of("on", "tint", "off"), opts.get("armor_icon").choices());
		assertTrue(o.test("furfsky", "item_melee", null));
		assertFalse(o.test("furfsky", "emissive", null));
		assertTrue(o.test("furfsky", "armor_icon", "on"));
	}

	@Test
	void chosenValuesWinOverDefaultsEvenBeforeThePackIsSeen() {
		PackOptions o = new PackOptions();
		o.choose("furfsky", "item_melee", "false");
		o.choose("furfsky", "armor_icon", "off");
		assertFalse(o.test("furfsky", "item_melee", null));
		o.define("furfsky", JsonParser.parseString(FURFSKY).getAsJsonArray());
		assertFalse(o.test("furfsky", "item_melee", null));
		assertTrue(o.test("furfsky", "armor_icon", "off"));
		assertFalse(o.test("furfsky", "armor_icon", "on"));
		assertFalse(o.test("other", "anything", null));
	}
}
