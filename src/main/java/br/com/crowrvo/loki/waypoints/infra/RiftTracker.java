package br.com.crowrvo.loki.waypoints.infra;

import br.com.crowrvo.loki.chronicle.domain.Journal;
import br.com.crowrvo.loki.chronicle.infra.JournalLog;
import br.com.crowrvo.loki.shared.skyblock.domain.Islands;
import br.com.crowrvo.loki.shared.skyblock.infra.ProfileData;
import br.com.crowrvo.loki.shared.skyblock.infra.WorldInfo;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.waypoints.domain.FairySouls;
import br.com.crowrvo.loki.waypoints.domain.FairySouls.Soul;
import br.com.crowrvo.loki.waypoints.domain.RiftSouls;
import br.com.crowrvo.loki.waypoints.domain.RiftSouls.Kind;
import br.com.crowrvo.loki.waypoints.domain.RiftSouls.Spot;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public final class RiftTracker {
	private static final Gson GSON = new Gson();
	private static final ProfileData<Set<String>> FOUND = new ProfileData<>("rift_souls.json", "rift_souls.json", TreeSet::new,
			text -> new TreeSet<>(GSON.<Set<String>>fromJson(text, new TypeToken<Set<String>>() {}.getType())), GSON::toJson);
	private static RiftSouls souls;

	public static void register() {
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			if (overlay || !inRift()) return;
			Kind kind = RiftSouls.found(RawText.toLegacy(message).replaceAll("§.", "").strip());
			if (kind != null) markNearest(kind, 8);
		});
	}

	public static boolean inRift() {
		return Islands.in(Islands.RIFT, WorldInfo.area()) || WorldInfo.sidebar().location().contains("ф");
	}

	public static Spot markNearest(Kind kind, double within) {
		var player = Minecraft.getInstance().player;
		Set<String> found = FOUND.get();
		if (player == null || found == null) return null;
		List<Soul> spots = (kind == null ? all() : souls().of(kind)).stream().map(Spot::soul).toList();
		Soul soul = FairySouls.nearest(spots, player.getX(), player.getY(), player.getZ(), within);
		if (soul == null || !found.add(soul.key())) return null;
		FOUND.save();
		Spot spot = all().stream().filter(s -> s.soul() == soul).findFirst().orElse(null);
		if (spot != null) JournalLog.record(Journal.Kind.SOUL, (spot.kind() == Kind.ENIGMA ? "§5Enigma Soul §7" : "§6Montezuma piece §7") + spot.name());
		return spot;
	}

	public static List<Spot> missing(Kind kind) {
		Set<String> found = FOUND.get();
		if (found == null) return List.of();
		return souls().of(kind).stream().filter(s -> !found.contains(s.soul().key())).toList();
	}

	public static List<String> names(Kind kind) {
		return souls().of(kind).stream().map(Spot::name).toList();
	}

	public static int total(Kind kind) {
		return souls().of(kind).size();
	}

	public static int forget() {
		Set<String> found = FOUND.get();
		if (found == null) return 0;
		int n = found.size();
		found.clear();
		FOUND.save();
		return n;
	}

	private static List<Spot> all() {
		return java.util.stream.Stream.concat(souls().enigma().stream(), souls().montezuma().stream()).toList();
	}

	private static RiftSouls souls() {
		if (souls == null) {
			try (InputStream in = RiftTracker.class.getResourceAsStream("/assets/loki/waypoints/rift.json")) {
				souls = in == null ? RiftSouls.EMPTY : RiftSouls.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
			} catch (Exception e) {
				LoggerFactory.getLogger("loki").warn("[LOKI] rift souls: {}", e.toString());
				souls = RiftSouls.EMPTY;
			}
		}
		return souls;
	}

	private RiftTracker() {}
}
