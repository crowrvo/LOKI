package br.com.crowrvo.loki.rift.domain;

public final class MotesSession {
	private static final long IDLE_MS = 5 * 60_000, MIN_MS = 60_000;

	private long base = -1, last = -1, startedAt, changedAt;

	public void update(long value, long now) {
		if (value < 0) return;
		boolean idle = last >= 0 && now - changedAt > IDLE_MS;
		if (last < 0 || value < last || idle && value != last) {
			base = value;
			startedAt = now;
		}
		if (last < 0 || value != last) changedAt = now;
		last = value;
	}

	public double perHour(long now) {
		if (base < 0 || last <= base) return 0;
		long end = now - changedAt > IDLE_MS ? changedAt : now;
		long elapsed = end - startedAt;
		return elapsed < MIN_MS ? 0 : (last - base) * 3_600_000.0 / elapsed;
	}

	public long gained() {
		return base < 0 ? 0 : Math.max(0, last - base);
	}

	public long current() {
		return last;
	}

	public void reset() {
		base = last = -1;
	}
}
