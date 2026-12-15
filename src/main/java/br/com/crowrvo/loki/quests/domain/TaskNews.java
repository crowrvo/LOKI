package br.com.crowrvo.loki.quests.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TaskNews {
	private static final Pattern CHAPTER = Pattern.compile("(.+?) - (Chapter \\S+)");
	private static final long STALE_MS = 1500;

	public enum Kind { TASK, CHAPTER }

	public record News(Kind kind, String island, String chapter, String task, List<String> rewards) {}

	private Kind kind;
	private String island, chapter, task;
	private List<String> rewards;
	private boolean rewarding;
	private long last;

	public News feed(String legacy, long now) {
		News stale = flush(now);
		String line = strip(legacy);
		if (line.equals("TASK COMPLETE") || line.equals("CHAPTER COMPLETE")) {
			kind = line.startsWith("TASK") ? Kind.TASK : Kind.CHAPTER;
			island = chapter = task = null;
			rewards = new ArrayList<>();
			rewarding = false;
			last = now;
			return stale;
		}
		if (kind == null) return stale;
		last = now;
		if (line.isEmpty()) return null;
		if (line.equals("CLICK TO CLAIM") || line.startsWith("▬")) return finish();
		if (!legacy.startsWith(" ")) return finish();
		if (island == null) {
			Matcher m = CHAPTER.matcher(line);
			if (!m.matches()) {
				kind = null;
				return null;
			}
			island = m.group(1).strip();
			chapter = m.group(2);
		} else if (line.equals("REWARD") || line.equals("REWARDS")) rewarding = true;
		else if (rewarding) rewards.add(legacy.strip().replaceFirst("^(§r)+", ""));
		else if (task == null) task = line;
		return null;
	}

	public News flush(long now) {
		return kind != null && now - last > STALE_MS ? finish() : null;
	}

	private News finish() {
		News out = kind == null || island == null ? null : new News(kind, island, chapter, task, List.copyOf(rewards));
		kind = null;
		return out;
	}

	private static String strip(String s) {
		return s.replaceAll("§.", "").strip();
	}
}
