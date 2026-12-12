package br.com.crowrvo.loki.hall.domain;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public record HallScene(int width, int height, Map<HallEntry, Spot> spots, List<Fire> fires, Rect window, Rect pet,
		int altarX, int altarY, double medallionX, double medallionY, double medallionR, boolean mirror, boolean paintedPet) {
	public record Rect(int x, int y, int w, int h) {
		public boolean contains(double px, double py) {
			return px >= x && py >= y && px < x + w && py < y + h;
		}
	}

	public record Spot(Rect rect, int plateX, int plateY) {
		public boolean plate() {
			return plateX >= 0;
		}
	}

	public enum FireKind {ORANGE, PURPLE}

	public record Fire(Rect rect, FireKind kind) {}

	public record Fit(double scale, int x, int y) {
		public int sx(double px) {
			return x + (int) Math.round(px * scale);
		}

		public int sy(double py) {
			return y + (int) Math.round(py * scale);
		}

		public double px(double screenX) {
			return (screenX - x) / scale;
		}

		public double py(double screenY) {
			return (screenY - y) / scale;
		}
	}

	public static HallScene parse(String json) {
		JsonObject o = JsonParser.parseString(json).getAsJsonObject();
		int[] size = ints(o.getAsJsonArray("size"));
		Map<HallEntry, Spot> spots = new EnumMap<>(HallEntry.class);
		for (var e : o.getAsJsonObject("objects").entrySet()) {
			JsonObject spot = e.getValue().getAsJsonObject();
			int[] plate = spot.has("plate") ? ints(spot.getAsJsonArray("plate")) : new int[] {-1, -1};
			spots.put(HallEntry.valueOf(e.getKey().toUpperCase()), new Spot(rect(spot.getAsJsonArray("rect")), plate[0], plate[1]));
		}
		List<Fire> fires = new ArrayList<>();
		for (var f : o.getAsJsonArray("fires")) {
			JsonObject fire = f.getAsJsonObject();
			fires.add(new Fire(rect(fire.getAsJsonArray("rect")), FireKind.valueOf(fire.get("kind").getAsString().toUpperCase())));
		}
		int[] altar = ints(o.getAsJsonArray("altar"));
		JsonArray m = o.getAsJsonArray("medallion");
		return new HallScene(size[0], size[1], spots, List.copyOf(fires), rect(o.getAsJsonArray("window")), rect(o.getAsJsonArray("pet")),
				altar[0], altar[1], m.get(0).getAsDouble(), m.get(1).getAsDouble(), m.get(2).getAsDouble(),
				!o.has("mirror") || o.get("mirror").getAsBoolean(), !o.has("paintedPet") || o.get("paintedPet").getAsBoolean());
	}

	public Fit fit(int x, int y, int w, int h) {
		double scale = Math.max(w / (double) width, h / (double) height);
		return new Fit(scale, x + (int) ((w - width * scale) / 2), y + (int) ((h - height * scale) / 2));
	}

	public HallEntry at(double px, double py) {
		HallEntry best = null;
		int area = Integer.MAX_VALUE;
		for (var e : spots.entrySet()) {
			Rect r = e.getValue().rect();
			if (r.contains(px, py) && r.w() * r.h() < area) {
				best = e.getKey();
				area = r.w() * r.h();
			}
		}
		return best;
	}

	public static boolean flame(FireKind kind, int argb) {
		int r = argb >> 16 & 255, g = argb >> 8 & 255, b = argb & 255;
		return switch (kind) {
			case ORANGE -> r > 170 && r > g + 15 && b < g && r + g > 280;
			case PURPLE -> b > 140 && r > 100 && g < 140 && b > g + 50;
		};
	}

	public boolean[] mask(int[] px, Fire fire) {
		Rect r = fire.rect();
		boolean[] mask = new boolean[r.w() * r.h()];
		for (int y = 0; y < r.h(); y++) for (int x = 0; x < r.w(); x++) mask[y * r.w() + x] = flame(fire.kind(), px[(r.y() + y) * width + r.x() + x]);
		return mask;
	}

	public int[] palette(int[] px, Fire fire, int steps) {
		boolean[] mask = mask(px, fire);
		Rect r = fire.rect();
		List<Integer> colors = new ArrayList<>();
		for (int y = 0; y < r.h(); y++) for (int x = 0; x < r.w(); x++) if (mask[y * r.w() + x]) colors.add(px[(r.y() + y) * width + r.x() + x]);
		if (colors.isEmpty()) return new int[] {0xFFFF8030};
		colors.sort((a, b) -> Integer.compare(luma(a), luma(b)));
		int[] out = new int[steps];
		for (int i = 0; i < steps; i++) out[i] = colors.get(Math.min(colors.size() - 1, (int) ((i + 0.5) * colors.size() / steps)));
		return out;
	}

	public void quench(int[] px) {
		for (Fire fire : fires) {
			boolean[] mask = mask(px, fire);
			Rect r = fire.rect();
			int dark = ember(palette(px, fire, 8)[0], darkest(px, r, mask));
			for (int y = 0; y < r.h(); y++) for (int x = 0; x < r.w(); x++) if (mask[y * r.w() + x]) px[(r.y() + y) * width + r.x() + x] = dark;
		}
	}

	public void clearPet(int[] px) {
		Rect r = pet;
		for (int y = r.y(); y < r.y() + r.h(); y++) {
			boolean[] fur = new boolean[r.w()];
			for (int x = 0; x < r.w(); x++) fur[x] = fur(px[y * width + r.x() + x]);
			for (int i = 0; i < 2; i++) {
				boolean[] grown = fur.clone();
				for (int x = 0; x < r.w(); x++) if (fur[x]) for (int d = -1; d <= 1; d += 2) if (x + d >= 0 && x + d < r.w()) grown[x + d] = true;
				fur = grown;
			}
			int row = y * width + r.x();
			for (int x = 0; x < r.w(); x++) {
				if (!fur[x]) continue;
				int left = x - 1, right = x + 1;
				while (left >= 0 && fur[left]) left--;
				while (right < r.w() && fur[right]) right++;
				int from = left >= 0 ? left : right < r.w() ? right : -1;
				if (from >= 0) px[row + x] = px[row + from];
			}
		}
	}

	static boolean fur(int argb) {
		int r = argb >> 16 & 255, g = argb >> 8 & 255, b = argb & 255;
		int max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
		return max - min < 34 && max > 62;
	}

	public List<int[]> stars(int[] px) {
		List<int[]> out = new ArrayList<>();
		Rect r = window;
		for (int y = r.y(); y < r.y() + r.h() / 2; y++) for (int x = r.x(); x < r.x() + r.w(); x++) {
			int c = px[y * width + x];
			if (luma(c) > 170 && (c & 255) > 150) out.add(new int[] {x, y});
		}
		return out;
	}

	private static int ember(int flame, int dark) {
		int r = ((flame >> 16 & 255) + (dark >> 16 & 255)) / 2, g = ((flame >> 8 & 255) + (dark >> 8 & 255)) / 2, b = ((flame & 255) + (dark & 255)) / 2;
		return 0xFF000000 | r << 16 | g << 8 | b;
	}

	private int darkest(int[] px, Rect r, boolean[] mask) {
		int best = 0xFF100804, luma = Integer.MAX_VALUE;
		for (int y = 0; y < r.h(); y++) for (int x = 0; x < r.w(); x++) {
			if (mask[y * r.w() + x]) continue;
			int c = px[(r.y() + y) * width + r.x() + x], l = luma(c);
			if (l > 8 && l < luma) {
				luma = l;
				best = c;
			}
		}
		return best;
	}

	public static int luma(int argb) {
		return ((argb >> 16 & 255) * 3 + (argb >> 8 & 255) * 6 + (argb & 255)) / 10;
	}

	private static Rect rect(JsonArray a) {
		int[] v = ints(a);
		return new Rect(v[0], v[1], v[2], v[3]);
	}

	private static int[] ints(JsonArray a) {
		int[] out = new int[a.size()];
		for (int i = 0; i < out.length; i++) out[i] = a.get(i).getAsInt();
		return out;
	}
}
