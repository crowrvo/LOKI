package br.com.crowrvo.loki.codex.ui;

import br.com.crowrvo.loki.codex.domain.NeuData.Recipe;
import br.com.crowrvo.loki.codex.domain.NeuData.Type;
import br.com.crowrvo.loki.codex.domain.Unlocks;
import br.com.crowrvo.loki.codex.infra.NeuRepo;
import br.com.crowrvo.loki.prices.domain.Prices;
import br.com.crowrvo.loki.quests.infra.CollectionTracker;
import br.com.crowrvo.loki.viewer.domain.Collections;

import java.util.List;

public final class UnlockLines {
	public static List<String> of(Recipe r) {
		if (r == null || r.type() != Type.CRAFTING) return List.of();
		return Unlocks.parse(r.extra()).stream().map(UnlockLines::line).toList();
	}

	private static String line(Unlocks.Need n) {
		CollectionTracker.wantProfile();
		if (n.kind() == Unlocks.Kind.HOTM) return level(n, CollectionTracker.hotm(), "tier");
		if (n.kind() == Unlocks.Kind.SLAYER) return level(n, CollectionTracker.slayer(n.name().split(" ")[0].toLowerCase(java.util.Locale.ROOT)), "level");
		if (n.kind() != Unlocks.Kind.COLLECTION) return "§7• " + n.label();
		String id = CollectionTracker.idByCollectionName(n.name());
		Collections.Item c = id == null ? null : CollectionTracker.collection(id);
		long have = id == null ? 0 : CollectionTracker.count(id);
		if (c == null || n.level() < 1 || n.level() > c.tiers().length) return "§7• " + n.label() + " collection";
		long need = c.tiers()[n.level() - 1];
		if (have >= need) return "§a✔ " + n.label() + " collection";
		if (have <= 0) return "§e? " + n.label() + " collection §8(open /collection)";
		return "§c✖ " + n.label() + " collection §7" + amount(have) + "/" + amount(need);
	}

	public static String stepLock(String id) {
		return NeuRepo.CODEX.recipes(id).stream().filter(r -> r.type() == Type.CRAFTING).findFirst()
				.map(r -> of(r).stream().filter(l -> !l.startsWith("§a")).findFirst().map(l -> " " + l.replaceFirst(" collection.*$", "")).orElse("")).orElse("");
	}

	private static String level(Unlocks.Need n, Integer have, String word) {
		if (have == null) return "§e? " + n.label();
		return have >= n.level() ? "§a✔ " + n.label() : "§c✖ " + n.label() + " §7(" + word + " " + have + ")";
	}

	public static boolean locked(List<String> lines) {
		return lines.stream().anyMatch(l -> l.startsWith("§c✖"));
	}

	private static String amount(long n) {
		return n < 10_000 ? String.format(java.util.Locale.ROOT, "%,d", n) : Prices.coins(n);
	}

	private UnlockLines() {}
}
