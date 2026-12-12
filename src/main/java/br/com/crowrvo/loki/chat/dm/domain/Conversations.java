package br.com.crowrvo.loki.chat.dm.domain;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Conversations {
	private static final Pattern DM = Pattern.compile("^(From|To) (?:\\[[A-Z]+\\+*\\] )?([A-Za-z0-9_]{2,16}): (.*)$", Pattern.DOTALL);
	private static final int MAX_MESSAGES = 300;

	public record Message(LocalTime time, boolean incoming, String body) {}

	public static final class Conversation {
		public final String name;
		public final List<Message> messages = new ArrayList<>();
		public int unread;
		private long lastActivity;

		private Conversation(String name) {
			this.name = name;
		}
	}

	private final Map<String, Conversation> byName = new LinkedHashMap<>();
	private long activity;
	private String open;

	public Conversation record(String text, LocalTime time) {
		Matcher m = DM.matcher(text);
		if (!m.find()) return null;
		boolean incoming = m.group(1).equals("From");
		Conversation c = get(m.group(2));
		c.messages.add(new Message(time, incoming, m.group(3)));
		if (c.messages.size() > MAX_MESSAGES) c.messages.removeFirst();
		c.lastActivity = ++activity;
		if (incoming && !isOpen(c.name)) c.unread++;
		return c;
	}

	public Conversation get(String name) {
		Conversation c = byName.computeIfAbsent(name.toLowerCase(Locale.ROOT), k -> new Conversation(name));
		if (c.lastActivity == 0) c.lastActivity = ++activity;
		return c;
	}

	public List<Conversation> list() {
		return byName.values().stream().sorted(Comparator.comparingLong((Conversation c) -> c.lastActivity).reversed()).toList();
	}

	public int unread() {
		return byName.values().stream().mapToInt(c -> c.unread).sum();
	}

	public boolean isOpen(String name) {
		return name.equalsIgnoreCase(open);
	}

	public void setOpen(String name) {
		open = name;
		if (name != null) get(name).unread = 0;
	}
}
