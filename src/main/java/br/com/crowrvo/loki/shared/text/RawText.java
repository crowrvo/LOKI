package br.com.crowrvo.loki.shared.text;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class RawText {
	private static final char S = '§';

	public static String toLegacy(Component component) {
		StringBuilder sb = new StringBuilder();
		component.visitUnbounded((style, text) -> {
			if (text.isEmpty()) return Optional.empty();
			sb.append(S).append('r');
			appendColor(sb, style.getColor());
			if (style.isBold()) sb.append(S).append('l');
			if (style.isItalic()) sb.append(S).append('o');
			if (style.isUnderlined()) sb.append(S).append('n');
			if (style.isStrikethrough()) sb.append(S).append('m');
			if (style.isObfuscated()) sb.append(S).append('k');
			sb.append(text);
			return Optional.empty();
		}, Style.EMPTY);
		String out = sb.toString();
		return out.startsWith(S + "r") ? out.substring(2) : out;
	}

	public static Component fromLegacy(String text, char prefix) {
		MutableComponent out = Component.empty();
		List<ChatFormatting> formats = new ArrayList<>();
		StringBuilder seg = new StringBuilder();
		for (int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			ChatFormatting f = (c == prefix || c == ChatFormatting.PREFIX_CODE) && i + 1 < text.length()
					? ChatFormatting.getByCode(Character.toLowerCase(text.charAt(i + 1))) : null;
			if (f == null) {
				seg.append(c);
				continue;
			}
			flush(out, seg, formats);
			if (f == ChatFormatting.RESET || TextColor.fromLegacyFormat(f) != null) formats.clear();
			if (f != ChatFormatting.RESET) formats.add(f);
			i++;
		}
		flush(out, seg, formats);
		return out;
	}

	private static void flush(MutableComponent out, StringBuilder seg, List<ChatFormatting> formats) {
		if (seg.isEmpty()) return;
		out.append(Component.literal(seg.toString()).withStyle(formats.toArray(new ChatFormatting[0])));
		seg.setLength(0);
	}

	private static void appendColor(StringBuilder sb, TextColor color) {
		if (color == null) return;
		if (!color.serialize().startsWith("#")) {
			for (ChatFormatting f : ChatFormatting.values()) {
				TextColor legacy = TextColor.fromLegacyFormat(f);
				if (legacy != null && legacy.getValue() == color.getValue()) {
					sb.append(f.toString());
					return;
				}
			}
		}
		String hex = String.format("%06x", color.getValue() & 0xFFFFFF);
		sb.append(S).append('x');
		for (char c : hex.toCharArray()) sb.append(S).append(c);
	}

	private RawText() {}
}
