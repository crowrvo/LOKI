package br.com.crowrvo.loki.hall.domain;

import java.util.ArrayDeque;

public record MirrorGlass(int x, int y, int w, int h, boolean[] mask) {
	public static final MirrorGlass NONE = new MirrorGlass(0, 0, 0, 0, new boolean[0]);

	public interface Pixels {
		boolean opaque(int x, int y);
	}

	public static MirrorGlass of(int width, int height, Pixels pixels) {
		boolean[] outside = new boolean[width * height];
		ArrayDeque<int[]> queue = new ArrayDeque<>();
		for (int x = 0; x < width; x++) {
			seed(queue, outside, pixels, width, x, 0);
			seed(queue, outside, pixels, width, x, height - 1);
		}
		for (int y = 0; y < height; y++) {
			seed(queue, outside, pixels, width, 0, y);
			seed(queue, outside, pixels, width, width - 1, y);
		}
		while (!queue.isEmpty()) {
			int[] p = queue.poll();
			for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
				int nx = p[0] + d[0], ny = p[1] + d[1];
				if (nx >= 0 && ny >= 0 && nx < width && ny < height) seed(queue, outside, pixels, width, nx, ny);
			}
		}
		int x0 = width, y0 = height, x1 = -1, y1 = -1;
		for (int y = 0; y < height; y++) for (int x = 0; x < width; x++) {
			if (outside[y * width + x] || pixels.opaque(x, y)) continue;
			x0 = Math.min(x0, x); y0 = Math.min(y0, y); x1 = Math.max(x1, x); y1 = Math.max(y1, y);
		}
		if (x1 < 0) return NONE;
		int w = x1 - x0 + 1, h = y1 - y0 + 1;
		boolean[] mask = new boolean[w * h];
		for (int y = 0; y < h; y++) for (int x = 0; x < w; x++)
			mask[y * w + x] = !outside[(y0 + y) * width + x0 + x] && !pixels.opaque(x0 + x, y0 + y);
		return new MirrorGlass(x0, y0, w, h, mask);
	}

	private static void seed(ArrayDeque<int[]> queue, boolean[] outside, Pixels pixels, int width, int x, int y) {
		if (outside[y * width + x] || pixels.opaque(x, y)) return;
		outside[y * width + x] = true;
		queue.add(new int[]{x, y});
	}

	public boolean glass(int gx, int gy) {
		return gx >= 0 && gy >= 0 && gx < w && gy < h && mask[gy * w + gx];
	}

	public boolean rim(int gx, int gy) {
		return glass(gx, gy) && (!glass(gx - 1, gy) || !glass(gx + 1, gy) || !glass(gx, gy - 1) || !glass(gx, gy + 1));
	}
}
