package br.com.crowrvo.loki.quests.infra;

import br.com.crowrvo.loki.quests.domain.BestiaryCounts;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;
import br.com.crowrvo.loki.shared.skyblock.infra.Menus;
import br.com.crowrvo.loki.shared.skyblock.infra.ProfileData;
import br.com.crowrvo.loki.shared.skyblock.infra.WorldInfo;
import br.com.crowrvo.loki.viewer.domain.Bestiary;
import br.com.crowrvo.loki.viewer.domain.SkyPlayer;
import br.com.crowrvo.loki.viewer.infra.PvItems;
import com.google.gson.Gson;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

import java.util.List;

public final class BestiaryTracker {
	private static final Gson GSON = new Gson();
	private static final ProfileData<BestiaryCounts> BOOK = new ProfileData<>("bestiary_counts.json", "bestiary_counts.json", BestiaryCounts::new,
			text -> GSON.fromJson(text, BestiaryCounts.class), GSON::toJson);

	public static void register() {
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (!(screen instanceof AbstractContainerScreen<?> menu) || !Menus.title(screen).contains("Bestiary")) return;
			Menus.onChange(menu, () -> {
				BestiaryCounts book = BOOK.get();
				if (book != null) book.read(Menus.slots(menu));
			});
			ScreenEvents.remove(screen).register(s -> BOOK.save());
		});
		WorldInfo.listen(reading -> {
			BestiaryCounts book = BOOK.get();
			if (book == null) return;
			for (TabWidgets.Section s : WorldInfo.tab())
				if (s.is("Bestiary") && book.tab(s.lines(), BestiaryTracker::max)) BOOK.save();
		});
	}

	static void api(SkyPlayer.Profile profile) {
		BestiaryCounts book = BOOK.get();
		if (book != null && book.merge(PvItems.bestiary(), profile.bestiary())) BOOK.save();
	}

	public static long count(String family) {
		BestiaryCounts book = BOOK.get();
		return book == null ? 0 : book.get(family);
	}

	public static Bestiary.Family family(String name) {
		return name == null ? null : BestiaryCounts.family(PvItems.bestiary(), name);
	}

	public static List<Bestiary.Family> families() {
		return PvItems.bestiary().stream().flatMap(i -> i.families().stream()).distinct().toList();
	}

	public static long[] tiers(String family) {
		Bestiary.Family f = family(family);
		return f == null ? new long[0] : BestiaryCounts.tiers(f);
	}

	private static Long max(String name) {
		long[] tiers = tiers(name);
		return tiers.length == 0 ? null : tiers[tiers.length - 1];
	}

	private BestiaryTracker() {}
}
