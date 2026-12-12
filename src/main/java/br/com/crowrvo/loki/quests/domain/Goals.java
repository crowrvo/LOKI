package br.com.crowrvo.loki.quests.domain;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public final class Goals {
	public static final int MAX = 20;
	private static final String NUMBER = "(\\d[\\d,.]*[kKmM]?)";
	private static final Pattern LEADING = Pattern.compile("^x?" + NUMBER + "x? +(.+)$"),
			TRAILING = Pattern.compile("^(.+?) +x?" + NUMBER + "x?$");
	private static final Pattern COLLECTION = Pattern.compile("(?i)(^| )coll(ection)?( |$)"),
			KILLS = Pattern.compile("(?i)(^| )(kills?|slay)( |$)"),
			BESTIARY = Pattern.compile("(?i)(^| )bestiary( |$)");
	private static final String[] ROMAN = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI", "XII", "XIII", "XIV", "XV",
			"XVI", "XVII", "XVIII", "XIX", "XX", "XXI", "XXII", "XXIII", "XXIV", "XXV"};

	public interface Tracker {
		long count(Goal goal);

		default long[] tiers(String id) {
			return new long[0];
		}

		default long[] bestiaryTiers(String family) {
			return new long[0];
		}
	}

	public record Goal(String text, boolean done, String item, long amount, boolean collection, String mob, boolean bestiary, long killed) {
		public Goal(String text, boolean done, String item, long amount, boolean collection) {
			this(text, done, item, amount, collection, null, false, 0);
		}

		public boolean tracked() {
			return item != null && (amount > 0 || collection) || mob != null && (amount > 0 || bestiary);
		}

		public boolean kills() {
			return mob != null && !bestiary;
		}

		public boolean allTiers() {
			return (collection || bestiary) && amount == 0;
		}

		public long count(Tracker t) {
			return kills() ? killed : t.count(this);
		}

		public long target(Tracker t) {
			if (!allTiers()) return amount;
			long[] tiers = tiersOf(this, t);
			return tiers.length == 0 ? 0 : tiers[tiers.length - 1];
		}

		public boolean finished(Tracker t) {
			if (done) return true;
			long target = tracked() ? target(t) : 0;
			return target > 0 && count(t) >= target;
		}

		Goal toggled() {
			return new Goal(text, !done, item, amount, collection, mob, bestiary, killed);
		}

		Goal kill() {
			return new Goal(text, done, item, amount, collection, mob, bestiary, killed + 1);
		}
	}

	private record Counted(String name, long amount) {}

	private final List<Goal> goals = new ArrayList<>();

	public List<Goal> all() {
		return List.copyOf(goals);
	}

	public boolean add(String text) {
		return add(text, name -> null);
	}

	public boolean add(String text, Function<String, String> idOf) {
		return add(text, idOf, name -> null);
	}

	public boolean add(String text, Function<String, String> idOf, Function<String, String> familyOf) {
		String t = text == null ? "" : text.replaceAll("§.", "").strip();
		if (t.isEmpty() || goals.size() >= MAX) return false;
		if (t.length() > 60) t = t.substring(0, 60);
		boolean kills = KILLS.matcher(t).find(), bestiary = !kills && BESTIARY.matcher(t).find(),
				collection = !kills && !bestiary && COLLECTION.matcher(t).find();
		Pattern word = kills ? KILLS : bestiary ? BESTIARY : COLLECTION;
		String body = word.matcher(t).replaceAll(" ").strip();
		Goal goal = kills ? killGoal(t, body, familyOf) : bestiary ? bestiaryGoal(t, body, familyOf) : itemGoal(t, body, collection, idOf);
		goals.add(goal != null && goal.tracked() ? goal : new Goal(t, false, null, 0, false));
		return true;
	}

	private static Goal itemGoal(String text, String body, boolean collection, Function<String, String> idOf) {
		String id = null;
		long amount = 0;
		Matcher lead = LEADING.matcher(body), trail = TRAILING.matcher(body);
		if (lead.matches()) {
			id = idOf.apply(lead.group(2).strip());
			amount = amount(lead.group(1));
		}
		if (id == null && trail.matches()) {
			id = idOf.apply(trail.group(1).strip());
			amount = amount(trail.group(2));
		}
		if (id == null && collection) {
			id = idOf.apply(body);
			amount = 0;
		}
		return new Goal(text, false, id, amount, collection);
	}

	private static Goal killGoal(String text, String body, Function<String, String> familyOf) {
		Counted c = counted(body);
		if (c == null || c.amount() <= 0) return null;
		String family = familyOf.apply(c.name());
		return new Goal(text, false, null, c.amount(), false, family != null ? family : c.name(), false, 0);
	}

	private static Goal bestiaryGoal(String text, String body, Function<String, String> familyOf) {
		Counted c = counted(body);
		String family = c == null ? null : familyOf.apply(c.name());
		long amount = family == null ? 0 : c.amount();
		if (family == null) family = familyOf.apply(body);
		return family == null ? null : new Goal(text, false, null, amount, false, family, true, 0);
	}

	private static Counted counted(String body) {
		Matcher lead = LEADING.matcher(body);
		if (lead.matches()) return new Counted(lead.group(2).strip(), amount(lead.group(1)));
		Matcher trail = TRAILING.matcher(body);
		return trail.matches() ? new Counted(trail.group(1).strip(), amount(trail.group(2))) : null;
	}

	public boolean track(String item, String name, long amount, boolean collection) {
		if (item == null || goals.size() >= MAX || (!collection && amount <= 0)) return false;
		String count = amount > 0 ? String.format(Locale.ROOT, "%,d ", amount) : "";
		goals.add(new Goal(cut(count + name + (collection ? " collection" : "")), false, item, Math.max(0, amount), collection));
		return true;
	}

	public boolean trackMob(String mob, long amount, boolean bestiary) {
		if (mob == null || mob.isBlank() || goals.size() >= MAX || (!bestiary && amount <= 0)) return false;
		String count = amount > 0 ? String.format(Locale.ROOT, "%,d ", amount) : "";
		goals.add(new Goal(cut(count + mob.strip() + (bestiary ? " bestiary" : " kills")), false, null, Math.max(0, amount), false, mob.strip(), bestiary, 0));
		return true;
	}

	private static String cut(String text) {
		return text.length() > 60 ? text.substring(0, 60) : text;
	}

	public boolean killed(String name) {
		boolean changed = false;
		for (int i = 0; i < goals.size(); i++) {
			Goal g = goals.get(i);
			if (g.kills() && !g.done() && g.killed() < g.amount() && sameMob(g.mob(), name)) {
				goals.set(i, g.kill());
				changed = true;
			}
		}
		return changed;
	}

	public static boolean sameMob(String target, String name) {
		if (target == null || name == null) return false;
		String t = singular(target);
		return !t.isEmpty() && (" " + singular(name) + " ").contains(" " + t + " ");
	}

	private static String singular(String text) {
		String plain = text.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\d]+", " ").strip();
		if (plain.isEmpty()) return "";
		return Arrays.stream(plain.split(" ")).map(w -> w.matches(".+(ch|sh|x)es") ? w.substring(0, w.length() - 2)
				: w.length() > 3 && w.endsWith("s") && !w.endsWith("ss") ? w.substring(0, w.length() - 1) : w).collect(Collectors.joining(" "));
	}

	public boolean move(int number, int delta) {
		int to = number - 1 + delta;
		if (number < 1 || number > goals.size() || to < 0 || to >= goals.size()) return false;
		goals.add(to, goals.remove(number - 1));
		return true;
	}

	public static long amount(String text) {
		String t = text.replace(",", "").toLowerCase(Locale.ROOT);
		long mult = t.endsWith("k") ? 1_000 : t.endsWith("m") ? 1_000_000 : 1;
		if (mult > 1) t = t.substring(0, t.length() - 1);
		try {
			return Math.round(Double.parseDouble(t) * mult);
		} catch (NumberFormatException e) {
			return 0;
		}
	}

	public boolean toggle(int number) {
		if (number < 1 || number > goals.size()) return false;
		goals.set(number - 1, goals.get(number - 1).toggled());
		return true;
	}

	public boolean remove(int number) {
		if (number < 1 || number > goals.size()) return false;
		goals.remove(number - 1);
		return true;
	}

	public int clearDone(Tracker t) {
		int before = goals.size();
		goals.removeIf(g -> g.finished(t));
		return before - goals.size();
	}

	public boolean anyCollection() {
		return goals.stream().anyMatch(g -> g.collection() && !g.done());
	}

	public boolean anyBestiary() {
		return goals.stream().anyMatch(g -> g.bestiary() && !g.done());
	}

	public boolean anyKills() {
		return goals.stream().anyMatch(g -> g.kills() && !g.done() && g.killed() < g.amount());
	}

	public List<String> lines(int max, Tracker t, Function<String, String> nameOf) {
		if (goals.isEmpty()) return List.of();
		long done = goals.stream().filter(g -> g.finished(t)).count();
		List<String> out = new ArrayList<>();
		out.add("§6My Quests §7(" + done + "/" + goals.size() + ")");
		int shown = 0;
		for (Goal g : goals) {
			if (g.finished(t)) continue;
			if (shown++ == max) break;
			out.add("§e• §f" + (g.tracked() ? title(g, nameOf) + " " + progress(g, t) : g.text()));
		}
		if (shown == 0) out.add("§a✔ §7All done");
		return out;
	}

	public static String title(Goal g, Function<String, String> nameOf) {
		if (g.mob() != null) return g.mob() + (g.bestiary() ? " Bestiary" : " Kills");
		return nameOf.apply(g.item()) + (g.collection() ? " Collection" : "");
	}

	public static String progress(Goal g, Tracker t) {
		long have = g.count(t);
		if (!g.allTiers()) return "§7(" + String.format(Locale.ROOT, "%,d/%,d", Math.min(have, g.amount()), g.amount()) + ")";
		long[] tiers = tiersOf(g, t);
		if (tiers.length == 0) return "§7(" + String.format(Locale.ROOT, "%,d", have) + ")";
		int reached = 0;
		while (reached < tiers.length && have >= tiers[reached]) reached++;
		if (reached == tiers.length) return "§aMAX §8" + reached + "/" + tiers.length;
		return roman(reached + 1) + " §7(" + String.format(Locale.ROOT, "%,d/%,d", have, tiers[reached]) + ") §8" + reached + "/" + tiers.length;
	}

	public static float fraction(Goal g, Tracker t) {
		if (!g.tracked()) return g.done() ? 1 : 0;
		long target = g.target(t);
		return target <= 0 ? 0 : Math.min(1f, (float) g.count(t) / target);
	}

	private static long[] tiersOf(Goal g, Tracker t) {
		return g.bestiary() ? t.bestiaryTiers(g.mob()) : t.tiers(g.item());
	}

	private static String roman(int n) {
		return n >= 1 && n <= ROMAN.length ? ROMAN[n - 1] : String.valueOf(n);
	}
}
