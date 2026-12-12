package br.com.crowrvo.loki.quests.domain;

import br.com.crowrvo.loki.shared.skyblock.domain.MenuSlot;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Chapters {
	private static final Pattern TITLE = Pattern.compile("^(.+?) ➜ Chapter ([IVXLC]+)$");
	private static final Pattern CHAT_CHAPTER = Pattern.compile("^(.+?) - Chapter ([IVXLC]+)$");
	private static final Map<String, Set<String>> ISLANDS = Map.of(
			"Golemforge", Set.of("Golemforge", "Copper Mine", "Iron Mine", "Gold Mine"));
	private static final Pattern COMMAND = Pattern.compile("^/chapters ([a-z_]+)$");
	private static final Map<String, String> KEYS = Map.of("Golemforge", "golemforge", "Deep Caverns", "caverns",
			"Fishing Outpost", "outpost", "Backwater Bayou", "bayou", "Lotus Atoll", "lotus", "Moonglade Marsh", "moonglade", "Torrhus Canyon", "torrhus");

	public enum State { TODO, CLAIM, DONE }

	public record Task(String name, State state, String hint) {}

	public record Chapter(String island, String number, List<Task> tasks, boolean rewardsClaimed) {
		public int done() {
			return (int) tasks.stream().filter(t -> t.state != State.TODO).count();
		}

		public boolean complete() {
			return !tasks.isEmpty() && done() == tasks.size();
		}

		public boolean finished() {
			return rewardsClaimed && tasks.stream().allMatch(t -> t.state == State.DONE);
		}

		Chapter with(String task, State state) {
			List<Task> out = new ArrayList<>(tasks.size());
			for (Task t : tasks) out.add(t.name.equalsIgnoreCase(task) && t.state == State.TODO ? new Task(t.name, state, t.hint) : t);
			return new Chapter(island, number, out, rewardsClaimed);
		}
	}

	private final Map<String, Chapter> chapters = new LinkedHashMap<>();
	private final Map<String, String> keys = new LinkedHashMap<>();
	private transient int expect;
	private transient String chatIsland, chatNumber;

	public static Chapter read(String title, List<MenuSlot> slots) {
		Matcher m = TITLE.matcher(title.strip());
		if (!m.matches()) return null;
		List<Task> tasks = new ArrayList<>();
		boolean claimed = false;
		for (MenuSlot s : slots) {
			String name = strip(s.name());
			if (name.equals("Completion Rewards")) {
				claimed = s.lore().stream().map(Chapters::strip).anyMatch(l -> l.equals("CLAIMED") || l.startsWith("You already claimed"));
				continue;
			}
			if (s.slot() < 9 || s.slot() >= 45 || !s.item().endsWith("_dye")) continue;
			tasks.add(new Task(name, state(s), hint(s.lore())));
		}
		return new Chapter(m.group(1).strip(), m.group(2), tasks, claimed);
	}

	private static State state(MenuSlot s) {
		boolean claimed = s.lore().stream().map(Chapters::strip).anyMatch(l -> l.equals("CLAIMED"));
		if (claimed) return State.DONE;
		return s.item().equals("lime_dye") || s.name().startsWith("§a") ? State.CLAIM : State.TODO;
	}

	private static String hint(List<String> lore) {
		StringBuilder out = new StringBuilder();
		for (String line : lore) {
			String l = strip(line);
			if (l.isEmpty()) break;
			if (!out.isEmpty()) out.append(' ');
			out.append(l);
		}
		return out.toString().replaceAll("\\p{Co}", "").replaceAll(" {2,}", " ");
	}

	public void put(Chapter chapter) {
		Chapter old = chapters.get(chapter.island());
		if (old != null && roman(old.number()) > roman(chapter.number())) return;
		chapters.remove(chapter.island());
		chapters.put(chapter.island(), chapter);
	}

	public boolean learn(List<MenuSlot> slots) {
		boolean changed = false;
		for (MenuSlot s : slots) {
			if (s.lore().isEmpty()) continue;
			Matcher m = COMMAND.matcher(strip(s.lore().getFirst()));
			String island = strip(s.name());
			if (m.matches() && !island.isEmpty()) changed |= !m.group(1).equals(keys.put(island, m.group(1)));
		}
		return changed;
	}

	public String command(String island) {
		String key = keys.get(island);
		if (key == null) key = KEYS.get(island);
		return key == null ? "chapters" : "chapters " + key;
	}

	public static boolean claimable(Chapter c) {
		return c.tasks().stream().anyMatch(t -> t.state() == State.CLAIM) || c.complete() && !c.rewardsClaimed();
	}

	public boolean chat(String message) {
		boolean changed = false;
		for (String raw : message.split("\n")) {
			String line = strip(raw);
			if (line.isEmpty()) continue;
			if (line.equals("TASK COMPLETE")) {
				expect = 1;
				continue;
			}
			if (expect == 1) {
				Matcher m = CHAT_CHAPTER.matcher(line);
				if (m.matches()) {
					chatIsland = m.group(1).strip();
					chatNumber = m.group(2);
					expect = 2;
				} else expect = 0;
			} else if (expect == 2) {
				expect = 0;
				Chapter c = chapters.get(chatIsland);
				if (c != null && c.number().equals(chatNumber)) {
					Chapter next = c.with(line, State.CLAIM);
					changed |= !next.equals(c);
					chapters.put(chatIsland, next);
				}
			}
		}
		return changed;
	}

	public List<Chapter> shown(String area, boolean everywhere) {
		List<Chapter> out = new ArrayList<>();
		for (Chapter c : chapters.values()) {
			if (c.finished()) continue;
			if (everywhere || ISLANDS.getOrDefault(c.island(), Set.of(c.island())).stream()
					.anyMatch(i -> area != null && area.regionMatches(true, 0, i, 0, i.length()))) out.add(c);
		}
		return out;
	}

	public static List<String> lines(Chapter c, int maxTasks) {
		List<String> out = new ArrayList<>();
		out.add("§6" + c.island() + " §fChapter " + c.number() + " §7(" + c.done() + "/" + c.tasks().size() + ")");
		if (c.complete()) {
			long claims = c.tasks().stream().filter(t -> t.state() == State.CLAIM).count();
			out.add(claims > 0 ? "§a✔ §fClaim " + claims + " task reward" + (claims > 1 ? "s" : "") : "§a✔ §fClaim the chapter rewards");
			return out;
		}
		int shown = 0;
		for (Task t : c.tasks()) {
			if (t.state() == State.DONE) continue;
			if (shown++ == maxTasks) break;
			out.add(t.state() == State.CLAIM ? "§a✔ §7" + t.name() : "§e• §f" + t.name());
		}
		return out;
	}

	static int roman(String r) {
		int total = 0, prev = 0;
		for (int i = r.length() - 1; i >= 0; i--) {
			int v = switch (r.charAt(i)) {
				case 'I' -> 1;
				case 'V' -> 5;
				case 'X' -> 10;
				case 'L' -> 50;
				case 'C' -> 100;
				default -> 0;
			};
			total += v < prev ? -v : v;
			prev = Math.max(prev, v);
		}
		return total;
	}

	private static String strip(String s) {
		return s == null ? "" : s.replaceAll("§.", "").strip();
	}
}
