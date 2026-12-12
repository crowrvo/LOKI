package br.com.crowrvo.loki.chat.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.shared.text.RawText;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class ChatCommands {
	public static void attach(LiteralArgumentBuilder<FabricClientCommandSource> root) {
		root.then(ClientCommands.literal("dm")
						.executes(ctx -> {
							LokiClient.openDms(null);
							return 1;
						})
						.then(ClientCommands.argument("player", StringArgumentType.word()).executes(ctx -> {
							LokiClient.openDms(StringArgumentType.getString(ctx, "player"));
							return 1;
						})))
				.then(ClientCommands.literal("sim")
						.then(ClientCommands.argument("text", StringArgumentType.greedyString())
								.executes(ctx -> {
									inject(StringArgumentType.getString(ctx, "text"));
									return 1;
								})));
	}

	public static void inject(String text) {
		Minecraft mc = Minecraft.getInstance();
		Component msg = RawText.fromLegacy(text, '&');
		mc.execute(() -> mc.gui.hud.getChat().addServerSystemMessage(msg));
	}

	private ChatCommands() {}
}
