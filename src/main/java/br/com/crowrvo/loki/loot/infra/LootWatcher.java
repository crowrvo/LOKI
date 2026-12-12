package br.com.crowrvo.loki.loot.infra;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.loot.domain.LootDrops;
import br.com.crowrvo.loki.shared.text.RawText;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;

import java.util.function.Consumer;

public final class LootWatcher {
	private static Consumer<LootDrops.Drop> listener = d -> {};

	public static void register() {
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			if (overlay || !LokiClient.CONFIG.loot.enabled) return;
			LootDrops.Drop drop = LootDrops.parse(RawText.toLegacy(message));
			if (drop != null) listener.accept(drop);
		});
	}

	public static void onDrop(Consumer<LootDrops.Drop> consumer) {
		listener = consumer;
	}

	private LootWatcher() {}
}
