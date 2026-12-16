package br.com.crowrvo.loki.rift.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.hud.domain.HudElement;
import br.com.crowrvo.loki.hud.infra.HudLayouts;
import br.com.crowrvo.loki.hud.ui.HudPiece;
import br.com.crowrvo.loki.hud.ui.InfoHud;
import br.com.crowrvo.loki.prices.domain.Prices;
import br.com.crowrvo.loki.rift.domain.RiftGuide.Task;
import br.com.crowrvo.loki.rift.domain.RiftGuide.Zone;
import br.com.crowrvo.loki.rift.domain.RiftStatus;
import br.com.crowrvo.loki.rift.domain.RiftStatus.Progress;
import br.com.crowrvo.loki.rift.infra.RiftWatch;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.shared.ui.Theme;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

public final class RiftHud {
	private static final int PAD = 7, LINE = 10, INTACT = 0xFFE03030, BROKEN = 0xFF505050;

	public static void register() {
		RiftWatch.register();
		HudElementRegistry.attachElementAfter(VanillaHudElements.SCOREBOARD, Identifier.fromNamespaceAndPath("loki", "rift"), (g, delta) -> render(g));
		InfoHud.addQuests(() -> {
			Zone zone = RiftWatch.zone();
			if (!LokiClient.CONFIG.rift.guide || zone == null || !RiftWatch.inRift()) return List.of();
			return List.of(RiftWatch.guide().lines(zone, RiftWatch.done(), LokiClient.CONFIG.rift.guideTasks));
		});
		EffigyWaypoints.register();
	}

	public static void attach(LiteralArgumentBuilder<FabricClientCommandSource> root) {
		root.then(ClientCommands.literal("rift").then(ClientCommands.literal("guide").executes(ctx -> {
			Zone zone = RiftWatch.zone();
			if (zone == null) {
				ctx.getSource().sendFeedback(RawText.fromLegacy("§cNo Rift zone known yet: walk into one first.", '§'));
				return 0;
			}
			ctx.getSource().sendFeedback(RawText.fromLegacy("§dRift Guide §7· §f" + zone.name() + " §7(" + zone.done(RiftWatch.done()) + "/" + zone.tasks().size() + ")", '§'));
			List<Task> tasks = zone.tasks();
			for (int i = 0; i < tasks.size(); i++) {
				Task t = tasks.get(i);
				boolean done = RiftWatch.done().contains(t.id());
				ctx.getSource().sendFeedback(RawText.fromLegacy("§8" + (i + 1) + ". " + (done ? "§a✔ §7" : "§e• §f") + t.name() + (done ? "" : " §8- §7" + t.description().replace("\n", " ")), '§'));
			}
			return 1;
		}).then(ClientCommands.literal("done").then(ClientCommands.argument("n", IntegerArgumentType.integer(1)).executes(ctx -> {
			Zone zone = RiftWatch.zone();
			int n = IntegerArgumentType.getInteger(ctx, "n");
			if (zone == null || n > zone.tasks().size()) {
				ctx.getSource().sendFeedback(RawText.fromLegacy("§cNo such task in this zone (see /loki rift guide).", '§'));
				return 0;
			}
			Task t = zone.tasks().get(n - 1);
			boolean done = RiftWatch.toggle(t);
			ctx.getSource().sendFeedback(RawText.fromLegacy("§dRift Guide §7" + (done ? "ticked §a" : "unticked §e") + t.name(), '§'));
			return 1;
		})))));
	}

	private static void render(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		if (!LokiClient.CONFIG.rift.panel || !LokiClient.CONFIG.hud.enabled || mc.player == null || !RiftWatch.inRift()) {
			HudLayouts.forget(HudElement.RIFT);
			return;
		}
		RiftStatus s = RiftWatch.status();
		List<String> lines = new ArrayList<>();
		long motes = RiftWatch.motes().current();
		if (motes >= 0) {
			double rate = RiftWatch.motes().perHour(System.currentTimeMillis());
			lines.add("§5Motes §f" + String.format("%,d", motes) + (rate > 0 ? " §8· §a+" + Prices.coins(rate) + "/h" : ""));
		}
		progress(lines, "Timecharms", s.timecharms());
		progress(lines, "Enigma Souls", s.enigma());
		progress(lines, "Montezuma", s.montezuma());
		boolean effigies = !s.effigies().isEmpty();
		if (lines.isEmpty() && !effigies) {
			HudLayouts.forget(HudElement.RIFT);
			return;
		}
		Font font = Theme.font();
		int w = 120;
		for (String l : lines) w = Math.max(w, font.width(RawText.fromLegacy(l, '§')) + 2 * PAD);
		int h = 2 * PAD + 12 + lines.size() * LINE + (effigies ? LINE + 2 : 0);
		int[] at = HudPiece.begin(g, HudElement.RIFT, w, h);
		int x = at[0], y = at[1];
		Theme.inset(g, x, y, w, h);
		g.text(font, Theme.title("§dRift"), x + PAD, y + PAD, Theme.WHITE, true);
		int ly = y + PAD + 12;
		for (String l : lines) {
			g.text(font, RawText.fromLegacy(l, '§'), x + PAD, ly, Theme.WHITE, true);
			ly += LINE;
		}
		if (effigies) {
			Component label = RawText.fromLegacy("§cEffigies §f" + s.intactEffigies() + "/" + s.effigies().size(), '§');
			g.text(font, label, x + PAD, ly + 1, Theme.WHITE, true);
			int gx = x + PAD + font.width(label) + 5;
			for (boolean intact : s.effigies()) {
				Theme.gem(g, gx, ly + 1, intact ? INTACT : BROKEN);
				gx += 9;
			}
		}
		HudPiece.end(g);
	}

	private static void progress(List<String> lines, String name, Progress p) {
		if (p.known()) lines.add("§7" + name + " " + (p.complete() ? "§a" : "§e") + p.have() + "/" + p.total());
	}

	private RiftHud() {}
}
