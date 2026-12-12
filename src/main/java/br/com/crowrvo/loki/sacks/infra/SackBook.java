package br.com.crowrvo.loki.sacks.infra;

import br.com.crowrvo.loki.sacks.domain.Sacks;
import br.com.crowrvo.loki.shared.skyblock.infra.ProfileData;
import com.google.gson.Gson;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class SackBook {
	public record Item(String id, long stored) {}

	public record Seen(String title, List<Item> items) {
		public long total() {
			return items.stream().mapToLong(Item::stored).sum();
		}
	}

	private static final class Book {
		Map<String, Seen> sacks = new LinkedHashMap<>();
	}

	private static final Gson GSON = new Gson();
	private static final ProfileData<Book> BOOK = new ProfileData<>("sacks.json", "sacks.json", Book::new,
			text -> GSON.fromJson(text, Book.class), GSON::toJson);

	public static void record(String title, List<Item> items) {
		Book b = BOOK.get();
		if (b == null) return;
		b.sacks.put(Sacks.key(title), new Seen(title, List.copyOf(items)));
		BOOK.save();
	}

	public static Seen seen(String sackName) {
		Book b = BOOK.get();
		return b == null ? null : b.sacks.get(Sacks.key(sackName));
	}

	private SackBook() {}
}
