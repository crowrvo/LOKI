package br.com.crowrvo.loki.chat.tabs.domain;

import br.com.crowrvo.loki.chat.domain.MessageKind;
import br.com.crowrvo.loki.chat.tabs.TabConfig;

import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

public final class ChatTab {
	public final String name;
	public final String sendPrefix;
	private final Set<MessageKind> kinds;
	private final List<Pattern> patterns;
	private final List<Pattern> hide;

	public ChatTab(TabConfig config) {
		this.name = config.name;
		this.sendPrefix = config.sendPrefix;
		this.kinds = config.kinds.isEmpty() ? EnumSet.noneOf(MessageKind.class) : EnumSet.copyOf(config.kinds);
		this.patterns = config.patterns.stream().map(p -> compile(p, "tab " + config.name)).filter(Objects::nonNull).toList();
		this.hide = config.hide.stream().map(p -> compile(p, "tab " + config.name)).filter(Objects::nonNull).toList();
	}

	public ChatTab() {
		this.name = "All";
		this.sendPrefix = "";
		this.kinds = EnumSet.allOf(MessageKind.class);
		this.patterns = List.of();
		this.hide = List.of();
	}

	public boolean shows(MessageKind kind, String text) {
		for (Pattern p : hide) if (p.matcher(text).find()) return false;
		if (kinds.contains(kind)) return true;
		for (Pattern p : patterns) if (p.matcher(text).find()) return true;
		return false;
	}

	public static Pattern compile(String regex, String where) {
		if (regex == null || regex.isBlank()) return null;
		try {
			return Pattern.compile(regex);
		} catch (PatternSyntaxException e) {
			System.err.println("[loki] invalid regex in " + where + ": " + e.getMessage());
			return null;
		}
	}
}
