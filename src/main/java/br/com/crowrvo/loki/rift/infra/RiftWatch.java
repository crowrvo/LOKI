package br.com.crowrvo.loki.rift.infra;

import br.com.crowrvo.loki.codex.infra.NeuRepo;
import br.com.crowrvo.loki.rift.domain.MotesSession;
import br.com.crowrvo.loki.rift.domain.RiftGuide;
import br.com.crowrvo.loki.rift.domain.RiftGuide.Task;
import br.com.crowrvo.loki.rift.domain.RiftGuide.Zone;
import br.com.crowrvo.loki.rift.domain.RiftStatus;
import br.com.crowrvo.loki.shared.skyblock.infra.Menus;
import br.com.crowrvo.loki.shared.skyblock.infra.ProfileData;
import br.com.crowrvo.loki.shared.skyblock.infra.WorldInfo;
import br.com.crowrvo.loki.waypoints.domain.RiftSouls.Kind;
import br.com.crowrvo.loki.waypoints.infra.RiftTracker;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public final class RiftWatch {
	private static final Gson GSON = new Gson();
	private static final ProfileData<Set<String>> DONE = new ProfileData<>("rift_guide.json", "rift_guide.json", TreeSet::new,
			text -> new TreeSet<>(GSON.<Set<String>>fromJson(text, new TypeToken<Set<String>>() {}.getType())), GSON::toJson);
	private static final MotesSession MOTES = new MotesSession();
	private static RiftStatus status = RiftStatus.EMPTY;
	private static RiftGuide guide;
	private static String zone;

	public static void register() {
		WorldInfo.listen(reading -> {
			if (!inRift()) {
				status = RiftStatus.EMPTY;
				zone = null;
				return;
			}
			status = RiftStatus.read(WorldInfo.tab(), WorldInfo.sidebar());
			MOTES.update(status.motes(), System.currentTimeMillis());
			List<String> places = new ArrayList<>();
			places.add(WorldInfo.sidebar().location());
			places.addAll(reading.sidebar());
			String at = RiftGuide.zoneAt(places);
			if (at != null) zone = at;
			syncSouls();
		});
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (!(screen instanceof AbstractContainerScreen<?> menu) || !Menus.title(screen).contains("Rift Guide")) return;
			Menus.onChange(menu, () -> readMenu(menu));
			ScreenEvents.remove(screen).register(s -> DONE.save());
		});
	}

	public static boolean inRift() {
		return RiftTracker.inRift();
	}

	public static RiftStatus status() {
		return status;
	}

	public static MotesSession motes() {
		return MOTES;
	}

	public static Zone zone() {
		return zone == null ? null : guide().zone(zone);
	}

	public static Set<String> done() {
		Set<String> d = DONE.get();
		return d == null ? Set.of() : d;
	}

	public static RiftGuide guide() {
		if (guide == null || guide == RiftGuide.EMPTY) {
			String json = NeuRepo.constant("rift_guide");
			if (json == null) return RiftGuide.EMPTY;
			try {
				guide = RiftGuide.parse(json);
			} catch (RuntimeException e) {
				LoggerFactory.getLogger("loki").warn("[LOKI] rift guide: {}", e.toString());
				guide = RiftGuide.EMPTY;
			}
		}
		return guide;
	}

	public static boolean toggle(Task task) {
		Set<String> d = DONE.get();
		if (d == null) return false;
		boolean now = !d.remove(task.id());
		if (now) d.add(task.id());
		DONE.save();
		return now;
	}

	private static void readMenu(AbstractContainerScreen<?> menu) {
		Set<String> d = DONE.get();
		if (d == null) return;
		guide().read(Menus.title(menu), Menus.slots(menu)).forEach((id, complete) -> {
			if (complete) d.add(id);
			else d.remove(id);
		});
	}

	private static void syncSouls() {
		Set<String> d = DONE.get();
		if (d == null) return;
		Set<String> missing = new TreeSet<>();
		RiftTracker.missing(Kind.ENIGMA).forEach(s -> missing.add(s.name()));
		boolean changed = false;
		for (Zone z : guide().zones()) {
			for (Task t : z.tasks()) {
				boolean enigma = t.name().startsWith("Enigma: "), cat = t.name().startsWith("Montezuma's ");
				boolean all = enigma && status.enigma().complete() || cat && status.montezuma().complete();
				boolean tracked = enigma && RiftTracker.total(Kind.ENIGMA) > 0 && known(t.name().substring(8)) && !missing.contains(t.name().substring(8));
				if ((all || tracked) && d.add(t.id())) changed = true;
			}
		}
		if (changed) DONE.save();
	}

	private static boolean known(String soul) {
		return RiftTracker.names(Kind.ENIGMA).contains(soul);
	}

	private RiftWatch() {}
}
