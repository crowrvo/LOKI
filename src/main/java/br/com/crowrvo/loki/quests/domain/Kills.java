package br.com.crowrvo.loki.quests.domain;

import br.com.crowrvo.loki.nameplates.domain.MobTag;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public final class Kills {
	private static final long HIT_MS = 6_000, GONE_MS = 1_500;

	private record Mark(String name, long hitAt) {}

	private final Map<Integer, Mark> marks = new HashMap<>();

	public void hit(int id, MobTag tag, long now) {
		if (tag != null && !tag.dead()) marks.put(id, new Mark(tag.name(), now));
	}

	public Set<Integer> watched() {
		return Set.copyOf(marks.keySet());
	}

	public String seen(int id, MobTag tag, boolean dying, long now) {
		Mark m = marks.get(id);
		if (m == null) return null;
		if (dying || tag != null && tag.dead()) {
			marks.remove(id);
			return m.name();
		}
		if (now - m.hitAt() > HIT_MS) marks.remove(id);
		return null;
	}

	public String gone(int id, long now) {
		Mark m = marks.remove(id);
		return m != null && now - m.hitAt() <= GONE_MS ? m.name() : null;
	}

	public void clear() {
		marks.clear();
	}
}
