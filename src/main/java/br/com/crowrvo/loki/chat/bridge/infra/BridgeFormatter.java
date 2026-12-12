package br.com.crowrvo.loki.chat.bridge.infra;

import br.com.crowrvo.loki.LokiConfig;
import br.com.crowrvo.loki.chat.image.infra.ImageMarkers;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import java.util.stream.Collectors;

public final class BridgeFormatter {
	private static Pattern pattern;
	private static Set<String> bots = Set.of();
	private static LokiConfig cfg;

	public static void reload(LokiConfig config) {
		cfg = config;
		bots = !config.bridge.enabled ? Set.of() : config.bridge.botList().stream()
				.map(name -> name.trim().toLowerCase(Locale.ROOT))
				.filter(name -> !name.isEmpty())
				.collect(Collectors.toUnmodifiableSet());
		try {
			pattern = Pattern.compile(config.bridge.messageRegex);
		} catch (PatternSyntaxException e) {
			System.err.println("[loki] invalid bridge regex: " + e.getMessage());
			pattern = null;
		}
	}

	public static boolean isBot(String name) {
		return name != null && bots.contains(name.toLowerCase(Locale.ROOT));
	}

	public static boolean isBridge(String plain) {
		if (pattern == null || bots.isEmpty()) return false;
		Matcher m = pattern.matcher(plain);
		return m.find() && isBot(group(m, "bot"));
	}

	public static Component format(Component original) {
		if (pattern == null || bots.isEmpty()) return original;
		String plain = ChatFormatting.stripFormatting(original.getString());
		Matcher m = pattern.matcher(plain);
		if (!m.find() || !isBot(group(m, "bot"))) return original;

		String prefix = group(m, "prefix");
		String author = group(m, "author");
		String message = group(m, "message");

		MutableComponent out = Component.empty();
		if (prefix != null && !prefix.isEmpty()) {
			ChatFormatting color = prefix.startsWith("Officer") ? ChatFormatting.DARK_AQUA : ChatFormatting.DARK_GREEN;
			out.append(Component.literal(prefix).withStyle(color));
		}
		out.append(Component.literal(cfg.bridge.tag + " ").withStyle(ChatFormatting.BLUE));
		if (author != null && !author.isEmpty()) {
			out.append(Component.literal(author.trim()).withStyle(ChatFormatting.AQUA));
			out.append(Component.literal(": ").withStyle(ChatFormatting.GRAY));
		}
		out.append(ImageMarkers.transform(Component.literal(message == null ? "" : message).withStyle(ChatFormatting.WHITE)));
		return out;
	}

	private static String group(Matcher m, String name) {
		try {
			return m.group(name);
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	private BridgeFormatter() {}
}
