package br.com.crowrvo.loki.codex.domain;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class WikiText {
	public static final String PAGE = "LOKIPAGE";

	private static final Pattern HEADING = Pattern.compile("(?m)^(={2,6})\\s*(.+?)\\s*\\1\\s*$");
	private static final Pattern MARK = Pattern.compile("<h2\\b[^>]*>[\\s\\S]*?</h2>");
	private static final Pattern MARK_ID = Pattern.compile("LOKI(\\d+)");
	private static final Pattern ENTITY = Pattern.compile("&(#x[0-9a-fA-F]+|#\\d+|[a-z]+);");

	public static String section(String wikitext, String fragment) {
		if (wikitext == null) return null;
		List<int[]> heads = new ArrayList<>();
		List<String> names = new ArrayList<>();
		Matcher m = HEADING.matcher(wikitext);
		while (m.find()) {
			heads.add(new int[] {m.start(), m.end(), m.group(1).length()});
			names.add(m.group(2).replaceAll("'''?|\\[\\[|]]", "").trim());
		}
		String wanted = fragment == null || fragment.isBlank() ? null : fragment.replace('_', ' ').trim();
		for (int i = 0; i < heads.size(); i++) {
			String name = names.get(i);
			boolean hit = wanted != null ? name.equalsIgnoreCase(wanted) : heads.get(i)[2] == 2 && name.toLowerCase().startsWith("obtain");
			if (!hit) continue;
			int end = wikitext.length();
			for (int j = i + 1; j < heads.size(); j++) {
				if (heads.get(j)[2] <= heads.get(i)[2]) {
					end = heads.get(j)[0];
					break;
				}
			}
			String body = wikitext.substring(heads.get(i)[1], end).trim();
			return body.isEmpty() ? null : body;
		}
		if (wanted != null) return section(wikitext, null);
		String lead = withoutBoxes((heads.isEmpty() ? wikitext : wikitext.substring(0, heads.getFirst()[0])).trim());
		return lead.isEmpty() ? null : lead;
	}

	private static String withoutBoxes(String lead) {
		while (lead.startsWith("{{") || lead.startsWith("[[File:") || lead.startsWith("[[Image:")) {
			String open = lead.substring(0, 2), close = open.equals("{{") ? "}}" : "]]";
			int depth = 0, end = -1;
			for (int i = 0; i < lead.length() - 1 && end < 0; i++) {
				if (lead.startsWith(open, i)) {
					depth++;
					i++;
				} else if (lead.startsWith(close, i)) {
					if (--depth == 0) end = i + 2;
					i++;
				}
			}
			if (end < 0) return lead;
			lead = lead.substring(end).trim();
		}
		return lead;
	}

	public static String batch(List<String> sections) {
		StringBuilder out = new StringBuilder("__NOTOC__\n");
		for (int i = 0; i < sections.size(); i++) out.append("\n== LOKI").append(i).append(" ==\n").append(sections.get(i)).append('\n');
		return out.toString();
	}

	public static List<String> split(String html, List<String> titles) {
		String[] out = new String[titles.size()];
		Matcher m = MARK.matcher(html);
		int index = -1, from = 0;
		while (true) {
			boolean found = m.find();
			if (index >= 0 && index < out.length) {
				String text = text(html.substring(from, found ? m.start() : html.length())).replace(PAGE, titles.get(index));
				out[index] = text.isEmpty() ? null : text;
			}
			if (!found) break;
			Matcher id = MARK_ID.matcher(m.group());
			index = id.find() ? Integer.parseInt(id.group(1)) : -1;
			from = m.end();
		}
		return Arrays.asList(out);
	}

	static String text(String html) {
		String s = html
				.replaceAll("(?s)<(table|style|script|aside|figure)\\b.*?</\\1>", "")
				.replaceAll("(?s)<sup class=\"reference.*?</sup>", "")
				.replaceAll("(?s)<(h[3-6])\\b[^>]*>(.*?)</\\1>", "\n\u0000$2\n")
				.replaceAll("<li\\b[^>]*>", "\n• ")
				.replaceAll("</(p|div|li|dd|dt|ul|ol)>|<br\\s*/?>", "\n")
				.replaceAll("<[^>]+>", "");
		s = entities(s).replaceAll("[\\uE000-\\uF8FF]", "").replaceAll("[ \\t\\u00A0]+", " ");
		List<String> lines = new ArrayList<>();
		for (String line : s.split("\n")) {
			line = line.strip();
			if (!line.isEmpty() && !line.equals("•")) lines.add(line);
		}
		StringBuilder out = new StringBuilder();
		for (int i = 0; i < lines.size(); i++) {
			String line = lines.get(i);
			if (line.startsWith("\u0000")) {
				if (i + 1 == lines.size() || lines.get(i + 1).startsWith("\u0000")) continue;
				line = "§6" + line.substring(1).strip();
			}
			if (!out.isEmpty()) out.append('\n');
			out.append(line);
		}
		return out.toString();
	}

	private static String entities(String s) {
		Matcher m = ENTITY.matcher(s);
		StringBuilder out = new StringBuilder();
		while (m.find()) {
			String e = m.group(1);
			String r = switch (e) {
				case "amp" -> "&";
				case "lt" -> "<";
				case "gt" -> ">";
				case "quot" -> "\"";
				case "apos" -> "'";
				case "nbsp" -> " ";
				default -> e.startsWith("#") ? Character.toString(e.charAt(1) == 'x'
						? Integer.parseInt(e.substring(2), 16) : Integer.parseInt(e.substring(1))) : m.group();
			};
			m.appendReplacement(out, Matcher.quoteReplacement(r));
		}
		return m.appendTail(out).toString();
	}

	private WikiText() {}
}
