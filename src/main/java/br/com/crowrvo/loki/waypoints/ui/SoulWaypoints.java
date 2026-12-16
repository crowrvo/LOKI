package br.com.crowrvo.loki.waypoints.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.shared.ui.Theme;
import br.com.crowrvo.loki.shared.ui.WorldProjection;
import br.com.crowrvo.loki.waypoints.domain.FairySouls.Soul;
import br.com.crowrvo.loki.waypoints.infra.SoulTracker;
import br.com.crowrvo.loki.waypoints.infra.RiftTracker;
import br.com.crowrvo.loki.waypoints.domain.RiftSouls;
import br.com.crowrvo.loki.waypoints.domain.RiftSouls.Kind;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class SoulWaypoints {
	private static final int MAX = 30, PINK = 0xFFE070E0;

	public static void register() {
		HudElementRegistry.attachElementBefore(VanillaHudElements.CROSSHAIR, Identifier.fromNamespaceAndPath("loki", "fairy_souls"), (g, delta) -> render(g));
	}

	public static void attach(LiteralArgumentBuilder<FabricClientCommandSource> root) {
		root.then(ClientCommands.literal("souls").executes(ctx -> {
			var c = LokiClient.CONFIG.waypoints;
			c.fairySouls = !c.fairySouls;
			LokiClient.CONFIG.save();
			int total = SoulTracker.here().size(), left = SoulTracker.missing().size();
			ctx.getSource().sendFeedback(RawText.fromLegacy("§dFairy souls §7waypoints " + (c.fairySouls ? "§aon" : "§coff")
					+ (total > 0 ? " §8· §7" + (total - left) + "/" + total + " found here" : ""), '§'));
			return 1;
		}).then(ClientCommands.literal("reset").executes(ctx -> {
			int n = SoulTracker.forget();
			ctx.getSource().sendFeedback(RawText.fromLegacy("§dFairy souls §7forgot " + n + " found on this island", '§'));
			return 1;
		})));
		root.then(ClientCommands.literal("rift").executes(ctx -> {
			var c = LokiClient.CONFIG.waypoints;
			boolean on = !(c.enigmaSouls || c.montezuma);
			c.enigmaSouls = on;
			c.montezuma = on;
			LokiClient.CONFIG.save();
			int enigma = RiftTracker.total(Kind.ENIGMA), cats = RiftTracker.total(Kind.MONTEZUMA);
			ctx.getSource().sendFeedback(RawText.fromLegacy("§5Rift §7waypoints " + (on ? "§aon" : "§coff") + " §8· §7Enigma " + (enigma - RiftTracker.missing(Kind.ENIGMA).size()) + "/" + enigma
					+ " §8· §7Montezuma " + (cats - RiftTracker.missing(Kind.MONTEZUMA).size()) + "/" + cats, '§'));
			return 1;
		}).then(ClientCommands.literal("found").executes(ctx -> {
			RiftSouls.Spot spot = RiftTracker.markNearest(null, 10);
			ctx.getSource().sendFeedback(RawText.fromLegacy(spot == null ? "§cNo Rift soul within 10 blocks." : "§5Rift §7marked §f" + spot.name() + " §7as found.", '§'));
			return spot == null ? 0 : 1;
		})).then(ClientCommands.literal("reset").executes(ctx -> {
			ctx.getSource().sendFeedback(RawText.fromLegacy("§5Rift §7forgot " + RiftTracker.forget() + " found souls.", '§'));
			return 1;
		})));
	}

	private static void render(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return;
		var c = LokiClient.CONFIG.waypoints;
		if (c.fairySouls) marks(g, mc, SoulTracker.missing(), SoulTracker.here().size(), "§dFairy Soul", PINK, 0xFFFF80FF);
		if (RiftTracker.inRift()) {
			if (c.enigmaSouls) marks(g, mc, soulsOf(Kind.ENIGMA), RiftTracker.total(Kind.ENIGMA), "§5Enigma Soul", 0xFFA050E0, 0xFFD090FF);
			if (c.montezuma) marks(g, mc, soulsOf(Kind.MONTEZUMA), RiftTracker.total(Kind.MONTEZUMA), "§6Montezuma", 0xFFE0A040, 0xFFFFD070);
		}
	}

	private static List<Soul> soulsOf(Kind kind) {
		return RiftTracker.missing(kind).stream().map(RiftSouls.Spot::soul).toList();
	}

	private static void marks(GuiGraphicsExtractor g, Minecraft mc, List<Soul> left, int total, String title, int color, int nearestColor) {
		List<Soul> missing = new ArrayList<>(left);
		if (missing.isEmpty()) return;
		double px = mc.player.getX(), py = mc.player.getY(), pz = mc.player.getZ();
		missing.sort(Comparator.comparingDouble(s -> s.distanceSq(px, py, pz)));
		Font font = Theme.font();
		List<Soul> shown = missing.subList(0, Math.min(MAX, missing.size()));
		for (int i = shown.size() - 1; i >= 0; i--) {
			Soul s = shown.get(i);
			float[] at = WorldProjection.screen(g, new Vec3(s.x() + 0.5, s.y() + 0.5, s.z() + 0.5));
			if (at == null) continue;
			int x = Math.round(at[0]), y = Math.round(at[1]);
			int distance = (int) Math.round(Math.sqrt(s.distanceSq(px, py, pz)));
			boolean nearest = i == 0;
			Theme.gem(g, x - 3, y - 3, nearest ? nearestColor : color);
			String label = (nearest ? title + " §8" + (total - missing.size()) + "/" + total + " §7" : "§7") + distance + "m";
			var text = RawText.fromLegacy(label, '§');
			g.text(font, text, x - font.width(text) / 2, y + 6, nearest ? 0xFFFFFFFF : 0xB0FFFFFF, true);
		}
	}

	private SoulWaypoints() {}
}
