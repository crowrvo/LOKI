package br.com.crowrvo.loki.waypoints.ui;

import br.com.crowrvo.loki.shared.skyblock.infra.WorldInfo;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.shared.ui.Theme;
import br.com.crowrvo.loki.shared.ui.WorldProjection;
import br.com.crowrvo.loki.waypoints.domain.NeuIslands;
import br.com.crowrvo.loki.waypoints.infra.RiftTracker;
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

import java.util.List;

public final class NpcBeacon {
	private static final int BEAM_HEIGHT = 120, SEGMENTS = 24, REACHED = 4;

	public record Target(String name, String island, int x, int y, int z) {}

	private static Target target;

	public static void register() {
		HudElementRegistry.attachElementBefore(VanillaHudElements.CROSSHAIR, Identifier.fromNamespaceAndPath("loki", "npc_beacon"), (g, delta) -> NpcBeacon.render(g));
	}

	public static void attach(LiteralArgumentBuilder<FabricClientCommandSource> root) {
		root.then(ClientCommands.literal("waypoint").then(ClientCommands.literal("clear").executes(ctx -> {
			boolean had = target != null;
			target = null;
			ctx.getSource().sendFeedback(RawText.fromLegacy(had ? "§6Waypoint §8» §7cleared." : "§7No waypoint set.", '§'));
			return 1;
		})));
	}

	public static Target target() {
		return target;
	}

	public static List<String> describe(String island, int x, int y, int z) {
		NeuIslands.Island is = NeuIslands.of(island);
		String where = "§7Island: §f" + is.name() + " §8(" + x + ", " + y + ", " + z + ")";
		if (here(island)) return List.of(where, "§aYou are on this island.");
		return is.warp() == null ? List.of(where, "§7Travel there, then follow the beacon.")
				: List.of(where, "§7Not on it: clicking also offers §e/warp " + is.warp() + "§7.");
	}

	public static void set(Target t) {
		target = t;
	}

	public static String warpTo(String island) {
		return here(island) ? null : NeuIslands.of(island).warp();
	}

	public static String islandName(String island) {
		return NeuIslands.of(island).name();
	}

	private static boolean here(String island) {
		return NeuIslands.on(island, WorldInfo.area(), RiftTracker.inRift());
	}

	private static void render(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		Target t = target;
		if (t == null || mc.player == null || !here(t.island())) return;
		double cx = t.x() + 0.5, cz = t.z() + 0.5;
		double dx = cx - mc.player.getX(), dz = cz - mc.player.getZ(), dy = t.y() - mc.player.getY();
		double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
		if (dx * dx + dz * dz < REACHED * REACHED && Math.abs(dy) < REACHED) {
			target = null;
			mc.player.sendSystemMessage(RawText.fromLegacy("§6Waypoint §8» §7reached §f" + t.name() + "§7.", '§'));
			return;
		}
		int width = (int) Math.clamp(48 / Math.max(distance, 1), 2, 8);
		double pulse = Theme.hudMotion() ? 0.75 + 0.25 * Math.sin(System.currentTimeMillis() / 300.0) : 0.85;
		int outer = ((int) (0x70 * pulse) << 24) | 0xE0A82E, inner = ((int) (0xC0 * pulse) << 24) | 0xFFF0B0;
		float[] prev = null;
		for (int i = 0; i <= SEGMENTS; i++) {
			float[] at = WorldProjection.screen(g, new Vec3(cx, t.y() + (double) BEAM_HEIGHT * i / SEGMENTS, cz));
			if (at != null && prev != null) {
				int x = Math.round((at[0] + prev[0]) / 2), top = Math.round(Math.min(at[1], prev[1])), bottom = Math.round(Math.max(at[1], prev[1])) + 1;
				g.fill(x - width, top, x + width, bottom, outer);
				g.fill(x - Math.max(1, width / 3), top, x + Math.max(1, width / 3), bottom, inner);
			}
			prev = at;
		}
		float[] base = WorldProjection.screen(g, new Vec3(cx, t.y() + 2.2, cz));
		if (base == null) return;
		int x = Math.round(base[0]), y = Math.round(base[1]);
		Font font = Theme.font();
		Theme.gem(g, x - 3, y - 3, Theme.GOLD_FILL);
		var label = RawText.fromLegacy("§6" + t.name() + " §7" + Math.round(distance) + "m", '§');
		g.text(font, label, x - font.width(label) / 2, y + 6, 0xFFFFFFFF, true);
	}

	private NpcBeacon() {}
}
