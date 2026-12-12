package br.com.crowrvo.loki.quests.infra;

import br.com.crowrvo.loki.codex.infra.NeuRepo;
import br.com.crowrvo.loki.quests.domain.CollectionCounts;
import br.com.crowrvo.loki.quests.domain.Goals;
import br.com.crowrvo.loki.shared.skyblock.infra.Menus;
import br.com.crowrvo.loki.shared.skyblock.infra.ProfileData;
import br.com.crowrvo.loki.shared.skyblock.infra.SkyProfile;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;
import br.com.crowrvo.loki.shared.skyblock.infra.WorldInfo;
import br.com.crowrvo.loki.viewer.domain.Collections;
import br.com.crowrvo.loki.viewer.domain.SkyPlayer;
import br.com.crowrvo.loki.viewer.infra.CollectionsRepo;
import br.com.crowrvo.loki.viewer.infra.PvApi;
import com.google.gson.Gson;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

import java.util.HashMap;
import java.util.Map;

public final class CollectionTracker {
	private static final long API_EVERY_MS = 10 * 60_000;
	private static final Gson GSON = new Gson();
	private static final ProfileData<CollectionCounts> BOOK = new ProfileData<>("collection_counts.json", "collection_counts.json", CollectionCounts::new,
			text -> GSON.fromJson(text, CollectionCounts.class), GSON::toJson);
	private static long askedAt;
	private static String askedFor;

	public static void register() {
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (!(screen instanceof AbstractContainerScreen<?> menu) || !Menus.title(screen).contains("Collection")) return;
			Menus.onChange(menu, () -> {
				CollectionCounts book = BOOK.get();
				if (book != null) book.read(Menus.slots(menu), CollectionTracker::idOf);
			});
			ScreenEvents.remove(screen).register(s -> BOOK.save());
		});
		WorldInfo.listen(reading -> {
			CollectionCounts book = BOOK.get();
			if (book == null) return;
			for (TabWidgets.Section s : WorldInfo.tab())
				if (s.is("Collection") && book.tab(s.lines(), CollectionTracker::idOf, CollectionTracker::max)) BOOK.save();
		});
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			String key = SkyProfile.key();
			Goals goals = GoalBook.get();
			if (key == null || mc.player == null || !(goals != null && (goals.anyCollection() || goals.anyBestiary()) || System.currentTimeMillis() - wantedAt < API_EVERY_MS)) return;
			long now = System.currentTimeMillis();
			if (key.equals(askedFor) && now - askedAt < API_EVERY_MS) return;
			askedFor = key;
			askedAt = now;
			String profile = SkyProfile.name(key);
			PvApi.load(mc.player.getGameProfile().name()).thenAccept(result -> mc.execute(() -> {
				CollectionCounts book = BOOK.get();
				if (book == null || !key.equals(SkyProfile.key())) return;
				for (SkyPlayer.Profile p : result.player().profiles()) {
					if (!p.name().equalsIgnoreCase(profile)) continue;
					if (book.merge(p.collection())) BOOK.save();
					BestiaryTracker.api(p);
					Map<String, Integer> slayers = new HashMap<>();
					for (SkyPlayer.Slayer s : p.slayers()) slayers.put(s.boss(), s.level().level());
					levels.put(key, new Levels(p.heart().miningTier(), slayers));
				}
			}));
		});
	}

	public static Collections.Item collection(String id) {
		for (Collections.Category cat : CollectionsRepo.categories())
			for (Collections.Item c : cat.items()) if (c.icon().equals(id)) return c;
		return null;
	}

	public static String idByCollectionName(String name) {
		for (Collections.Category cat : CollectionsRepo.categories())
			for (Collections.Item c : cat.items()) if (c.name().equalsIgnoreCase(name)) return c.icon();
		return null;
	}

	private static String idOf(String name) {
		String id = idByCollectionName(name);
		return id != null ? id : NeuRepo.CODEX.idByName(name);
	}

	private static Long max(String id) {
		Collections.Item c = collection(id);
		return c == null || c.tiers().length == 0 ? null : c.tiers()[c.tiers().length - 1];
	}

	private record Levels(int hotm, Map<String, Integer> slayers) {}

	private static final Map<String, Levels> levels = new HashMap<>();
	private static long wantedAt = Long.MIN_VALUE / 2;

	public static void wantProfile() {
		wantedAt = System.currentTimeMillis();
	}

	public static Integer hotm() {
		Levels l = levels.get(SkyProfile.key());
		return l == null ? null : l.hotm();
	}

	public static Integer slayer(String boss) {
		Levels l = levels.get(SkyProfile.key());
		return l == null ? null : l.slayers().get(boss);
	}

	public static long count(String id) {
		CollectionCounts book = BOOK.get();
		return book == null ? 0 : book.get(id);
	}

	private CollectionTracker() {}
}
