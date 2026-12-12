package br.com.crowrvo.loki.viewer.domain;

public final class SkyLevels {
	public record Level(double xp, int level, double progress, int cap) {
		public boolean maxed() {
			return level >= cap;
		}

		public double exact() {
			return level + progress;
		}
	}

	static final long[] SKILL = {50, 125, 200, 300, 500, 750, 1000, 1500, 2000, 3500, 5000, 7500, 10000, 15000, 20000, 30000, 50000,
			75000, 100000, 200000, 300000, 400000, 500000, 600000, 700000, 800000, 900000, 1000000, 1100000, 1200000, 1300000, 1400000,
			1500000, 1600000, 1700000, 1800000, 1900000, 2000000, 2100000, 2200000, 2300000, 2400000, 2500000, 2600000, 2750000, 2900000,
			3100000, 3400000, 3700000, 4000000, 4300000, 4600000, 4900000, 5200000, 5500000, 5800000, 6100000, 6400000, 6700000, 7000000};
	static final long[] RUNECRAFTING = {50, 100, 125, 160, 200, 250, 315, 400, 500, 625, 785, 1000, 1250, 1600, 2000, 2465, 3125, 4000,
			5000, 6200, 7800, 9800, 12200, 15300, 19050};
	static final long[] SOCIAL = {50, 100, 150, 250, 500, 750, 1000, 1250, 1500, 2000, 2500, 3000, 3750, 4500, 6000, 8000, 10000,
			12500, 15000, 20000, 25000, 30000, 35000, 40000, 50000};
	static final long[] CATACOMBS = {50, 75, 110, 160, 230, 330, 470, 670, 950, 1340, 1890, 2665, 3760, 5260, 7380, 10300, 14400,
			20000, 27600, 38000, 52500, 71500, 97000, 132000, 180000, 243000, 328000, 445000, 600000, 800000, 1065000, 1410000, 1900000,
			2500000, 3300000, 4300000, 5600000, 7200000, 9200000, 12000000, 15000000, 19000000, 24000000, 30000000, 38000000, 48000000,
			60000000, 75000000, 93000000, 116250000};
	static final long CATACOMBS_OVERFLOW = 200_000_000L;

	static final long[] SLAYER = {5, 15, 200, 1000, 5000, 20000, 100000, 400000, 1000000};
	static final long[] SLAYER_SPIDER = {5, 25, 200, 1000, 5000, 20000, 100000, 400000, 1000000};
	static final long[] SLAYER_HIGH = {10, 30, 250, 1500, 5000, 20000, 100000, 400000, 1000000};
	static final long[] SLAYER_VAMPIRE = {20, 75, 240, 840, 2400};

	public static Level skill(String skill, double xp) {
		return switch (skill) {
			case "Runecrafting" -> perLevel(xp, RUNECRAFTING, 25);
			case "Social" -> perLevel(xp, SOCIAL, 25);
			case "Fishing", "Alchemy", "Carpentry" -> perLevel(xp, SKILL, 50);
			case "Foraging" -> perLevel(xp, SKILL, 54);
			default -> perLevel(xp, SKILL, 60);
		};
	}

	public static Level catacombs(double xp) {
		Level base = perLevel(xp, CATACOMBS, 50);
		if (!base.maxed()) return base;
		double over = xp - sum(CATACOMBS);
		int extra = (int) (over / CATACOMBS_OVERFLOW);
		return new Level(xp, 50 + extra, over % CATACOMBS_OVERFLOW / CATACOMBS_OVERFLOW, 50);
	}

	private static final long[] HOTM = {0, 3_000, 12_000, 37_000, 97_000, 197_000, 347_000, 557_000, 847_000, 1_247_000};

	public static int hotm(double xp) {
		int tier = 0;
		while (tier < HOTM.length && xp >= HOTM[tier]) tier++;
		return xp <= 0 ? 0 : tier;
	}

	public static Level slayer(String boss, double xp) {
		long[] table = switch (boss) {
			case "spider" -> SLAYER_SPIDER;
			case "wolf", "enderman", "blaze" -> SLAYER_HIGH;
			case "vampire" -> SLAYER_VAMPIRE;
			default -> SLAYER;
		};
		int level = 0;
		while (level < table.length && xp >= table[level]) level++;
		if (level == table.length) return new Level(xp, level, 0, table.length);
		long from = level == 0 ? 0 : table[level - 1];
		return new Level(xp, level, (xp - from) / (table[level] - from), table.length);
	}

	static Level perLevel(double xp, long[] costs, int cap) {
		double left = xp;
		int max = Math.min(cap, costs.length);
		for (int level = 0; level < max; level++) {
			if (left < costs[level]) return new Level(xp, level, left / costs[level], cap);
			left -= costs[level];
		}
		return new Level(xp, max, 0, cap);
	}

	private static long sum(long[] costs) {
		long total = 0;
		for (long c : costs) total += c;
		return total;
	}

	private SkyLevels() {}
}
