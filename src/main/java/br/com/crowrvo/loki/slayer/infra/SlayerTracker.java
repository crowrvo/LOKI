package br.com.crowrvo.loki.slayer.infra;

import br.com.crowrvo.loki.chronicle.domain.Journal;
import br.com.crowrvo.loki.chronicle.infra.JournalLog;
import br.com.crowrvo.loki.loot.domain.LootDrops;
import br.com.crowrvo.loki.shared.skyblock.infra.WorldInfo;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.slayer.domain.SlayerSession;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;

public final class SlayerTracker {
	private static final SlayerSession SESSION = new SlayerSession();

	public static void register() {
		WorldInfo.listen(reading -> SESSION.update(SlayerSession.read(WorldInfo.sidebar().groups()), System.currentTimeMillis()));
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			if (overlay) return;
			SlayerSession.Level before = SESSION.level();
			SESSION.chat(RawText.toLegacy(message), System.currentTimeMillis());
			LootDrops.Drop drop = LootDrops.parse(RawText.toLegacy(message));
			if (drop != null && drop.finder() == null && drop.kind() != LootDrops.Kind.PEST && drop.kind() != LootDrops.Kind.CATCH)
				SESSION.drop(drop.name(), drop.color(), drop.count(), System.currentTimeMillis());
			SlayerSession.Level after = SESSION.level();
			if (before != null && after != null && before.type().equals(after.type()) && after.level() > before.level())
				JournalLog.record(Journal.Kind.SLAYER, "§c" + after.type() + " Slayer §f" + after.level());
		});
	}

	public static SlayerSession session() {
		return SESSION;
	}

	private SlayerTracker() {}
}
