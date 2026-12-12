package br.com.crowrvo.loki.quests.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.hud.ui.InfoHud;
import br.com.crowrvo.loki.quests.domain.Goals;
import br.com.crowrvo.loki.codex.infra.NeuRepo;
import br.com.crowrvo.loki.commands.ui.HypixelCommands;
import br.com.crowrvo.loki.quests.infra.BestiaryTracker;
import br.com.crowrvo.loki.quests.infra.CollectionTracker;
import br.com.crowrvo.loki.quests.infra.GoalBook;
import br.com.crowrvo.loki.quests.infra.KillTracker;
import br.com.crowrvo.loki.quests.infra.MobBook;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.stash.infra.StashTracker;
import br.com.crowrvo.loki.viewer.domain.Bestiary;
import br.com.crowrvo.loki.viewer.domain.Collections;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public final class GoalQuests {
	private static final Pattern AMOUNT = Pattern.compile("^x?\\d[\\d,.]*[kKmM]?x? +");

	public static void register() {
		CollectionTracker.register();
		BestiaryTracker.register();
		KillTracker.register();
		MobBook.register();
		InfoHud.addQuests(() -> {
			Goals g = GoalBook.get();
			if (g == null || !LokiClient.CONFIG.quests.goals) return List.of();
			List<String> lines = g.lines(LokiClient.CONFIG.quests.maxTasks, TRACKER, GoalQuests::name);
			return lines.isEmpty() ? List.of() : List.of(lines);
		});
	}

	static final Goals.Tracker TRACKER = new Goals.Tracker() {
		@Override
		public long count(Goals.Goal goal) {
			if (goal.bestiary()) return BestiaryTracker.count(goal.mob());
			return goal.collection() ? CollectionTracker.count(goal.item()) : StashTracker.owned(goal.item());
		}

		@Override
		public long[] tiers(String id) {
			Collections.Item c = CollectionTracker.collection(id);
			return c == null ? new long[0] : c.tiers();
		}

		@Override
		public long[] bestiaryTiers(String family) {
			return BestiaryTracker.tiers(family);
		}
	};

	static String name(String id) {
		Collections.Item c = CollectionTracker.collection(id);
		return c != null ? c.name() : NeuRepo.CODEX.name(id);
	}

	private static String idOf(String name) {
		String id = NeuRepo.CODEX.idByName(name);
		if (id != null) return id;
		String raw = name.toUpperCase(Locale.ROOT).replace(' ', '_');
		return NeuRepo.CODEX.item(raw) != null ? raw : CollectionTracker.idByCollectionName(name);
	}

	static String familyOf(String name) {
		Bestiary.Family f = BestiaryTracker.family(name);
		return f == null ? null : f.name();
	}

	public static void attach(LiteralArgumentBuilder<FabricClientCommandSource> root) {
		root.then(ClientCommands.literal("quest")
				.executes(ctx -> open())
				.then(ClientCommands.literal("list").executes(GoalQuests::list))
				.then(ClientCommands.literal("add").then(ClientCommands.argument("text", StringArgumentType.greedyString())
						.suggests((c, b) -> suggest(b)).executes(GoalQuests::add)))
				.then(ClientCommands.literal("done").then(number().executes(ctx -> change(ctx, Goals::toggle, "§7Quest toggled."))))
				.then(ClientCommands.literal("remove").then(number().executes(ctx -> change(ctx, Goals::remove, "§7Quest removed."))))
				.then(ClientCommands.literal("clear").executes(ctx -> change(ctx, (g, n) -> g.clearDone(TRACKER) > 0, "§7Finished quests cleared."))));
	}

	private static int open() {
		LokiClient.openScreen(new QuestScreen());
		return 1;
	}

	private static CompletableFuture<Suggestions> suggest(SuggestionsBuilder b) {
		String typed = b.getRemaining();
		Matcher m = AMOUNT.matcher(typed);
		int from = m.find() ? m.end() : 0;
		String rest = typed.substring(from);
		if (!rest.isBlank() && !rest.endsWith(" ")) {
			SuggestionsBuilder end = b.createOffset(b.getStart() + typed.length());
			boolean family = familyOf(rest.strip()) != null;
			if (from > 0 && (family || MobBook.names().contains(rest))) end.suggest(" kills");
			if (family) end.suggest(" bestiary");
			if (idOf(rest.strip()) != null) end.suggest(" collection");
			if (!end.build().isEmpty()) return end.buildFuture();
		}
		SuggestionsBuilder names = b.createOffset(b.getStart() + from);
		String q = names.getRemaining().toLowerCase(Locale.ROOT).strip();
		if (!q.isEmpty()) Stream.concat(BestiaryTracker.families().stream().map(Bestiary.Family::name), MobBook.names().matching(q, 50).stream())
				.filter(n -> n.toLowerCase(Locale.ROOT).startsWith(q)).distinct().limit(50).forEach(names::suggest);
		return HypixelCommands.itemNames(names, "");
	}

	private static int add(CommandContext<FabricClientCommandSource> ctx) {
		Goals g = GoalBook.get();
		if (g == null) return fail(ctx, "§cWait for your SkyBlock profile to load.");
		if (!g.add(StringArgumentType.getString(ctx, "text"), GoalQuests::idOf, GoalQuests::familyOf)) return fail(ctx, "§cNothing changed.");
		GoalBook.save();
		Goals.Goal goal = g.all().getLast();
		String ok = !goal.tracked() ? "§7Quest added. §8(not tracked: use §7<amount> <item>§8, §7<item> collection§8, §7<amount> <mob> kills§8 or §7<mob> bestiary§8)"
				: goal.kills() ? "§7Counting your §f" + goal.mob() + " §7kills from now §8(mobs you hit that die; arrows and area abilities are not seen)"
				: goal.bestiary() ? "§7Tracking §f" + goal.mob() + " §7bestiary" + (goal.allTiers() ? " through every tier" : "") + " §8(from the Bestiary tab widget, the /be menus and the API every 10 min)"
				: goal.collection() ? "§7Tracking §f" + name(goal.item()) + " §7collection" + (goal.allTiers() ? " through every tier" : "") + " §8(live from the Collection tab widget if you enable it in /tab, else when you open its Collection menu and from the API every 10 min)"
				: "§7Tracking §f" + name(goal.item()) + " §7in your storage.";
		ctx.getSource().sendFeedback(RawText.fromLegacy("§6Quests §8» " + ok, '§'));
		return list(ctx);
	}

	private static com.mojang.brigadier.builder.RequiredArgumentBuilder<FabricClientCommandSource, Integer> number() {
		return ClientCommands.argument("n", IntegerArgumentType.integer(1, Goals.MAX));
	}

	private static int change(CommandContext<FabricClientCommandSource> ctx, BiFunction<Goals, Integer, Boolean> action, String ok) {
		Goals g = GoalBook.get();
		if (g == null) return fail(ctx, "§cWait for your SkyBlock profile to load.");
		int n = ctx.getNodes().stream().anyMatch(node -> node.getNode().getName().equals("n")) ? IntegerArgumentType.getInteger(ctx, "n") : 0;
		if (!action.apply(g, n)) return fail(ctx, "§cNothing changed.");
		GoalBook.save();
		ctx.getSource().sendFeedback(RawText.fromLegacy("§6Quests §8» " + ok, '§'));
		return list(ctx);
	}

	private static int list(CommandContext<FabricClientCommandSource> ctx) {
		Goals g = GoalBook.get();
		if (g == null) return fail(ctx, "§cWait for your SkyBlock profile to load.");
		if (g.all().isEmpty()) {
			ctx.getSource().sendFeedback(RawText.fromLegacy("§7No quests yet: §e/loki quest add <text>", '§'));
			return 1;
		}
		int i = 1;
		for (Goals.Goal goal : g.all())
			ctx.getSource().sendFeedback(RawText.fromLegacy("§8" + i++ + ". " + (goal.finished(TRACKER) ? "§a✔ §7§m" : "§e• §f") + goal.text(), '§'));
		return 1;
	}

	private static int fail(CommandContext<FabricClientCommandSource> ctx, String message) {
		ctx.getSource().sendError(RawText.fromLegacy(message, '§'));
		return 0;
	}

	private GoalQuests() {}
}
