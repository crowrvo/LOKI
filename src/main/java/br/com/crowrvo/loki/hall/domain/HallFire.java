package br.com.crowrvo.loki.hall.domain;

import java.util.Random;

public final class HallFire {
	public final int w, h;
	public final int[] palette;
	private final int[] heat;
	private final boolean[] allowed;
	private final boolean[] source;
	private final double cooling;
	private final Random random;

	public HallFire(int w, int h, boolean[] mask, int[] palette, long seed) {
		this.w = w;
		this.h = h;
		this.palette = palette;
		this.heat = new int[w * h];
		this.allowed = new boolean[w * h];
		this.source = new boolean[w];
		this.random = new Random(seed);
		int top = h, base = -1;
		int[] lowest = new int[w];
		for (int x = 0; x < w; x++) {
			lowest[x] = -1;
			for (int y = 0; y < h; y++) {
				if (!mask[y * w + x]) continue;
				lowest[x] = y;
				top = Math.min(top, y);
				for (int k = 0; k <= 3 && y - k >= 0; k++) allowed[(y - k) * w + x] = true;
			}
			base = Math.max(base, lowest[x]);
		}
		for (int x = 0; x < w; x++) source[x] = lowest[x] >= 0 && lowest[x] >= base - 3;
		int tall = Math.max(4, h - top);
		cooling = 1.15 * palette.length / tall;
	}

	public void step() {
		for (int y = 0; y < h - 1; y++) {
			for (int x = 0; x < w; x++) {
				int below = heat[(y + 1) * w + x];
				int cool = (int) cooling + (random.nextDouble() < cooling % 1 ? 1 : 0) + (random.nextInt(9) == 0 ? 1 : 0);
				int dx = Math.clamp(x + random.nextInt(3) - 1, 0, w - 1);
				int i = y * w + dx;
				heat[i] = allowed[i] ? Math.max(0, below - cool) : 0;
			}
		}
		int max = palette.length;
		for (int x = 0; x < w; x++) {
			if (!source[x]) continue;
			int bottom = h - 1;
			while (bottom > 0 && !allowed[bottom * w + x]) bottom--;
			heat[bottom * w + x] = random.nextInt(4) == 0 ? max - 2 : max;
		}
	}

	public int color(int x, int y) {
		int v = heat[y * w + x];
		return v <= 0 ? 0 : palette[Math.min(palette.length, v) - 1];
	}

	public boolean burning(int x, int y) {
		return heat[y * w + x] > 0;
	}
}
