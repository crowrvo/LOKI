package br.com.crowrvo.loki.packs.ui;

import br.com.crowrvo.loki.packs.domain.PackOptions;
import br.com.crowrvo.loki.packs.infra.PackSettings;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

import java.util.List;
import java.util.Map;

public final class PackCommands {
	private PackCommands() {}

	public static void attach(LiteralArgumentBuilder<FabricClientCommandSource> root) {
		SuggestionProvider<FabricClientCommandSource> packs = (ctx, b) -> {
			PackSettings.options().options().keySet().forEach(b::suggest);
			return b.buildFuture();
		};
		SuggestionProvider<FabricClientCommandSource> ids = (ctx, b) -> {
			PackSettings.options().options().getOrDefault(StringArgumentType.getString(ctx, "pack"), Map.of()).keySet().forEach(b::suggest);
			return b.buildFuture();
		};
		SuggestionProvider<FabricClientCommandSource> values = (ctx, b) -> {
			PackOptions.Option o = option(ctx);
			(o == null ? List.<String>of() : o.toggle() ? List.of("true", "false") : o.choices()).forEach(b::suggest);
			return b.buildFuture();
		};
		root.then(ClientCommands.literal("pack")
				.executes(ctx -> list(ctx.getSource(), null))
				.then(ClientCommands.argument("pack", StringArgumentType.word()).suggests(packs)
						.executes(ctx -> list(ctx.getSource(), StringArgumentType.getString(ctx, "pack")))
						.then(ClientCommands.argument("option", StringArgumentType.word()).suggests(ids)
								.executes(ctx -> set(ctx, null))
								.then(ClientCommands.argument("value", StringArgumentType.word()).suggests(values)
										.executes(ctx -> set(ctx, StringArgumentType.getString(ctx, "value")))))));
	}

	private static PackOptions.Option option(CommandContext<FabricClientCommandSource> ctx) {
		return PackSettings.options().options().getOrDefault(StringArgumentType.getString(ctx, "pack"), Map.of())
				.get(StringArgumentType.getString(ctx, "option"));
	}

	private static int list(FabricClientCommandSource source, String only) {
		PackOptions all = PackSettings.options();
		if (all.options().isEmpty()) {
			source.sendFeedback(Component.literal("§7No Catharsis packs found in resourcepacks/."));
			return 0;
		}
		for (var pack : all.options().entrySet()) {
			if (only != null && !only.equals(pack.getKey())) continue;
			source.sendFeedback(Component.literal("§6§l" + pack.getKey()));
			String tab = null;
			for (PackOptions.Option o : pack.getValue().values()) {
				if (!o.tab().equals(tab)) {
					tab = o.tab();
					source.sendFeedback(Component.literal(" §e" + tab));
				}
				String value = all.value(pack.getKey(), o.id());
				String next = o.toggle() ? String.valueOf(!"true".equals(value))
						: o.choices().get((o.choices().indexOf(value) + 1) % o.choices().size());
				String command = "/loki pack " + pack.getKey() + " " + o.id() + " " + next;
				MutableComponent line = Component.literal("  §7" + (o.title().isEmpty() ? o.id() : o.title()) + ": "
						+ ("true".equals(value) ? "§aon" : "false".equals(value) ? "§coff" : "§b" + value));
				source.sendFeedback(line.withStyle(Style.EMPTY.withClickEvent(new ClickEvent.RunCommand(command))
						.withHoverEvent(new HoverEvent.ShowText(Component.literal("§7" + o.id() + " → §f" + next)))));
			}
		}
		return 1;
	}

	private static int set(CommandContext<FabricClientCommandSource> ctx, String value) {
		String pack = StringArgumentType.getString(ctx, "pack");
		PackOptions.Option o = option(ctx);
		if (o == null) {
			ctx.getSource().sendError(Component.literal("Unknown option."));
			return 0;
		}
		if (value == null) value = o.toggle() ? String.valueOf(!"true".equals(PackSettings.options().value(pack, o.id()))) : o.choices().getFirst();
		if (o.toggle() ? !value.equals("true") && !value.equals("false") : !o.choices().contains(value)) {
			ctx.getSource().sendError(Component.literal("Valid values: " + (o.toggle() ? "true, false" : String.join(", ", o.choices()))));
			return 0;
		}
		PackSettings.set(pack, o.id(), value);
		ctx.getSource().sendFeedback(Component.literal("§7" + o.id() + " = §f" + value + " §8(reloading resources)"));
		Minecraft mc = Minecraft.getInstance();
		mc.execute(mc::reloadResourcePacks);
		return 1;
	}
}
