package br.com.crowrvo.loki.stash.infra;

import br.com.crowrvo.loki.codex.domain.Codex;
import br.com.crowrvo.loki.codex.domain.NeuData.Recipe;
import br.com.crowrvo.loki.prices.infra.PriceRepo;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToLongFunction;

public final class Plans {
	private static final long FRESH_MS = 500;

	private record Key(Recipe recipe, long times, boolean counting) {
		@Override
		public boolean equals(Object o) {
			return o instanceof Key k && k.recipe == recipe && k.times == times && k.counting == counting;
		}

		@Override
		public int hashCode() {
			return 31 * (31 * System.identityHashCode(recipe) + Long.hashCode(times)) + (counting ? 1 : 0);
		}
	}

	private static final Map<Key, Codex.Plan> PLANS = new HashMap<>();
	private static final Map<Key, List<Codex.Node>> TREES = new HashMap<>();
	private static final Map<Key, Double> FINISH = new HashMap<>();
	private static List<Codex.Need> shared;
	private static long clearedAt;

	public static Codex.Plan plan(Codex codex, Recipe r, long times) {
		return fresh(PLANS).computeIfAbsent(new Key(r, times, true), k -> codex.plan(r, times, StashTracker::owned));
	}

	public static List<Codex.Node> tree(Codex codex, Recipe r, long times, boolean counting) {
		return fresh(TREES).computeIfAbsent(new Key(r, times, counting), k -> codex.tree(r, times, owned(counting)));
	}

	public static double finish(Codex codex, Recipe r, long times, boolean counting) {
		List<Codex.Node> tree = tree(codex, r, times, counting);
		return FINISH.computeIfAbsent(new Key(r, times, counting), k -> Codex.finish(tree, PriceRepo::cost));
	}

	public static List<Codex.Need> shared(Codex codex) {
		fresh(PLANS);
		if (shared == null) shared = StashTracker.shared(codex);
		return shared;
	}

	public static void forget() {
		clearedAt = 0;
	}

	private static <V> Map<Key, V> fresh(Map<Key, V> map) {
		long now = System.currentTimeMillis();
		if (now - clearedAt > FRESH_MS) {
			PLANS.clear();
			TREES.clear();
			FINISH.clear();
			shared = null;
			clearedAt = now;
		}
		return map;
	}

	private static ToLongFunction<String> owned(boolean counting) {
		return counting ? StashTracker::owned : id -> 0;
	}

	private Plans() {}
}
