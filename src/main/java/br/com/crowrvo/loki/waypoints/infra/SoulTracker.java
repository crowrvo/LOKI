package br.com.crowrvo.loki.waypoints.infra;

import br.com.crowrvo.loki.chronicle.domain.Journal;
import br.com.crowrvo.loki.chronicle.infra.JournalLog;
import br.com.crowrvo.loki.codex.infra.NeuRepo;
import br.com.crowrvo.loki.shared.skyblock.infra.ProfileData;
import br.com.crowrvo.loki.shared.skyblock.infra.WorldInfo;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.waypoints.domain.FairySouls.Soul;
import br.com.crowrvo.loki.waypoints.domain.FairySouls;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import br.com.crowrvo.loki.chronicle.domain.Journal;
import br.com.crowrvo.loki.chronicle.infra.JournalLog;

public final class SoulTracker {
	private static final Gson GSON = new Gson();
	private static final ProfileData<Set<String>> FOUND = new ProfileData<>("fairy_souls.json", "fairy_souls.json", TreeSet::new,
			text -> new TreeSet<>(GSON.<Set<String>>fromJson(text, new TypeToken<Set<String>>() {}.getType())), GSON::toJson);
	private static FairySouls souls;
	private static String loadedFrom;

	public static void register() {
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			if (overlay) return;
			String plain = RawText.toLegacy(message).replaceAll("§.", "").strip();
			if (plain.startsWith("SOUL! You found a Fairy Soul") || plain.startsWith("You have already found that Fairy Soul")) markNearest();
		});
	}

	private static void markNearest() {
		var player = Minecraft.getInstance().player;
		Set<String> found = FOUND.get();
		if (player == null || found == null) return;
		Soul soul = FairySouls.nearest(here(), player.getX(), player.getY(), player.getZ(), 7);
		if (soul != null && found.add(soul.key())) {
			FOUND.save();
			JournalLog.record(Journal.Kind.SOUL, "§dFairy Soul §7in " + WorldInfo.area());
		}
	}

	public static List<Soul> here() {
		String json = NeuRepo.constant("fairy_souls");
		if (json == null) return List.of();
		if (souls == null || !json.equals(loadedFrom)) {
			souls = FairySouls.parse(json);
			loadedFrom = json;
		}
		return souls.on(WorldInfo.area());
	}

	public static List<Soul> missing() {
		Set<String> found = FOUND.get();
		return found == null ? List.of() : FairySouls.missing(here(), found);
	}

	public static int forget() {
		Set<String> found = FOUND.get();
		if (found == null) return 0;
		int before = found.size();
		here().forEach(s -> found.remove(s.key()));
		FOUND.save();
		return before - found.size();
	}

	private SoulTracker() {}
}
