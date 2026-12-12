package br.com.crowrvo.loki.hall.domain;

import com.google.gson.Gson;

import java.util.LinkedHashMap;
import java.util.Map;

public final class HallSnapshot {
	private static final Gson GSON = new Gson();

	public long seenAt;
	public Map<String, HallPreview> previews = new LinkedHashMap<>();

	public HallPreview preview(HallEntry e) {
		return previews.getOrDefault(e.id(), HallPreview.NONE);
	}

	public boolean update(Map<HallEntry, HallPreview> live, long now) {
		Map<String, HallPreview> next = new LinkedHashMap<>();
		live.forEach((e, p) -> {
			if (p.has()) next.put(e.id(), p);
		});
		seenAt = now;
		if (next.equals(previews)) return false;
		previews = next;
		return true;
	}

	public String toJson() {
		return GSON.toJson(this);
	}

	public static HallSnapshot fromJson(String json) {
		HallSnapshot s = GSON.fromJson(json, HallSnapshot.class);
		if (s == null) return new HallSnapshot();
		if (s.previews == null) s.previews = new LinkedHashMap<>();
		s.previews.replaceAll((k, p) -> p.timers() == null || p.stats() == null ? HallPreview.NONE : p);
		return s;
	}
}
