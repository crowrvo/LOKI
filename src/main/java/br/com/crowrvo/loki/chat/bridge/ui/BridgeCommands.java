package br.com.crowrvo.loki.chat.bridge.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.chat.bridge.infra.BridgeFormatter;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.util.List;

import static br.com.crowrvo.loki.chat.ui.ChatCommands.inject;

public final class BridgeCommands {
	private static final String FALLBACK_BOT = "BridgeBot";

	public static void attach(LiteralArgumentBuilder<FabricClientCommandSource> root) {
		root.then(ClientCommands.literal("bot")
						.then(ClientCommands.literal("list").executes(ctx -> {
							List<String> bots = LokiClient.CONFIG.bridge.botList();
							feedback(ctx, bots.isEmpty() ? "No bridge bots registered." : "Bridge bots: " + String.join(", ", bots));
							return 1;
						}))
						.then(ClientCommands.literal("add")
								.then(ClientCommands.argument("name", StringArgumentType.word()).executes(ctx -> {
									String name = StringArgumentType.getString(ctx, "name");
									List<String> bots = LokiClient.CONFIG.bridge.bots;
									if (bots.stream().noneMatch(name::equalsIgnoreCase)) {
										bots.add(name);
										saveConfig();
									}
									feedback(ctx, "Bridge bot added: " + name);
									return 1;
								})))
						.then(ClientCommands.literal("remove")
								.then(ClientCommands.argument("name", StringArgumentType.word()).executes(ctx -> {
									String name = StringArgumentType.getString(ctx, "name");
									boolean removed = LokiClient.CONFIG.bridge.bots.removeIf(b -> b.trim().equalsIgnoreCase(name));
									if (removed) saveConfig();
									feedback(ctx, removed ? "Bridge bot removed: " + name : "Not registered: " + name);
									return 1;
								}))))
				.then(ClientCommands.literal("discord")
						.then(ClientCommands.argument("author", StringArgumentType.word())
								.then(ClientCommands.argument("text", StringArgumentType.greedyString())
										.executes(BridgeCommands::discord))))
				.then(ClientCommands.literal("demo")
						.executes(ctx -> demo(null))
						.then(ClientCommands.argument("imageId", StringArgumentType.word())
								.executes(ctx -> demo(StringArgumentType.getString(ctx, "imageId")))));
	}

	private static int discord(CommandContext<FabricClientCommandSource> ctx) {
		String author = StringArgumentType.getString(ctx, "author");
		String text = StringArgumentType.getString(ctx, "text");
		String bot = testBot();
		if (!BridgeFormatter.isBot(bot)) {
			feedback(ctx, "No bridge bot registered; using " + bot + ". Run /loki bot add " + bot + " to see the [Bridge] format.");
		}
		inject(bridge(bot, author, text));
		return 1;
	}

	private static String testBot() {
		List<String> bots = LokiClient.CONFIG.bridge.botList();
		return bots.isEmpty() ? FALLBACK_BOT : bots.get(0);
	}

	private static void saveConfig() {
		LokiClient.CONFIG.save();
		LokiClient.applyConfig();
	}

	private static void feedback(CommandContext<FabricClientCommandSource> ctx, String text) {
		ctx.getSource().sendFeedback(Component.literal("[LOKI] " + text).withStyle(ChatFormatting.YELLOW));
	}

	private static String bridge(String bot, String author, String text) {
		return "&2Guild > &b[MVP&c+&b] " + bot + " &e[BOT]&f: | " + author + ": " + text;
	}

	private static int demo(String imageId) {
		String img = imageId != null ? imageId : "n/missing";
		if (imageId == null) {
			inject("&e[LOKI] Tip: run /loki demo <id> with the id of an image sent by the bridge bot (i/xxxxxxxxxx, valid for 10 minutes).");
		}
		inject("&e[Server] &fWelcome! Regular system message.");
		inject("&9Party > &bAlex&f: dungeon anyone?");
		inject("&2Guild > &aSteve&f: anyone online?");
		String bot = testBot();
		inject(bridge(bot, "Alex", "check this screenshot [img:" + img + "]"));
		inject(bridge(bot, "Steve", "two images [img:" + img + "] [img:" + img + "]"));
		inject("&2Guild > &7NotABot&f: | Fake: images from unregistered players stay as text [img:" + img + "]");
		if (!BridgeFormatter.isBot(bot)) {
			inject("&e[LOKI] No bridge bot registered. Run /loki bot add " + bot + " and /loki demo again.");
		}
		inject("&cRepeated message (anti flood)");
		inject("&cRepeated message (anti flood)");
		inject("&cRepeated message (anti flood)");
		return 1;
	}

	private BridgeCommands() {}
}
