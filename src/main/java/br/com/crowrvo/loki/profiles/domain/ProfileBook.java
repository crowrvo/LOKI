package br.com.crowrvo.loki.profiles.domain;

import com.google.gson.Gson;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ProfileBook {
	public static final List<String> CRESTS = List.of("wolf", "raven", "serpent", "axe", "rune", "tree", "longship", "hammer", "eagle", "boar", "sun", "dragon");
	public static final String COLORS = "6ecba9d5f";
	private static final Gson GSON = new Gson();

	public static final class Note {
		public String nick = "";
		public String crest;
		public char color = '6';
		public long seenAt;
		public ProfileCard card;
	}

	public Map<String, Note> notes = new LinkedHashMap<>();

	public Note note(String profile) {
		return notes.computeIfAbsent(profile, p -> {
			Note n = new Note();
			n.crest = CRESTS.get(Math.floorMod(p.hashCode(), CRESTS.size()));
			return n;
		});
	}

	public boolean remember(ProfileCard card) {
		if (card.kind() != ProfileCard.Kind.PROFILE) return false;
		Note n = note(card.name());
		if (card.equals(n.card)) return false;
		n.card = card;
		return true;
	}

	public void cycleCrest(String profile, int step) {
		Note n = note(profile);
		n.crest = CRESTS.get(Math.floorMod(CRESTS.indexOf(n.crest) + step, CRESTS.size()));
	}

	public void cycleColor(String profile, int step) {
		Note n = note(profile);
		n.color = COLORS.charAt(Math.floorMod(COLORS.indexOf(n.color) + step, COLORS.length()));
	}

	public String display(String profile) {
		Note n = notes.get(profile);
		if (n == null || n.nick.isEmpty()) return profile;
		return "§" + n.color + n.nick + " §8(" + profile + ")";
	}

	public String toJson() {
		return GSON.toJson(this);
	}

	public static ProfileBook fromJson(String json) {
		ProfileBook b = GSON.fromJson(json, ProfileBook.class);
		if (b == null) return new ProfileBook();
		if (b.notes == null) b.notes = new LinkedHashMap<>();
		b.notes.values().forEach(n -> {
			if (n.nick == null) n.nick = "";
			if (!CRESTS.contains(n.crest)) n.crest = CRESTS.getFirst();
			if (COLORS.indexOf(n.color) < 0) n.color = '6';
		});
		return b;
	}
}
