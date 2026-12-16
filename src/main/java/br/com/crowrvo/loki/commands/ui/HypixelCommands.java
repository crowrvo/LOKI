package br.com.crowrvo.loki.commands.ui;

import br.com.crowrvo.loki.codex.domain.Codex.Kind;
import br.com.crowrvo.loki.codex.infra.NeuRepo;
import br.com.crowrvo.loki.codex.infra.WikiRepo;
import br.com.crowrvo.loki.codex.ui.CodexPanel;
import br.com.crowrvo.loki.viewer.infra.CollectionsRepo;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.protocol.game.ServerboundChatCommandPacket;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

public final class HypixelCommands {
	private static final List<String> MENUS = List.of("storage", "sacks", "pets", "hotm", "hotf", "sbmenu", "equipment", "loadout",
			"wardrobe", "accessories", "accessorybag", "craft", "trades", "quiver", "collections", "skills", "calendar", "settings", "hub", "is",
			"garden", "bank", "museum", "fasttravel", "potionbag", "fishingbag", "personalbank", "bestiary", "deliveries", "profiles", "widget",
			"skyblockxp", "stats", "reforges", "recipes", "enchantments", "boostercookie", "farmingtoolkit", "viewsettings", "skyblock",
			"lobby", "locraw");
	private static final List<String> WARPS = List.of("hub", "home", "island", "garden", "barn", "desert", "castle", "crypt", "da",
			"museum", "elizabeth", "gold", "deep", "mines", "dwarves", "forge", "crystals", "nucleus", "ch", "nuc", "camp", "base", "gorge",
			"tunnels", "dungeon_hub", "dh", "spider", "top", "arachne", "nether", "isle", "kuudra", "smold", "end", "drag", "void",
			"park", "howl", "jungle", "trapper", "wizard", "tower", "galatea", "moonglade", "torrhus", "bayou", "lotus", "backwater", "murkwater",
			"carnival", "rift", "skull", "tomb");
	private static final List<String> PARTY = List.of("invite", "leave", "disband", "warp", "transfer", "kick", "list", "chat",
			"promote", "demote", "settings", "kickoffline", "poll", "mute");
	private static final List<String> FRIEND = List.of("add", "remove", "accept", "deny", "list", "requests", "best", "notifications");
	private static final List<String> GUILD = List.of("chat", "officer", "online", "list", "members", "info", "invite", "leave", "kick",
			"promote", "demote", "accept", "join", "log", "motd", "top", "toggle", "quest", "party", "discord");
	private static final List<String> INSTANCES = Stream.of(Stream.of("CATACOMBS_ENTRANCE"),
			Stream.of("", "MASTER_").flatMap(m -> Stream.of("ONE", "TWO", "THREE", "FOUR", "FIVE", "SIX", "SEVEN").map(n -> m + "CATACOMBS_FLOOR_" + n)),
			Stream.of("NORMAL", "HOT", "BURNING", "FIERY", "INFERNAL").map(t -> "KUUDRA_" + t)).flatMap(s -> s).toList();
	private static final List<String> CHATS = List.of("all", "party", "guild", "officer", "coop");
	private static final List<String> PAGES = List.of("1", "2", "3", "4", "5", "6", "7", "8", "9");
	private static final Command<FabricClientCommandSource> SEND = c -> send(c.getInput());
	private static final Command<FabricClientCommandSource> RECIPE = HypixelCommands::recipe;

	private static boolean passing;

	public static void register(CommandDispatcher<FabricClientCommandSource> d) {
		var server = Minecraft.getInstance().getCurrentServer();
		if (server == null || !server.ip.toLowerCase(Locale.ROOT).contains("hypixel")) return;
		MENUS.forEach(m -> d.register(literal(m).then(rest())));
		d.register(literal("warp").then(word("place", WARPS).then(rest())));
		for (String p : List.of("party", "p")) {
			d.register(literal(p).then(ClientCommands.argument("action", StringArgumentType.word()).executes(SEND)
					.suggests((c, b) -> suggest(b, Stream.concat(PARTY.stream(), players().stream()).toList()))
					.then(word("player", null).then(rest()))));
		}
		for (String f : List.of("friend", "f")) d.register(literal(f).then(choice("action", FRIEND).then(word("player", null).then(rest()))));
		for (String g : List.of("guild", "g")) d.register(literal(g).then(word("action", GUILD).then(word("player", null).then(rest()))));
		d.register(literal("chat").then(word("channel", CHATS).then(rest())));
		for (String m : List.of("pc", "gc", "ac", "oc", "cc", "r", "reply")) d.register(literal(m).then(rest()));
		for (String m : List.of("msg", "w", "visit", "invite", "coopadd", "ignore", "trade", "ah")) d.register(literal(m).then(word("player", null).then(rest())));
		d.register(literal("collection").then(ClientCommands.argument("name", StringArgumentType.greedyString())
				.suggests((c, b) -> prefixed(b, collections())).executes(SEND)));
		d.register(literal("joininstance").then(word("instance", INSTANCES).then(rest())));
		d.register(literal("viewrecipe").executes(RECIPE)
				.then(ClientCommands.argument("id", StringArgumentType.greedyString()).suggests(HypixelCommands::ids).executes(RECIPE)));
		d.register(literal("recipe").executes(RECIPE)
				.then(ClientCommands.argument("item", StringArgumentType.greedyString()).suggests(HypixelCommands::names).executes(RECIPE)));
		d.register(literal("bz").then(ClientCommands.argument("item", StringArgumentType.greedyString()).suggests(HypixelCommands::names).executes(SEND)));
		d.register(literal("gfs").then(ClientCommands.argument("id", StringArgumentType.word()).suggests(HypixelCommands::ids).executes(SEND).then(rest())));
		for (String m : List.of("backpack", "bp", "enderchest", "ec")) d.register(literal(m).then(word("page", PAGES).then(rest())));
	}

	public static void sendToServer(String command) {
		var player = Minecraft.getInstance().player;
		if (player == null) return;
		passing = true;
		try {
			player.connection.sendCommand(command);
		} finally {
			passing = false;
		}
	}

	private static int recipe(CommandContext<FabricClientCommandSource> c) {
		String[] parts = c.getInput().trim().split(" ", 2);
		if (passing || parts.length < 2 || !CodexPanel.available()) return send(c.getInput());
		String id = resolve(parts[1].trim());
		if (id == null || !explained(id)) return send(c.getInput());
		Minecraft.getInstance().schedule(() -> CodexPanel.open(id));
		return 1;
	}

	private static boolean explained(String id) {
		if (!NeuRepo.CODEX.recipes(id).isEmpty()) return true;
		var item = NeuRepo.CODEX.item(id);
		return item != null && !item.wiki().isEmpty() && WikiRepo.obtaining(item.wiki()) != null;
	}

	private static int send(String input) {
		var connection = Minecraft.getInstance().getConnection();
		if (connection != null) connection.send(new ServerboundChatCommandPacket(input.startsWith("/") ? input.substring(1) : input));
		return 1;
	}

	private static String resolve(String arg) {
		var codex = NeuRepo.CODEX;
		String upper = arg.toUpperCase(Locale.ROOT);
		if (codex.item(upper) != null) return upper;
		String byName = codex.idByName(arg);
		if (byName != null) return byName;
		String underscored = upper.replace(' ', '_');
		return codex.item(underscored) != null ? underscored : null;
	}

	private static LiteralArgumentBuilder<FabricClientCommandSource> literal(String name) {
		return ClientCommands.literal(name).executes(SEND);
	}

	private static RequiredArgumentBuilder<FabricClientCommandSource, String> rest() {
		return ClientCommands.argument("args", StringArgumentType.greedyString()).executes(SEND);
	}

	private static RequiredArgumentBuilder<FabricClientCommandSource, String> word(String name, List<String> options) {
		SuggestionProvider<FabricClientCommandSource> s = options == null ? (c, b) -> suggest(b, players()) : (c, b) -> suggest(b, options);
		return ClientCommands.argument(name, StringArgumentType.word()).suggests(s).executes(SEND);
	}

	private static RequiredArgumentBuilder<FabricClientCommandSource, String> choice(String name, List<String> options) {
		return ClientCommands.argument(name, StringArgumentType.word()).executes(SEND)
				.suggests((c, b) -> suggest(b, Stream.concat(options.stream(), players().stream()).toList()));
	}

	private static CompletableFuture<Suggestions> suggest(SuggestionsBuilder b, Iterable<String> options) {
		return SharedSuggestionProvider.suggest(options, b);
	}

	private static CompletableFuture<Suggestions> prefixed(SuggestionsBuilder b, List<String> options) {
		String typed = b.getRemaining().toLowerCase(Locale.ROOT).strip();
		Stream.concat(options.stream().filter(n -> n.startsWith(typed)),
				options.stream().filter(n -> !n.startsWith(typed) && n.contains(" " + typed))).forEach(b::suggest);
		return b.buildFuture();
	}

	private static List<String> collections() {
		return CollectionsRepo.categories().stream().flatMap(c -> c.items().stream())
				.map(i -> i.name().toLowerCase(Locale.ROOT)).distinct().sorted().toList();
	}

	private static List<String> players() {
		var connection = Minecraft.getInstance().getConnection();
		if (connection == null) return List.of();
		return connection.getOnlinePlayers().stream().map(PlayerInfo::getProfile).map(p -> p.name())
				.filter(n -> n.matches("[A-Za-z0-9_]{3,16}")).toList();
	}

	private static CompletableFuture<Suggestions> ids(CommandContext<FabricClientCommandSource> c, SuggestionsBuilder b) {
		String typed = b.getRemaining().toUpperCase(Locale.ROOT);
		NeuRepo.CODEX.search("", Kind.ALL).stream().filter(id -> id.startsWith(typed)).limit(200).forEach(b::suggest);
		return b.buildFuture();
	}

	public static CompletableFuture<Suggestions> names(CommandContext<FabricClientCommandSource> c, SuggestionsBuilder b) {
		return itemNames(b, "");
	}

	public static CompletableFuture<Suggestions> itemNames(SuggestionsBuilder b, String suffix) {
		var codex = NeuRepo.CODEX;
		String typed = b.getRemaining().toLowerCase(Locale.ROOT).strip();
		List<String> all = codex.search("", Kind.ALL).stream().map(codex::name).distinct().sorted().toList();
		Stream.concat(all.stream().filter(n -> n.toLowerCase(Locale.ROOT).startsWith(typed)),
						all.stream().filter(n -> !n.toLowerCase(Locale.ROOT).startsWith(typed) && n.toLowerCase(Locale.ROOT).contains(" " + typed)))
				.limit(200).forEach(n -> b.suggest(n + suffix));
		return b.buildFuture();
	}

	private HypixelCommands() {}
}
