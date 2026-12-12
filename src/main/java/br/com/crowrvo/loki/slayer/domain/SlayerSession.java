package br.com.crowrvo.loki.slayer.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class SlayerSession {
	public enum State {NONE, GRINDING, BOSS, SLAIN}

	public record Quest(String boss, int tier, State state, double progress, double needed, String unit) {
		public static final Quest NONE = new Quest("", 0, State.NONE, 0, 0, "");

		public String type() {
			String b = boss.toLowerCase(Locale.ROOT);
			if (b.contains("revenant") || b.contains("atoned")) return "Zombie";
			if (b.contains("tarantula") || b.contains("broodfather")) return "Spider";
			if (b.contains("sven")) return "Wolf";
			if (b.contains("voidgloom")) return "Enderman";
			if (b.contains("inferno") || b.contains("demonlord")) return "Blaze";
			if (b.contains("riftstalker") || b.contains("bloodfiend")) return "Vampire";
			return "";
		}
	}

	public record Level(String type, int level, long toNext) {}

	public record Loot(String name, char color, int count) {}

	private static final Pattern PROGRESS = Pattern.compile("^\\(([\\d.,]+[kM]?)/([\\d.,]+[kM]?)\\) (.+)$");
	private static final Pattern TIER = Pattern.compile("^(.+?) (I|II|III|IV|V)$");
	private static final Pattern LEVEL = Pattern.compile("(\\w+) Slayer LVL (\\d+) - (?:Next LVL in ([\\d,]+) XP|LVL MAXED OUT)!?");
	private static final int[] XP = {5, 25, 100, 500, 1500};
	private static final int[] VAMPIRE_XP = {10, 25, 60, 120, 150};

	private Quest quest = Quest.NONE;
	private long questAt, bossAt, firstAt, lastKillAt;
	private final List<Long> kills = new ArrayList<>(), quests = new ArrayList<>();
	private long xp;
	private Level level;
	private final java.util.Map<String, Loot> loot = new java.util.LinkedHashMap<>();

	public static Quest read(List<List<String>> groups) {
		for (List<String> group : groups) {
			if (group.isEmpty() || !strip(group.getFirst()).equals("Slayer Quest")) continue;
			String boss = group.size() > 1 ? strip(group.get(1)) : "";
			int tier = 0;
			Matcher t = TIER.matcher(boss);
			if (t.matches()) tier = switch (t.group(2)) {
				case "I" -> 1;
				case "II" -> 2;
				case "III" -> 3;
				case "IV" -> 4;
				default -> 5;
			};
			for (int i = 2; i < group.size(); i++) {
				String line = strip(group.get(i));
				Matcher p = PROGRESS.matcher(line);
				if (p.matches()) return new Quest(boss, tier, State.GRINDING, amount(p.group(1)), amount(p.group(2)), p.group(3));
				if (line.startsWith("Slay the boss")) return new Quest(boss, tier, State.BOSS, 0, 0, "");
				if (line.startsWith("Boss slain")) return new Quest(boss, tier, State.SLAIN, 0, 0, "");
			}
			return new Quest(boss, tier, State.GRINDING, 0, 0, "");
		}
		return Quest.NONE;
	}

	public void update(Quest next, long now) {
		State before = quest.state;
		if (before == State.NONE && next.state != State.NONE || before == State.SLAIN && next.state == State.GRINDING) {
			questAt = now;
			if (firstAt == 0) firstAt = now;
		}
		if (next.state == State.BOSS && before != State.BOSS) bossAt = now;
		if (next.state == State.SLAIN && before == State.BOSS) slain(next, now);
		quest = next;
	}

	public void chat(String legacy, long now) {
		String plain = strip(legacy).strip();
		if (plain.equals("NICE! SLAYER BOSS SLAIN!") && quest.state == State.BOSS) slain(quest, now);
		if (plain.equals("SLAYER QUEST FAILED!") || plain.startsWith("Your Slayer Quest has been cancelled")) bossAt = 0;
		Matcher m = LEVEL.matcher(plain);
		if (m.find()) level = new Level(m.group(1), Integer.parseInt(m.group(2)), m.group(3) == null ? 0 : Long.parseLong(m.group(3).replace(",", "")));
	}

	private void slain(Quest q, long now) {
		if (bossAt > 0) kills.add(now - bossAt);
		if (questAt > 0) quests.add(now - questAt);
		bossAt = 0;
		lastKillAt = now;
		xp += xpPerBoss(q);
		quest = new Quest(q.boss, q.tier, State.SLAIN, 0, 0, "");
	}

	public boolean drop(String name, char color, int count, long now) {
		boolean fighting = quest.state == State.BOSS || quest.state == State.SLAIN && now - lastKillAt < 20_000;
		if (!fighting || name == null || name.isBlank()) return false;
		loot.merge(name, new Loot(name, color, Math.max(1, count)), (a, b) -> new Loot(a.name, b.color, a.count + b.count));
		return true;
	}

	public List<Loot> loot() {
		return loot.values().stream().sorted(java.util.Comparator.comparingInt(Loot::count).reversed()).toList();
	}

	public static int xpPerBoss(Quest q) {
		if (q.tier < 1 || q.tier > 5) return 0;
		return (q.type().equals("Vampire") ? VAMPIRE_XP : XP)[q.tier - 1];
	}

	public Quest quest() {
		return quest;
	}

	public long bossTime(long now) {
		return quest.state == State.BOSS && bossAt > 0 ? now - bossAt : -1;
	}

	public int bosses() {
		return kills.size();
	}

	public long averageKill() {
		return kills.isEmpty() ? -1 : kills.stream().mapToLong(Long::longValue).sum() / kills.size();
	}

	public long bestKill() {
		return kills.stream().mapToLong(Long::longValue).min().orElse(-1);
	}

	public long averageQuest() {
		return quests.isEmpty() ? -1 : quests.stream().mapToLong(Long::longValue).sum() / quests.size();
	}

	public double perHour(long now) {
		long elapsed = (lastKillAt > 0 ? lastKillAt : now) - firstAt;
		return firstAt == 0 || kills.isEmpty() || elapsed < 30_000 ? 0 : kills.size() * 3_600_000.0 / elapsed;
	}

	public double xpPerHour(long now) {
		double bosses = perHour(now);
		return bosses == 0 ? 0 : bosses * xp / kills.size();
	}

	public long xp() {
		return xp;
	}

	public Level level() {
		return level;
	}

	public long lastKillAt() {
		return lastKillAt;
	}

	public void reset() {
		kills.clear();
		loot.clear();
		quests.clear();
		xp = 0;
		firstAt = quest.state == State.NONE ? 0 : questAt;
		lastKillAt = 0;
	}

	public static double amount(String text) {
		String t = text.replace(",", "");
		double mult = t.endsWith("k") ? 1e3 : t.endsWith("M") ? 1e6 : 1;
		if (mult > 1) t = t.substring(0, t.length() - 1);
		try {
			return Double.parseDouble(t) * mult;
		} catch (NumberFormatException e) {
			return 0;
		}
	}

	public static String time(long ms) {
		if (ms < 0) return "-";
		long s = ms / 1000;
		return s >= 3600 ? String.format(Locale.ROOT, "%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60) : String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60);
	}

	private static String strip(String legacy) {
		return legacy.replaceAll("§x(§[0-9a-fA-F]){6}", "").replaceAll("§.", "").strip();
	}
}
