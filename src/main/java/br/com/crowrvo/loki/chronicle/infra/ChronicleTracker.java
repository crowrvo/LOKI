package br.com.crowrvo.loki.chronicle.infra;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.chronicle.domain.Chronicle;
import br.com.crowrvo.loki.chronicle.domain.Chronicle.Group;
import br.com.crowrvo.loki.shared.skyblock.infra.ProfileData;
import br.com.crowrvo.loki.shared.skyblock.infra.WorldInfo;
import br.com.crowrvo.loki.shared.text.RawText;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

public final class ChronicleTracker {
	private static final long SAVE_GAP_MS = 30_000;
	private static final ProfileData<Chronicle> DATA = new ProfileData<>("chronicle.json", "chronicle.json",
			Chronicle::new, Chronicle::fromJson, Chronicle::toJson);

	private static long savedAt;
	private static int tick;
	private static Object readTab, readFooter, readInto;
	private static final Set<String> TOLD = new HashSet<>();
	private static boolean seeded;
	private static Consumer<String> onDue = text -> {};

	public static void register() {
		if (!LokiClient.CONFIG.inventory.chronicle) return;
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (++tick % 20 != 0 || mc.player == null || !WorldInfo.skyBlockSidebar()) return;
			Chronicle chronicle = DATA.get();
			if (chronicle == null) return;
			long now = System.currentTimeMillis();
			List<String> due = chronicle.due(now, TOLD);
			if (seeded && LokiClient.CONFIG.inventory.chronicleAlerts) due.forEach(onDue);
			seeded = true;
			var tab = WorldInfo.tab();
			var footer = WorldInfo.footer();
			if (tab != readTab || footer != readFooter || chronicle != readInto) {
				chronicle.readTab(tab, now);
				chronicle.readFooter(footer, now);
				chronicle.readSidebar(WorldInfo.sidebar().currencies());
				readTab = tab;
				readFooter = footer;
				readInto = chronicle;
			}
			if (now - savedAt > SAVE_GAP_MS) save();
		});
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			Chronicle chronicle = overlay ? null : DATA.get();
			if (chronicle != null) chronicle.readChat(RawText.toLegacy(message), System.currentTimeMillis());
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> {
			save();
			seeded = false;
			TOLD.clear();
		});
	}

	public static void onDue(Consumer<String> listener) {
		onDue = listener;
	}

	public static boolean enabled() {
		return LokiClient.CONFIG.inventory.chronicle;
	}

	private static List<Group> view = List.of();
	private static Chronicle viewOf;
	private static long viewAt;

	public static List<Group> view() {
		Chronicle chronicle = DATA.get();
		long now = System.currentTimeMillis();
		if (chronicle != viewOf || now - viewAt >= 250) {
			view = chronicle == null ? List.of() : chronicle.view(now);
			viewOf = chronicle;
			viewAt = now;
		}
		return view;
	}

	private static void save() {
		savedAt = System.currentTimeMillis();
		DATA.save();
	}

	private ChronicleTracker() {}
}
