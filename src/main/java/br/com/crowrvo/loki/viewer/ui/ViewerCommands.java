package br.com.crowrvo.loki.viewer.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.viewer.infra.PvApi;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;

import java.util.Locale;
import java.util.concurrent.CompletableFuture;

public final class ViewerCommands {
	public static void register(CommandDispatcher<FabricClientCommandSource> d) {
		if (!LokiClient.CONFIG.menus.viewer) return;
		d.register(ClientCommands.literal("pv")
				.executes(ctx -> open(ctx.getSource(), Minecraft.getInstance().getUser().getName()))
				.then(ClientCommands.argument("player", StringArgumentType.word()).suggests(ViewerCommands::players)
						.executes(ctx -> open(ctx.getSource(), StringArgumentType.getString(ctx, "player")))));
	}

	private static int open(FabricClientCommandSource source, String name) {
		if (!PvApi.validName(name)) {
			source.sendError(Component.literal("Not a Minecraft name: " + name));
			return 0;
		}
		ViewerScreen.open(name);
		return 1;
	}

	private static CompletableFuture<Suggestions> players(CommandContext<FabricClientCommandSource> ctx, SuggestionsBuilder b) {
		var connection = Minecraft.getInstance().getConnection();
		if (connection == null) return b.buildFuture();
		String typed = b.getRemaining().toLowerCase(Locale.ROOT);
		for (PlayerInfo info : connection.getOnlinePlayers()) {
			String name = info.getProfile().name();
			if (PvApi.validName(name) && info.getProfile().id().version() == 4 && name.toLowerCase(Locale.ROOT).startsWith(typed)) b.suggest(name);
		}
		return b.buildFuture();
	}

	private ViewerCommands() {}
}
