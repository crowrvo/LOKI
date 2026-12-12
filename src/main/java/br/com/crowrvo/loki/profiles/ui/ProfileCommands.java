package br.com.crowrvo.loki.profiles.ui;

import br.com.crowrvo.loki.profiles.infra.ProfileNotes;
import br.com.crowrvo.loki.shared.skyblock.infra.SkyProfile;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.network.chat.Component;

public final class ProfileCommands {
	public static void attach(LiteralArgumentBuilder<FabricClientCommandSource> root) {
		root.then(ClientCommands.literal("profile").then(ClientCommands.literal("nick")
				.executes(ctx -> nick(ctx.getSource(), ""))
				.then(ClientCommands.argument("name", StringArgumentType.greedyString())
						.executes(ctx -> nick(ctx.getSource(), StringArgumentType.getString(ctx, "name").strip())))));
	}

	private static int nick(FabricClientCommandSource source, String nick) {
		String key = SkyProfile.key();
		if (key == null) {
			source.sendError(Component.literal("No SkyBlock profile yet."));
			return 0;
		}
		String profile = SkyProfile.name(key);
		ProfileNotes.book().note(profile).nick = nick.length() > 24 ? nick.substring(0, 24) : nick;
		ProfileNotes.save();
		source.sendFeedback(Component.literal(nick.isEmpty() ? "Nickname of " + profile + " cleared." : profile + " is now \"" + nick + "\" (only on your client)."));
		return 1;
	}

	private ProfileCommands() {}
}
