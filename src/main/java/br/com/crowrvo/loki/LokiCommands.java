package br.com.crowrvo.loki;

import br.com.crowrvo.loki.chat.bridge.ui.BridgeCommands;
import br.com.crowrvo.loki.chat.ui.ChatCommands;
import br.com.crowrvo.loki.dev.ui.TestCommands;
import br.com.crowrvo.loki.profiles.ui.ProfileCommands;
import br.com.crowrvo.loki.slayer.ui.SlayerHud;
import br.com.crowrvo.loki.quests.ui.GoalQuests;
import br.com.crowrvo.loki.stash.ui.StorageSearch;
import br.com.crowrvo.loki.waypoints.ui.NpcBeacon;
import br.com.crowrvo.loki.waypoints.ui.SoulWaypoints;
import br.com.crowrvo.loki.rift.ui.RiftHud;
import br.com.crowrvo.loki.packs.ui.PackCommands;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;

public final class LokiCommands {
	public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
		LiteralArgumentBuilder<FabricClientCommandSource> root = ClientCommands.literal("loki")
				.executes(ctx -> {
					LokiClient.openConfig();
					return 1;
				})
				.then(ClientCommands.literal("hud").executes(ctx -> {
					LokiClient.openHudEditor();
					return 1;
				}));
		ChatCommands.attach(root);
		BridgeCommands.attach(root);
		ProfileCommands.attach(root);
		SlayerHud.attach(root);
		GoalQuests.attach(root);
		StorageSearch.attach(root);
		SoulWaypoints.attach(root);
		NpcBeacon.attach(root);
		RiftHud.attach(root);
		PackCommands.attach(root);
		TestCommands.attach(root);
		dispatcher.register(root);
	}

	private LokiCommands() {}
}
