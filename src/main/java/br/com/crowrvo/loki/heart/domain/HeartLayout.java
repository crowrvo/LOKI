package br.com.crowrvo.loki.heart.domain;

public record HeartLayout(int colW, int height, int tiers, int[] rowY, int[][] lift, double[] spread) {
	public int width() {
		return 8 * colW;
	}

	public int x(int tier, int col) {
		double s = tier - 1 < spread.length ? spread[tier - 1] : 1;
		return (int) Math.round(4 * colW + (col - 4) * colW * s);
	}

	public int y(int tier) {
		return rowY[tier - 1];
	}

	public int y(int tier, int col) {
		int[] up = tier - 1 < lift.length ? lift[tier - 1] : null;
		return y(tier) - (up == null ? 0 : up[col - 1]);
	}

	public int top(int tier) {
		return tier == tiers ? 0 : (y(tier) - rise(tier) + y(tier + 1)) / 2;
	}

	public int bottom(int tier) {
		return tier == 1 ? height : (y(tier) + y(tier - 1) - rise(tier - 1) + 1) / 2;
	}

	private int rise(int tier) {
		int[] up = tier - 1 < lift.length ? lift[tier - 1] : null;
		int max = 0;
		if (up != null) for (int v : up) max = Math.max(max, v);
		return max;
	}

	public int rowH() {
		int min = Integer.MAX_VALUE;
		for (int t = 1; t < tiers; t++) min = Math.min(min, y(t) - y(t + 1));
		return tiers > 1 ? min : height / 3;
	}

	public int radius() {
		return Math.clamp(Math.min(rowH(), colW) * 2 / 5, 6, 11);
	}

	public static HeartLayout fit(int tiers, int w, int h, HeartArt.Backdrop bg) {
		double s = Math.min(Math.min(w / (double) bg.w(), h / (double) bg.h()), 52 * 8.0 / bg.w());
		int colW = Math.max(1, (int) (bg.w() * s / 8));
		int height = (int) Math.round(bg.h() * s);
		int[] src = bg.rows();
		int[] rowY = new int[tiers];
		for (int t = 0; t < tiers; t++) {
			double y;
			if (src.length == 0) y = bg.h() * (tiers - t - 0.5) / tiers;
			else if (t < src.length) y = src[t];
			else y = src[src.length - 1] - (t - src.length + 1) * (src.length > 1 ? src[src.length - 2] - src[src.length - 1] : 16.0);
			rowY[t] = (int) Math.round(y * s);
		}
		int[][] lift = new int[bg.lift().length][];
		for (int t = 0; t < lift.length; t++) {
			if (bg.lift()[t] == null) continue;
			lift[t] = new int[7];
			for (int c = 0; c < 7; c++) lift[t][c] = (int) Math.round(bg.lift()[t][c] * s);
		}
		double[] spread = new double[tiers];
		for (int t = 0; t < tiers; t++) spread[t] = t < bg.spread().length ? bg.spread()[t] : 1;
		return new HeartLayout(colW, height, tiers, rowY, lift, spread);
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof HeartLayout l && l.colW == colW && l.height == height && l.tiers == tiers
				&& java.util.Arrays.equals(l.rowY, rowY) && java.util.Arrays.deepEquals(l.lift, lift) && java.util.Arrays.equals(l.spread, spread);
	}

	@Override
	public int hashCode() {
		return java.util.Objects.hash(colW, height, tiers, java.util.Arrays.hashCode(rowY));
	}
}
