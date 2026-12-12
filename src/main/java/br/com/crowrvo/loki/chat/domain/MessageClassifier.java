package br.com.crowrvo.loki.chat.domain;

import java.util.function.Predicate;
import java.util.regex.Pattern;

public final class MessageClassifier {
	private static final String RANK = "(?:\\[[A-Z]+\\+*\\] )?";
	private static final String NAME = "[A-Za-z0-9_]{2,16}";
	private static final String TAG = "(?: \\[[^\\]]+\\])?";
	private static final Pattern CHANNEL = Pattern.compile("^(Party|P|Guild|G|Officer|Co-op) > ");
	private static final Pattern PRIVATE = Pattern.compile("^(?:From|To) " + RANK + NAME + ": ");

	private static final Pattern SENDER = Pattern.compile("^(?:(?:Party|P|Guild|G|Officer|Co-op) > |(?:From|To) )?"
			+ "(?:\\[\\d+\\] )?(?:\\S ){0,3}" + RANK + "(" + NAME + ")" + TAG + ": |^<(" + NAME + ")> ");

	private final Pattern publicChat;
	private final Pattern npc;
	private final Predicate<String> bridge;

	public MessageClassifier(Pattern publicChat, Pattern npc, Predicate<String> bridge) {
		this.publicChat = publicChat;
		this.npc = npc;
		this.bridge = bridge;
	}

	public MessageKind classify(String text, boolean signedChat) {
		var channel = CHANNEL.matcher(text);
		if (channel.find()) {
			if (bridge.test(text)) return MessageKind.BRIDGE;
			return switch (channel.group(1)) {
				case "Party", "P" -> MessageKind.PARTY;
				case "Guild", "G" -> MessageKind.GUILD;
				case "Officer" -> MessageKind.OFFICER;
				default -> MessageKind.COOP;
			};
		}
		if (PRIVATE.matcher(text).find()) return MessageKind.PRIVATE;
		if (npc != null && npc.matcher(text).find()) return MessageKind.NPC;
		if (signedChat || publicChat != null && publicChat.matcher(text).find()) return MessageKind.PUBLIC;
		return MessageKind.SYSTEM;
	}

	public static String sender(String text, MessageKind kind) {
		if (kind == MessageKind.SYSTEM || kind == MessageKind.NPC || kind == MessageKind.BRIDGE) return null;
		var m = SENDER.matcher(text);
		if (!m.find()) return null;
		return m.group(1) != null ? m.group(1) : m.group(2);
	}
}
