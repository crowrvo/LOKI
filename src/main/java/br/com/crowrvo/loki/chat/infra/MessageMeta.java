package br.com.crowrvo.loki.chat.infra;

import br.com.crowrvo.loki.chat.domain.MessageKind;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;

import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.UnaryOperator;

public record MessageMeta(Component original, String text, boolean signed, MessageKind kind, int count, boolean quiet) {
	private static final Map<GuiMessage, MessageMeta> META = Collections.synchronizedMap(new IdentityHashMap<>());

	public MessageMeta withKind(MessageKind newKind) {
		return new MessageMeta(original, text, signed, newKind, count, quiet);
	}

	public static void put(GuiMessage msg, MessageMeta meta) {
		META.put(msg, meta);
	}

	public static MessageMeta get(GuiMessage msg) {
		return META.get(msg);
	}

	public static void remove(GuiMessage msg) {
		META.remove(msg);
	}

	public static int size() {
		return META.size();
	}

	public static void reclassify(UnaryOperator<MessageMeta> update) {
		synchronized (META) {
			META.replaceAll((msg, meta) -> update.apply(meta));
		}
	}

	public static void retain(Collection<GuiMessage> alive) {
		Set<GuiMessage> set = Collections.newSetFromMap(new IdentityHashMap<>());
		set.addAll(alive);
		synchronized (META) {
			META.keySet().retainAll(set);
		}
	}
}
