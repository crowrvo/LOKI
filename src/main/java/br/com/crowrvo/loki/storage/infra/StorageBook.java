package br.com.crowrvo.loki.storage.infra;

import br.com.crowrvo.loki.shared.skyblock.infra.ProfileData;
import br.com.crowrvo.loki.shared.skyblock.infra.SkyProfile;
import br.com.crowrvo.loki.storage.domain.Storage;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class StorageBook {
	public record Known(Storage.Page page, String name, int rows, boolean usable, boolean seen) {}

	private static final class Saved {
		int rows;
		JsonArray items;
	}

	private static final class Entry {
		String name;
		int rows;
		boolean usable;
		JsonElement icon;
	}

	private static final class Book {
		int enderPages;
		Map<String, Entry> entries = new LinkedHashMap<>();
		Map<String, Saved> pages = new LinkedHashMap<>();
	}

	private static final Gson GSON = new Gson();
	private static final ProfileData<Book> BOOK = new ProfileData<>("storage.json", "storage.json", Book::new,
			text -> GSON.fromJson(text, Book.class), GSON::toJson);
	private static final Map<String, ItemStack[]> decoded = new HashMap<>();
	private static final Map<String, ItemStack> icons = new HashMap<>();
	private static String decodedFor;

	public static void page(Storage.Opened opened, ItemStack[] content) {
		Book b = BOOK.get();
		RegistryOps<JsonElement> ops = ops();
		if (b == null || ops == null) return;
		if (opened.enderPages() > 0) b.enderPages = opened.enderPages();
		JsonArray items = new JsonArray();
		for (ItemStack stack : content) items.add(encode(ops, stack));
		Saved old = b.pages.get(opened.page().key());
		if (old != null && old.rows == content.length / Storage.COLUMNS && items.equals(old.items)) return;
		Saved s = new Saved();
		s.rows = content.length / Storage.COLUMNS;
		s.items = items;
		b.pages.put(opened.page().key(), s);
		decoded.remove(key(opened.page()));
		BOOK.save();
	}

	public static void overview(List<Storage.Entry> entries, Map<Integer, ItemStack> iconsBySlot) {
		Book b = BOOK.get();
		RegistryOps<JsonElement> ops = ops();
		if (b == null || ops == null || entries.isEmpty()) return;
		Map<String, Entry> next = new LinkedHashMap<>();
		for (Storage.Entry e : entries) {
			Entry saved = new Entry();
			saved.name = e.name();
			saved.rows = e.rows();
			saved.usable = e.usable();
			saved.icon = encode(ops, iconsBySlot.getOrDefault(e.slot(), ItemStack.EMPTY));
			next.put(e.page().key(), saved);
			if (e.page().kind() == Storage.Kind.ENDER_CHEST) b.enderPages = Math.max(b.enderPages, e.page().number());
		}
		if (GSON.toJson(next).equals(GSON.toJson(b.entries))) return;
		b.entries = next;
		icons.clear();
		BOOK.save();
	}

	public static List<Known> known() {
		Book b = BOOK.get();
		if (b == null) return List.of();
		Map<String, Known> out = new LinkedHashMap<>();
		for (int i = 1; i <= b.enderPages; i++) {
			Storage.Page p = new Storage.Page(Storage.Kind.ENDER_CHEST, i);
			out.put(p.key(), new Known(p, "", Storage.ENDER_ROWS, true, b.pages.containsKey(p.key())));
		}
		b.entries.forEach((key, e) -> {
			Storage.Page p = Storage.Page.parse(key);
			if (p != null) out.put(key, new Known(p, Objects.requireNonNullElse(e.name, ""), rows(b, key, e.rows), e.usable, b.pages.containsKey(key)));
		});
		b.pages.forEach((key, s) -> {
			Storage.Page p = Storage.Page.parse(key);
			if (p != null && !out.containsKey(key)) out.put(key, new Known(p, "", s.rows, true, true));
		});
		List<Known> list = new ArrayList<>(out.values());
		list.sort((x, y) -> Storage.Page.ORDER.compare(x.page(), y.page()));
		return list;
	}

	private static int rows(Book b, String key, int fallback) {
		Saved s = b.pages.get(key);
		return s != null ? s.rows : fallback;
	}

	public static ItemStack[] items(Storage.Page page) {
		Book b = BOOK.get();
		RegistryOps<JsonElement> ops = ops();
		if (b == null || ops == null) return new ItemStack[0];
		forgetIfProfileChanged();
		return decoded.computeIfAbsent(key(page), k -> {
			Saved s = b.pages.get(page.key());
			if (s == null || s.items == null) return new ItemStack[0];
			ItemStack[] out = new ItemStack[s.items.size()];
			for (int i = 0; i < out.length; i++) out[i] = decode(ops, s.items.get(i));
			return out;
		});
	}

	public static ItemStack icon(Storage.Page page) {
		Book b = BOOK.get();
		RegistryOps<JsonElement> ops = ops();
		if (b == null || ops == null) return ItemStack.EMPTY;
		forgetIfProfileChanged();
		return icons.computeIfAbsent(key(page), k -> {
			Entry e = b.entries.get(page.key());
			return e == null ? ItemStack.EMPTY : decode(ops, e.icon);
		});
	}

	private static void forgetIfProfileChanged() {
		String profile = SkyProfile.key();
		if (Objects.equals(profile, decodedFor)) return;
		decodedFor = profile;
		decoded.clear();
		icons.clear();
	}

	private static String key(Storage.Page page) {
		return SkyProfile.key() + "|" + page.key();
	}

	private static JsonElement encode(RegistryOps<JsonElement> ops, ItemStack stack) {
		return stack.isEmpty() ? JsonNull.INSTANCE : ItemStack.CODEC.encodeStart(ops, stack).result().orElse(JsonNull.INSTANCE);
	}

	private static ItemStack decode(RegistryOps<JsonElement> ops, JsonElement json) {
		if (json == null || !json.isJsonObject() || ((JsonObject) json).isEmpty()) return ItemStack.EMPTY;
		return ItemStack.CODEC.parse(ops, json).result().orElse(ItemStack.EMPTY);
	}

	private static RegistryOps<JsonElement> ops() {
		var level = Minecraft.getInstance().level;
		return level == null ? null : RegistryOps.create(JsonOps.INSTANCE, level.registryAccess());
	}

	private StorageBook() {}
}
