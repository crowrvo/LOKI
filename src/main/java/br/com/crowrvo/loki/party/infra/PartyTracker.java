package br.com.crowrvo.loki.party.infra;

import br.com.crowrvo.loki.party.domain.Party;
import br.com.crowrvo.loki.shared.text.RawText;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;

public final class PartyTracker {
	private static final Party PARTY = new Party(null);

	public static void register() {
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			if (overlay) return;
			PARTY.self(Minecraft.getInstance().getUser().getName());
			PARTY.read(RawText.toLegacy(message));
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> PARTY.clear());
	}

	public static Party party() {
		return PARTY;
	}

	private PartyTracker() {}
}
