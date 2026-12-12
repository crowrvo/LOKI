package br.com.crowrvo.loki.heart.domain;

import br.com.crowrvo.loki.heart.domain.HeartPage.Currency;
import br.com.crowrvo.loki.heart.domain.HeartPage.Perk;
import br.com.crowrvo.loki.heart.domain.HeartPage.Tier;
import com.google.gson.Gson;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public final class HeartTree {
	private static final Gson GSON = new Gson();

	private final HeartKind kind;
	private final TreeMap<Integer, Tier> tiers = new TreeMap<>();
	private final TreeMap<Integer, Perk[]> perks = new TreeMap<>();
	private List<Currency> currencies = List.of();
	private int top;
	private final Map<String, Integer> plan = new TreeMap<>();

	public HeartTree(HeartKind kind) {
		this.kind = kind;
	}

	public HeartKind kind() {
		return kind;
	}

	public boolean merge(HeartPage page) {
		boolean changed = false;
		for (Tier t : page.tiers()) {
			Perk[] row = new Perk[HeartPage.COLUMNS];
			for (Perk p : page.perks()) if (p.tier() == t.number()) row[p.col() - 1] = p;
			changed |= !t.equals(tiers.put(t.number(), t)) | !Arrays.equals(row, perks.put(t.number(), row));
		}
		if (!page.currencies().isEmpty() && !page.currencies().equals(currencies)) {
			currencies = page.currencies();
			changed = true;
		}
		int last = page.tiers().stream().mapToInt(Tier::number).max().orElse(0);
		int learned = top;
		if (page.scrollUp() && last >= top) learned = 0;
		else if (!page.scrollUp() && last > 0 && last >= tiers.lastKey()) learned = last;
		if (learned != top) {
			top = learned;
			changed = true;
		}
		return changed;
	}

	public int height() {
		int seen = tiers.isEmpty() ? 0 : tiers.lastKey();
		return Math.max(top > 0 ? top : kind.assumedTiers, seen);
	}

	public boolean topKnown() {
		return top > 0;
	}

	public Tier tier(int number) {
		return tiers.get(number);
	}

	public Perk perk(int tier, int col) {
		Perk[] row = perks.get(tier);
		return row == null || col < 1 || col > HeartPage.COLUMNS ? null : row[col - 1];
	}

	public List<Perk> perks() {
		List<Perk> all = new ArrayList<>();
		for (Perk[] row : perks.values()) for (Perk p : row) if (p != null) all.add(p);
		return all;
	}

	public List<Currency> currencies() {
		return currencies;
	}

	public int plan(Perk p) {
		int now = p.state() == HeartPage.State.LOCKED ? 0 : p.level()[0];
		return Math.max(now, plan.getOrDefault(p.plainName(), 0));
	}

	public boolean planned(Perk p) {
		return plan(p) > (p.state() == HeartPage.State.LOCKED ? 0 : p.level()[0]);
	}

	public void plan(Perk p, int level) {
		if (level <= 0) plan.remove(p.plainName());
		else plan.put(p.plainName(), level);
	}

	public void clearPlan() {
		plan.clear();
	}

	public boolean hasPlan() {
		return perks().stream().anyMatch(this::planned);
	}

	public List<Perk[]> links() {
		List<Perk[]> links = new ArrayList<>();
		for (Perk p : perks()) {
			Perk right = perk(p.tier(), p.col() + 1), up = perk(p.tier() + 1, p.col());
			if (right != null) links.add(new Perk[] {p, right});
			if (up != null) links.add(new Perk[] {p, up});
		}
		return links;
	}

	private record Saved(List<Tier> tiers, List<Perk> perks, List<Currency> currencies, int top, Map<String, Integer> plan) {}

	public String toJson() {
		return GSON.toJson(new Saved(List.copyOf(tiers.values()), perks(), currencies, top, plan));
	}

	public static HeartTree fromJson(HeartKind kind, String json) {
		HeartTree tree = new HeartTree(kind);
		Saved saved = GSON.fromJson(json, Saved.class);
		if (saved == null) return tree;
		if (saved.tiers != null) for (Tier t : saved.tiers) {
			tree.tiers.put(t.number(), t);
			tree.perks.put(t.number(), new Perk[HeartPage.COLUMNS]);
		}
		if (saved.perks != null) for (Perk p : saved.perks) {
			Perk[] row = tree.perks.get(p.tier());
			if (row != null && p.col() >= 1 && p.col() <= HeartPage.COLUMNS) row[p.col() - 1] = p;
		}
		if (saved.currencies != null) tree.currencies = saved.currencies;
		tree.top = saved.top;
		if (saved.plan != null) tree.plan.putAll(saved.plan);
		return tree;
	}
}
