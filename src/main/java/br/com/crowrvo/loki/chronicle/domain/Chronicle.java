package br.com.crowrvo.loki.chronicle.domain;

import br.com.crowrvo.loki.chronicle.domain.Durations.Duration;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets.Section;
import com.google.gson.Gson;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Chronicle {
	private static final Gson GSON = new Gson();
	static final long INACTIVE = -1;
	private static final long DAY_MS = 86_400_000L;
	private static final Set<String> KEPT_WIDGETS = Set.of("Commissions", "Forges", "Pity", "Pickaxe Ability", "Powders", "Mining Event");
	private static final Set<String> ACCOUNT = Set.of("Profile", "SB Level", "Bank", "Gems", "Fairy Souls", "Purse", "Piggy", "Bits");
	private static final Pattern FIELD = Pattern.compile("^([A-Za-z' ]+):\\s*(.+)$");
	private static final Pattern DURATION_START = Pattern.compile("\\s\\d+\\s*[dhms]");
	private static final Pattern FORGE = Pattern.compile("^(\\d+)\\)\\s*(.*)$");
	private static final Pattern NON_GOD = Pattern.compile("You have (\\d+) non-god effects?");
	private static final Pattern UNCLAIMED = Pattern.compile("You have (\\d+) unclaimed (achievement|leveling) rewards");
	private static final Pattern BESTIARY = Pattern.compile("You have (\\d+) pending Bestiary Milestones?");

	public record Note(String text, long at) {}

	public record Line(String label, String value) {}

	public record Group(String title, List<Line> lines) {}

	final Map<String, Long> ends = new LinkedHashMap<>();
	final Map<String, String> labels = new LinkedHashMap<>();
	final Map<String, Note> notes = new LinkedHashMap<>();
	final Map<String, List<String>> widgets = new LinkedHashMap<>();
	final Map<String, String> account = new LinkedHashMap<>();

	public static Chronicle fromJson(String json) {
		Chronicle c = GSON.fromJson(json, Chronicle.class);
		return c == null ? new Chronicle() : c;
	}

	public String toJson() {
		return GSON.toJson(this);
	}

	public void readFooter(List<Section> footer, long now) {
		for (Section s : footer) {
			if (s.is("Cookie Buff")) {
				String text = plain(String.join(" ", s.lines()));
				if (text.contains("Not active")) ends.put("cookie", INACTIVE);
				else setEnd("cookie", Durations.parse(text), now);
			} else if (s.is("Active Effects")) {
				readEffects(s.lines(), now);
			}
		}
	}

	private void readEffects(List<String> lines, long now) {
		boolean god = false;
		Set<String> listed = new HashSet<>();
		notes.remove("effects");
		for (String line : lines) {
			String text = plain(line).strip();
			Matcher count = NON_GOD.matcher(text);
			if (count.find()) {
				notes.put("effects", new Note(count.group(1), now));
				continue;
			}
			Duration d = Durations.parse(text);
			if (d == null) continue;
			if (text.contains("God Potion")) {
				god = true;
				setEnd("god", d, now);
				continue;
			}
			String name = text.substring(0, nameEnd(text)).strip();
			if (name.isEmpty()) continue;
			String key = "effect:" + name;
			listed.add(key);
			labels.put(key, "§d" + name);
			setEnd(key, d, now);
		}
		if (!god) ends.remove("god");
		ends.keySet().removeIf(k -> k.startsWith("effect:") && !listed.contains(k));
		labels.keySet().removeIf(k -> k.startsWith("effect:") && !listed.contains(k));
	}

	private static int nameEnd(String text) {
		Matcher m = DURATION_START.matcher(text);
		return m.find() ? m.start() : text.length();
	}

	public void readTab(List<Section> tab, long now) {
		if (tab.isEmpty()) return;
		Map<String, String> fields = new LinkedHashMap<>();
		for (Section s : tab) {
			fields.putIfAbsent(s.title(), s.lines().isEmpty() ? s.value() : s.lines().getFirst());
			for (String line : s.lines()) {
				Matcher m = FIELD.matcher(plain(line).strip());
				if (m.matches()) fields.putIfAbsent(m.group(1).strip(), valuePart(line));
			}
			if (KEPT_WIDGETS.contains(s.title())) {
				List<String> body = new ArrayList<>(s.lines());
				if (s.title().equals("Mining Event") && body.isEmpty()) body.add(s.value());
				widgets.put(s.title(), body);
			}
			if (s.is("Forges")) readForges(s.lines(), now);
			if (s.is("Pests")) {
				for (String line : s.lines()) {
					String text = plain(line).strip();
					if (text.startsWith("Spray:")) gardenTimer("garden:spray", text, now);
					else if (text.startsWith("Repellent:")) gardenTimer("garden:repellent", text, now);
					else if (text.startsWith("Cooldown:")) gardenTimer("garden:pests", text, now);
				}
			}
			if (s.is("Visitors")) {
				for (String line : s.lines()) {
					String text = plain(line).strip();
					if (text.startsWith("Next Visitor:")) gardenTimer("garden:visitor", text, now);
				}
			}
			if (s.title().startsWith("Next Visitor")) gardenTimer("garden:visitor", plain(s.value()), now);
			if (s.is("Event")) {
				labels.put("event", s.value());
				for (String line : s.lines()) {
					String text = plain(line);
					if (text.contains("Ends In") || text.contains("Starts In")) setEnd("event", Durations.parse(text), now);
				}
			}
		}
		for (String key : ACCOUNT) if (fields.containsKey(key)) account.put(key, fields.get(key));
		String cookie = fields.get("Cookie Buff");
		if (cookie != null) {
			String text = plain(cookie);
			if (text.toUpperCase().contains("INACTIVE") || text.contains("Not active")) ends.put("cookie", INACTIVE);
			else setEnd("cookie", Durations.parse(text), now);
		}
		String interest = fields.get("Interest");
		if (interest != null) {
			setEnd("interest", Durations.parse(plain(interest)), now);
			Matcher amount = Pattern.compile("\\(([^)]+)\\)").matcher(plain(interest));
			if (amount.find()) notes.put("interest", new Note(amount.group(1), now));
		}
	}

	private void readForges(List<String> lines, long now) {
		for (String line : lines) {
			Matcher m = FORGE.matcher(plain(line).strip());
			if (!m.matches()) continue;
			String key = "forge:" + m.group(1), rest = m.group(2);
			if (rest.contains("EMPTY") || rest.contains("Locked")) {
				ends.remove(key);
				labels.remove(key);
				continue;
			}
			Duration d = Durations.parse(rest);
			String name = rest.substring(0, nameEnd(rest)).replace("Ready!", "").replace(":", "").strip();
			labels.put(key, name);
			if (d != null) setEnd(key, d, now);
			else if (rest.contains("Ready")) ends.put(key, now);
		}
	}

	public void readSidebar(Map<String, String> currencies) {
		for (var e : currencies.entrySet()) if (ACCOUNT.contains(e.getKey())) account.put(e.getKey(), e.getValue());
	}

	public void readChat(String legacy, long now) {
		String text = plain(legacy).strip();
		if (text.startsWith("New buff:")) notes.put("lottery", new Note(text.substring(9).strip(), now));
		else if (text.startsWith("HOLIDAYS!")) notes.put("holidays", new Note(text.substring(9).strip(), now));
		else if (text.contains("Advent Calendar reward")) notes.put("pending:Advent Calendar", new Note("1", now));
		else if (text.contains("haven't claimed your Holidays Rewards")) notes.put("pending:Holidays Rewards", new Note("1", now));
		Matcher m = UNCLAIMED.matcher(text);
		if (m.find()) notes.put("pending:" + (m.group(2).equals("leveling") ? "Leveling rewards" : "Achievement rewards"), new Note(m.group(1), now));
		m = BESTIARY.matcher(text);
		if (m.find()) notes.put("pending:Bestiary milestones", new Note(m.group(1), now));
	}

	private void gardenTimer(String key, String text, long now) {
		Duration d = Durations.parse(text.substring(text.indexOf(':') + 1));
		if (d == null) ends.remove(key);
		else setEnd(key, d, now);
	}

	private void setEnd(String key, Duration d, long now) {
		if (d == null) return;
		long end = now + d.seconds() * 1000;
		Long old = ends.get(key);
		if (old == null || old <= 0 || Math.abs(old - end) > d.precision() * 1000) ends.put(key, end);
	}

	public List<String> due(long now, Set<String> told) {
		List<String> out = new ArrayList<>();
		told.retainAll(ends.keySet());
		for (var e : ends.entrySet()) {
			String key = e.getKey();
			String what = alert(key);
			if (what == null) continue;
			if (e.getValue() > now) told.remove(key);
			else if (e.getValue() > 0 && told.add(key)) out.add(what);
		}
		return out;
	}

	private static final String[][] GARDEN_TIMERS = {
			{"garden:spray", "§aGarden spray", "§8worn off"},
			{"garden:repellent", "§aPest repellent", "§8worn off"},
			{"garden:pests", "§aNext pest", "§eready"},
			{"garden:visitor", "§aNext visitor", "§earrived"}};

	private String alert(String key) {
		if (key.equals("cookie")) return "§dBooster Cookie §7ran out";
		if (key.equals("god")) return "§cGod Potion §7ran out";
		if (key.startsWith("effect:")) return labels.getOrDefault(key, "§d" + key.substring(7)) + " §7ran out";
		if (key.startsWith("forge:")) return "§7Forge " + key.substring(6) + ": §f" + labels.getOrDefault(key, "item") + " §ais ready";
		if (key.equals("garden:spray")) return "§aGarden §7spray wore off";
		if (key.equals("garden:repellent")) return "§aGarden §7pest repellent wore off";
		if (key.equals("garden:visitor")) return "§aGarden §7a new visitor arrived";
		return null;
	}

	public List<Group> view(long now) {
		List<Group> out = new ArrayList<>();

		List<Line> buffs = new ArrayList<>();
		Long cookie = ends.get("cookie");
		buffs.add(new Line("§dBooster Cookie", cookie == null ? "§8needs Cookie Buff in §e/widgets" : cookie == INACTIVE || cookie <= now ? "§cNot active" : left(cookie, now)));
		Long god = ends.get("god");
		if (god != null && god > now) buffs.add(new Line("§cGod Potion", left(god, now)));
		for (var e : ends.entrySet()) {
			if (!e.getKey().startsWith("effect:") || e.getValue() <= now) continue;
			buffs.add(new Line(labels.getOrDefault(e.getKey(), e.getKey().substring(7)), left(e.getValue(), now)));
		}
		Note effects = notes.get("effects");
		if (effects != null) buffs.add(new Line("§7Other effects", "§e" + effects.text() + " §8/effects"));
		Note lottery = notes.get("lottery");
		if (lottery != null && now - lottery.at() < DAY_MS) buffs.add(new Line("§2Lottery", "§f" + lottery.text()));
		Note holidays = notes.get("holidays");
		if (holidays != null && now - holidays.at() < DAY_MS) buffs.add(new Line("§6Holidays", "§b" + holidays.text()));
		out.add(new Group("Blessings", buffs));

		List<Line> timers = new ArrayList<>();
		Long event = ends.get("event");
		if (event != null && event > now) timers.add(new Line("§e" + labels.getOrDefault("event", "Event"), left(event, now)));
		Long interest = ends.get("interest");
		if (interest != null && interest > now) {
			Note amount = notes.get("interest");
			timers.add(new Line("§6Bank interest" + (amount != null ? " §8(" + amount.text() + ")" : ""), left(interest, now)));
		}
		int busy = 0;
		for (var e : ends.entrySet()) {
			if (!e.getKey().startsWith("forge:")) continue;
			busy++;
			String name = labels.getOrDefault(e.getKey(), "Forge " + e.getKey().substring(6));
			timers.add(new Line("§7Forge " + e.getKey().substring(6) + " §f" + name, e.getValue() <= now ? "§aReady" : left(e.getValue(), now)));
		}
		if (busy == 0 && widgets.containsKey("Forges")) timers.add(new Line("§7Forge", "§8all empty"));
		for (String title : List.of("Commissions", "Pity", "Pickaxe Ability", "Mining Event")) {
			List<String> lines = widgets.get(title);
			if (lines == null || lines.isEmpty()) continue;
			timers.add(new Line("§e" + title, ""));
			for (String l : lines) timers.add(fieldLine(l));
		}
		for (String[] g : GARDEN_TIMERS) {
			Long end = ends.get(g[0]);
			if (end != null) timers.add(new Line(g[1], end <= now ? g[2] : left(end, now)));
		}
		if (!timers.isEmpty()) out.add(new Group("Dailies & timers", timers));

		List<Line> pending = new ArrayList<>();
		for (var e : notes.entrySet()) {
			if (!e.getKey().startsWith("pending:") || now - e.getValue().at() > DAY_MS) continue;
			String count = e.getValue().text();
			pending.add(new Line("§a" + e.getKey().substring(8), count.equals("1") ? "§eclaim" : "§e" + count));
		}
		if (!pending.isEmpty()) out.add(new Group("To claim", pending));

		List<Line> acc = new ArrayList<>();
		for (String key : List.of("Profile", "SB Level", "Purse", "Piggy", "Bank", "Bits", "Gems", "Fairy Souls")) {
			String v = account.get(key);
			if (v != null) acc.add(new Line("§7" + key, v));
		}
		List<String> powders = widgets.get("Powders");
		if (powders != null) for (String l : powders) acc.add(fieldLine(l));
		if (!acc.isEmpty()) out.add(new Group("Account", acc));
		return out;
	}

	private static Line fieldLine(String legacy) {
		Matcher m = FIELD.matcher(plain(legacy).strip());
		if (!m.matches()) return new Line(legacy.strip(), "");
		return new Line("§7" + m.group(1).strip(), valuePart(legacy));
	}

	private static String valuePart(String legacy) {
		int i = legacy.indexOf(':');
		return i < 0 ? legacy : legacy.substring(i + 1).strip();
	}

	private static String left(long end, long now) {
		long s = (end - now) / 1000;
		return (s < 600 ? "§c" : s < 3600 ? "§e" : "§a") + Durations.format(s);
	}

	private static String plain(String legacy) {
		return TabWidgets.strip(legacy);
	}
}
