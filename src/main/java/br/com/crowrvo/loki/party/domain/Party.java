package br.com.crowrvo.loki.party.domain;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Party {
	public enum Role {LEADER, MODERATOR, MEMBER}

	public record Member(String name, char color, Role role) {}

	private static final String PLAYER = "(?:\\[[^\\]]+] )?(\\w{1,16})";
	private static final Pattern JOINED_THEIRS = Pattern.compile("^You have joined " + PLAYER + "'s party!$");
	private static final Pattern PARTYING_WITH = Pattern.compile("^You'll be partying with: (.+)$");
	private static final Pattern JOINED = Pattern.compile("^" + PLAYER + " joined the party\\.$");
	private static final Pattern FINDER_JOINED = Pattern.compile("^Party Finder > (\\w{1,16}) joined the (?:group|dungeon group)! .*$");
	private static final Pattern LEFT = Pattern.compile("^" + PLAYER + " (?:has left the party|has been removed from the party|was removed from your party because they disconnected)\\.?$");
	private static final Pattern FINDER_LEFT = Pattern.compile("^Party Finder > (\\w{1,16}) (?:left|was removed from) the group.*$");
	private static final Pattern DISBANDED = Pattern.compile("^(?:" + PLAYER + " has disbanded the party!|The party was disbanded.*)$");
	private static final Pattern TRANSFERRED = Pattern.compile("^The party was transferred to " + PLAYER + " (?:by|because) .*$");
	private static final Pattern PROMOTED = Pattern.compile("^" + PLAYER + " has promoted " + PLAYER + " to Party (Leader|Moderator)$");
	private static final Pattern DEMOTED = Pattern.compile("^" + PLAYER + " has demoted " + PLAYER + " to Party Member$");
	private static final Pattern SUMMONED = Pattern.compile("^Party Leader, " + PLAYER + ", summoned you to their server\\.$");
	private static final Pattern INVITED = Pattern.compile("^" + PLAYER + " invited " + PLAYER + " to the party! .*$");
	private static final Pattern CHAT = Pattern.compile("^Party > " + PLAYER + ": .*$");
	private static final Pattern LIST_ROLE = Pattern.compile("^Party (Leader|Moderators|Members): (.+)$");
	private static final Pattern LIST_ENTRY = Pattern.compile(PLAYER + " ?●");
	private static final Pattern NAME = Pattern.compile(PLAYER);

	private final Map<String, Member> members = new LinkedHashMap<>();
	private String self;
	private boolean listing;

	public Party(String self) {
		this.self = self;
	}

	public void self(String name) {
		self = name;
	}

	public List<Member> members() {
		List<Member> out = new ArrayList<>();
		members.values().stream().filter(m -> m.role == Role.LEADER).forEach(out::add);
		members.values().stream().filter(m -> m.role == Role.MODERATOR).forEach(out::add);
		members.values().stream().filter(m -> m.role == Role.MEMBER).forEach(out::add);
		return out;
	}

	public List<Member> others() {
		return members().stream().filter(m -> !m.name.equalsIgnoreCase(self)).toList();
	}

	public boolean inParty() {
		return !members.isEmpty();
	}

	public boolean selfLeads() {
		Member me = members.get(key(self));
		return me != null && me.role == Role.LEADER;
	}

	public void clear() {
		members.clear();
	}

	public boolean read(String legacy) {
		String plain = strip(legacy).replaceAll("\\s*\\(x\\d+\\)$", "").strip();
		Matcher m;
		if (plain.startsWith("Party Members (")) {
			members.clear();
			listing = true;
			return true;
		}
		if ((m = LIST_ROLE.matcher(plain)).find()) {
			if (!listing) members.clear();
			Role role = switch (m.group(1)) {
				case "Leader" -> Role.LEADER;
				case "Moderators" -> Role.MODERATOR;
				default -> Role.MEMBER;
			};
			Matcher e = LIST_ENTRY.matcher(m.group(2));
			while (e.find()) put(e.group(1), legacy, role);
			if (role == Role.MEMBER) listing = false;
			return true;
		}
		listing = false;
		if (plain.equals("You left the party.") || plain.startsWith("You are not in a party") || plain.startsWith("You have been kicked from the party")
				|| DISBANDED.matcher(plain).find()) {
			boolean had = !members.isEmpty();
			members.clear();
			return had;
		}
		if ((m = JOINED_THEIRS.matcher(plain)).find()) {
			members.clear();
			put(m.group(1), legacy, Role.LEADER);
			put(self, legacy, Role.MEMBER);
			return true;
		}
		if ((m = PARTYING_WITH.matcher(plain)).find()) {
			for (String part : m.group(1).split(", ")) {
				Matcher n = NAME.matcher(part.strip());
				if (n.find()) put(n.group(1), legacy, null);
			}
			return true;
		}
		if ((m = JOINED.matcher(plain)).find() || (m = FINDER_JOINED.matcher(plain)).find()) {
			if (members.isEmpty() && !m.group(1).equalsIgnoreCase(self)) put(self, legacy, Role.LEADER);
			put(m.group(1), legacy, null);
			return true;
		}
		if ((m = LEFT.matcher(plain)).find() || (m = FINDER_LEFT.matcher(plain)).find()) {
			members.remove(key(m.group(1)));
			if (members.size() == 1 && members.containsKey(key(self))) members.clear();
			return true;
		}
		if ((m = TRANSFERRED.matcher(plain)).find()) {
			put(m.group(1), legacy, Role.LEADER);
			return true;
		}
		if ((m = PROMOTED.matcher(plain)).find()) {
			if (m.group(3).equals("Leader")) members.replaceAll((k, v) -> v.role == Role.LEADER ? new Member(v.name, v.color, Role.MODERATOR) : v);
			put(m.group(2), legacy, m.group(3).equals("Leader") ? Role.LEADER : Role.MODERATOR);
			return true;
		}
		if ((m = DEMOTED.matcher(plain)).find()) {
			put(m.group(2), legacy, Role.MEMBER);
			return true;
		}
		if ((m = SUMMONED.matcher(plain)).find()) {
			put(m.group(1), legacy, Role.LEADER);
			put(self, legacy, null);
			return true;
		}
		if ((m = INVITED.matcher(plain)).find()) {
			put(m.group(1), legacy, null);
			put(self, legacy, null);
			return true;
		}
		if ((m = CHAT.matcher(plain)).find()) {
			if (members.containsKey(key(m.group(1)))) return false;
			put(m.group(1), legacy, null);
			put(self, legacy, null);
			return true;
		}
		return false;
	}

	private void put(String name, String legacy, Role role) {
		if (name == null) return;
		Member old = members.get(key(name));
		Role r = role != null ? role : old != null ? old.role : Role.MEMBER;
		char color = color(legacy, name);
		if (color == 'f' && old != null) color = old.color;
		if (r == Role.LEADER) members.replaceAll((k, v) -> v.role == Role.LEADER && !k.equals(key(name)) ? new Member(v.name, v.color, Role.MEMBER) : v);
		members.put(key(name), new Member(old != null && role == null ? old.name : name, color, r));
	}

	private static String key(String name) {
		return name == null ? "" : name.toLowerCase(Locale.ROOT);
	}

	static char color(String legacy, String name) {
		int at = legacy.indexOf(name);
		char color = 'f';
		for (int i = 0; i + 1 < legacy.length() && i < at; i++) {
			if (legacy.charAt(i) != '§') continue;
			char c = Character.toLowerCase(legacy.charAt(i + 1));
			if ("0123456789abcdef".indexOf(c) >= 0) color = c;
		}
		return color;
	}

	private static String strip(String legacy) {
		return legacy.replaceAll("§x(§[0-9a-fA-F]){6}", "").replaceAll("§.", "");
	}
}
