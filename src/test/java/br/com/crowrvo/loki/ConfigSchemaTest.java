package br.com.crowrvo.loki;

import br.com.crowrvo.loki.shared.config.Category;
import br.com.crowrvo.loki.shared.config.Option;
import br.com.crowrvo.loki.shared.config.Range;
import br.com.crowrvo.loki.shared.config.Regex;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.util.List;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigSchemaTest {
	@Test
	void everyOptionHasAnEditor() throws Exception {
		LokiConfig cfg = new LokiConfig();
		for (Field f : LokiConfig.class.getFields()) {
			if (f.isAnnotationPresent(Category.class)) check(f.get(cfg), f.getName());
		}
	}

	private void check(Object obj, String path) throws Exception {
		for (Field f : obj.getClass().getFields()) {
			if (!f.isAnnotationPresent(Option.class)) continue;
			String where = path + "." + f.getName();
			Class<?> type = f.getType();
			Object value = f.get(obj);
			assertNotNull(value, where + " has no default");
			if (type == boolean.class || type == String.class || type.isEnum()) {
				if (f.isAnnotationPresent(Regex.class)) assertDoesNotThrow(() -> Pattern.compile((String) value), where);
			} else if (type == int.class || type == float.class || type == double.class) {
				assertNotNull(f.getAnnotation(Range.class), where + " needs @Range");
			} else if (List.class.isAssignableFrom(type)) {
				Class<?> element = (Class<?>) ((ParameterizedType) f.getGenericType()).getActualTypeArguments()[0];
				if (element != String.class && !element.isEnum()) {
					element.getDeclaredConstructor();
					for (Object item : (List<?>) value) check(item, where + "[]");
				}
			} else {
				type.getDeclaredConstructor();
				check(value, where);
			}
		}
	}

	@Test
	void jsonRoundTripKeepsEverything() {
		Gson gson = new Gson();
		String json = gson.toJson(new LokiConfig());
		assertEquals(json, gson.toJson(gson.fromJson(json, LokiConfig.class)));
	}

	@Test
	void oldLayoutIsMigrated() {
		var json = JsonParser.parseString(
				"{\"chat\":{\"profileCommand\":\"viewprofile {name}\"},\"tabs\":{\"tabs\":[{\"name\":\"Mine\"}]}}").getAsJsonObject();
		LokiConfig cfg = new Gson().fromJson(LokiConfig.migrate(json), LokiConfig.class);
		assertEquals("viewprofile {name}", cfg.chat.menu.profileCommand);
		assertEquals("Mine", cfg.chat.tabs.tabs.getFirst().name);
	}

	@Test
	void oldDefaultQuickButtonsMoveToTheNewDefault() {
		var old = new Gson().toJsonTree(new LokiConfig()).getAsJsonObject();
		old.getAsJsonObject("inventory").add("quickButtons", JsonParser.parseString("""
				[{"button":"STORAGE","side":"BELOW"},{"button":"SACKS","side":"BELOW"},{"button":"FAST_TRAVEL","side":"BELOW"},
				{"button":"AUCTION_HOUSE","side":"BELOW"},{"button":"BAZAAR","side":"BELOW"},{"button":"PETS","side":"BELOW"},
				{"button":"LOADOUTS","side":"BELOW"},{"button":"ACCESSORY_BAG","side":"BELOW"},{"button":"TRADES","side":"ABOVE"},
				{"side":"ABOVE","button":"CRAFTING"}]"""));
		LokiConfig cfg = new Gson().fromJson(LokiConfig.migrate(old), LokiConfig.class);
		assertEquals(10, cfg.inventory.quickButtons.size());
		assertEquals(5, cfg.inventory.quickButtons.stream().filter(q -> q.side == br.com.crowrvo.loki.inventory.QuickButton.Side.ABOVE).count());
		var custom = JsonParser.parseString("{\"inventory\":{\"quickButtons\":[{\"button\":\"TRADES\",\"side\":\"ABOVE\"}]}}").getAsJsonObject();
		assertEquals(1, new Gson().fromJson(LokiConfig.migrate(custom), LokiConfig.class).inventory.quickButtons.size());
	}

	@Test
	void oldImageHostMovesToTheWorker() {
		JsonObject json = JsonParser.parseString("{\"bridge\":{\"images\":{\"urlTemplate\":\"https://{sub}.uguu.se/{file}.png\"}}}").getAsJsonObject();
		LokiConfig cfg = new Gson().fromJson(LokiConfig.migrate(json), LokiConfig.class);
		assertEquals("https://loki.crowrvo.com.br/{id}.png", cfg.bridge.images.urlTemplate);
		JsonObject custom = JsonParser.parseString("{\"bridge\":{\"images\":{\"urlTemplate\":\"https://x.example/{id}.png\"}}}").getAsJsonObject();
		assertEquals("https://x.example/{id}.png", new Gson().fromJson(LokiConfig.migrate(custom), LokiConfig.class).bridge.images.urlTemplate);
	}

	@Test
	void missingFieldsKeepDefaults() {
		LokiConfig cfg = new Gson().fromJson("{\"chat\":{\"timestamps\":false}}", LokiConfig.class);
		assertEquals(false, cfg.chat.timestamps);
		assertEquals(1000, cfg.chat.historySize);
		assertTrue(cfg.chat.tabs.tabs.size() > 0);
	}
}
