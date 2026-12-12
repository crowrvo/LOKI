package br.com.crowrvo.loki.chronicle.infra;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.chronicle.domain.Chronicle.Group;
import br.com.crowrvo.loki.chronicle.domain.Journal;
import br.com.crowrvo.loki.shared.skyblock.infra.ProfileData;
import com.google.gson.Gson;

import java.time.ZoneId;
import java.util.List;

public final class JournalLog {
	private static final Gson GSON = new Gson();
	private static final ProfileData<Journal> DATA = new ProfileData<>("journal.json", "journal.json", Journal::new,
			text -> GSON.fromJson(text, Journal.class), GSON::toJson);

	public static void record(Journal.Kind kind, String text) {
		Journal journal = DATA.get();
		if (!LokiClient.CONFIG.inventory.journal || journal == null) return;
		if (journal.add(System.currentTimeMillis(), kind, text)) DATA.save();
	}

	public static List<Group> pages() {
		Journal journal = DATA.get();
		return journal == null ? List.of() : journal.pages(ZoneId.systemDefault(), System.currentTimeMillis());
	}

	public static int size() {
		Journal journal = DATA.get();
		return journal == null ? 0 : journal.entries.size();
	}

	private JournalLog() {}
}
