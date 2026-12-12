package br.com.crowrvo.loki.quests.infra;

import br.com.crowrvo.loki.quests.domain.Goals;
import br.com.crowrvo.loki.shared.skyblock.infra.ProfileData;
import com.google.gson.Gson;

public final class GoalBook {
	private static final Gson GSON = new Gson();
	private static final ProfileData<Goals> BOOK = new ProfileData<>("goals.json", "goals.json", Goals::new,
			text -> GSON.fromJson(text, Goals.class), GSON::toJson);

	public static Goals get() {
		return BOOK.get();
	}

	public static void save() {
		BOOK.save();
	}

	private GoalBook() {}
}
