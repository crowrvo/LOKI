package br.com.crowrvo.loki.chat.tabs.infra;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.chat.domain.ChatBlocks;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.ChatFormatting;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

public final class ChatLog {
	private record Quiet(String text, long at) {}

	private static final ChatBlocks BLOCKS = new ChatBlocks();
	private static final List<Quiet> QUIET = new CopyOnWriteArrayList<>();

	public static void block(Predicate<String> header, BooleanSupplier on) {
		BLOCKS.header(line -> header.test(line) && on.getAsBoolean());
	}

	public static void register() {
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			if (overlay) return;
			long now = System.currentTimeMillis();
			String text = ChatFormatting.stripFormatting(message.getString());
			ChatBlocks.Verdict verdict = BLOCKS.feed(text, now);
			if (verdict == ChatBlocks.Verdict.OUTSIDE) return;
			QUIET.add(new Quiet(text, now));
			if (verdict == ChatBlocks.Verdict.HEADER) LokiClient.TABS.quietNewest(ChatBlocks::opener);
		});
		TabManager.quietInAll(text -> {
			long now = System.currentTimeMillis();
			QUIET.removeIf(q -> now - q.at > 1_500);
			for (Quiet q : QUIET)
				if (q.text.equals(text)) {
					QUIET.remove(q);
					return true;
				}
			return false;
		});
	}

	private ChatLog() {}
}
