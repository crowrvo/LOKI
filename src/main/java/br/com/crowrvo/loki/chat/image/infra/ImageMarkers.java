package br.com.crowrvo.loki.chat.image.infra;

import br.com.crowrvo.loki.LokiConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

import java.net.URI;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ImageMarkers {
	private static final int MAX_KNOWN_URLS = 2000;
	private static final Map<String, String> URL_TO_ID = Collections.synchronizedMap(
			new LinkedHashMap<>(64, 0.75f, false) {
				@Override
				protected boolean removeEldestEntry(Map.Entry<String, String> eldest) {
					return size() > MAX_KNOWN_URLS;
				}
			});
	private static Pattern marker;
	private static LokiConfig cfg;

	public static void reload(LokiConfig config) {
		cfg = config;
		marker = config.bridge.images.enabled ? Pattern.compile(config.bridge.images.markerRegex) : null;
	}

	public static boolean isImageUrl(String url) {
		return URL_TO_ID.containsKey(url);
	}

	public static Component transform(Component original) {
		if (marker == null) return original;
		String plain = original.getString();
		if (!marker.matcher(plain).find()) return original;

		MutableComponent out = Component.empty();
		original.visitUnbounded((style, text) -> {
			Matcher m = marker.matcher(text);
			int last = 0;
			while (m.find()) {
				if (m.start() > last) out.append(Component.literal(text.substring(last, m.start())).withStyle(style));
				out.append(imageComponent(m.group(1)));
				last = m.end();
			}
			if (last < text.length()) out.append(Component.literal(text.substring(last)).withStyle(style));
			return Optional.empty();
		}, Style.EMPTY);
		return out;
	}

	private static Component imageComponent(String id) {
		int slash = id.indexOf('/');
		String sub = slash >= 0 ? id.substring(0, slash) : "";
		String file = slash >= 0 ? id.substring(slash + 1) : id;
		String url = cfg.bridge.images.urlTemplate.replace("{id}", id).replace("{sub}", sub).replace("{file}", file);
		URL_TO_ID.put(url, id);
		Style style = Style.EMPTY.withColor(ChatFormatting.AQUA);
		try {
			style = style.withClickEvent(new ClickEvent.OpenUrl(URI.create(url)));
		} catch (IllegalArgumentException ignored) {
		}
		return Component.literal(cfg.bridge.images.label).withStyle(style);
	}

	public static Set<String> urls(Component component) {
		Set<String> urls = new LinkedHashSet<>();
		component.visitUnbounded((style, text) -> {
			if (style.getClickEvent() instanceof ClickEvent.OpenUrl open) {
				String url = open.uri().toString();
				if (isImageUrl(url)) urls.add(url);
			}
			return Optional.empty();
		}, Style.EMPTY);
		return urls;
	}

	private ImageMarkers() {}
}
