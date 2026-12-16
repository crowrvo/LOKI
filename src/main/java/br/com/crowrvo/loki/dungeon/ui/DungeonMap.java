package br.com.crowrvo.loki.dungeon.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.dungeon.domain.DungeonLayout;
import br.com.crowrvo.loki.dungeon.domain.DungeonLayout.Cell;
import br.com.crowrvo.loki.dungeon.domain.DungeonLayout.Door;
import br.com.crowrvo.loki.dungeon.domain.DungeonLayout.Room;
import br.com.crowrvo.loki.hud.domain.HudElement;
import br.com.crowrvo.loki.hud.infra.HudLayouts;
import br.com.crowrvo.loki.hud.ui.HudPiece;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;
import br.com.crowrvo.loki.shared.skyblock.infra.WorldInfo;
import br.com.crowrvo.loki.shared.ui.Theme;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.renderer.state.MapRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;

public final class DungeonMap {
	private static final Logger LOG = LoggerFactory.getLogger("loki");
	private static final int W = HudElement.DUNGEON_MAP.width, H = HudElement.DUNGEON_MAP.height, PAD = 4, WELL = W - 2 * PAD;
	private static final long READ_MS = 250;
	private static final MapRenderState STATE = new MapRenderState();

	private static DungeonLayout layout;
	private static int lastHash;
	private static long lastRead;
	private static String status = "";

	public static void register() {
		HudElementRegistry.attachElementAfter(VanillaHudElements.SCOREBOARD, Identifier.fromNamespaceAndPath("loki", "dungeon_map"), (g, delta) -> DungeonMap.render(g));
	}

	private static void render(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		if (!LokiClient.CONFIG.dungeon.map || mc.player == null || mc.level == null || !WorldInfo.inDungeon()) {
			hide();
			return;
		}
		MapId id = null;
		MapItemSavedData data = null;
		for (int i = 8; i >= 0 && data == null; i--) {
			ItemStack stack = mc.player.getInventory().getItem(i);
			if (!stack.is(Items.FILLED_MAP)) continue;
			id = stack.get(DataComponents.MAP_ID);
			if (id != null) data = MapItem.getSavedData(id, mc.level);
		}
		if (data == null) {
			report(id == null ? "no map item in the hotbar" : "map " + id.id() + " has no data yet");
			hide();
			return;
		}
		read(data);
		int[] at = HudPiece.begin(g, HudElement.DUNGEON_MAP, W, H);
		Theme.panel(g, at[0], at[1], W, H);
		Theme.inset(g, at[0] + PAD, at[1] + PAD, WELL, WELL);
		if (layout != null) rooms(g, mc, data, at[0] + PAD + 3, at[1] + PAD + 3, WELL - 6);
		else vanilla(g, mc, id, data, at[0] + PAD + 3, at[1] + PAD + 3, WELL - 6);
		footer(g, at[0], at[1] + PAD + WELL + 2);
		HudPiece.end(g);
	}

	private static void hide() {
		layout = null;
		lastHash = 0;
		HudLayouts.forget(HudElement.DUNGEON_MAP);
	}

	private static void read(MapItemSavedData data) {
		long now = System.currentTimeMillis();
		if (now - lastRead < READ_MS) return;
		lastRead = now;
		int hash = Arrays.hashCode(data.colors);
		if (hash == lastHash) return;
		lastHash = hash;
		layout = DungeonLayout.read(data.colors);
		report(layout == null ? "map has no entrance room yet" : "room " + layout.room() + "px, " + layout.rooms().size() + " rooms");
	}

	private static void report(String now) {
		if (now.equals(status)) return;
		status = now;
		LOG.info("Dungeon map: {}", now);
	}

	private static void rooms(GuiGraphicsExtractor g, Minecraft mc, MapItemSavedData data, int x, int y, int size) {
		DungeonLayout l = layout;
		int minC = 6, minR = 6, maxC = 0, maxR = 0;
		for (Room room : l.rooms()) {
			for (Cell c : room.cells()) {
				minC = Math.min(minC, c.col());
				minR = Math.min(minR, c.row());
				maxC = Math.max(maxC, c.col());
				maxR = Math.max(maxR, c.row());
			}
		}
		int cw = Math.max(maxC - minC + 1, 4), ch = Math.max(maxR - minR + 1, 4);
		float s = size / (float) (Math.max(cw, ch) * l.gap() - 4);
		float ox = x + (size - (cw * l.gap() - 4) * s) / 2 - l.x(minC) * s;
		float oy = y + (size - (ch * l.gap() - 4) * s) / 2 - l.y(minR) * s;
		Map m = new Map(g, ox, oy, s);
		int room = l.room();
		for (Door d : l.doors()) {
			int dx = l.x(d.col()), dy = l.y(d.row());
			int color = doorColor(d.kind());
			if (d.vertical()) m.rect(dx + room / 2f - 2, dy + room, 4, 4, color);
			else m.rect(dx + room, dy + room / 2f - 2, 4, 4, color);
		}
		Font font = Theme.font();
		for (Room r : l.rooms()) {
			int color = roomColor(r.kind());
			float sx = 0, sy = 0;
			for (Cell c : r.cells()) {
				int cx = l.x(c.col()), cy = l.y(c.row());
				m.rect(cx, cy, room, room, color);
				if (c.right()) m.rect(cx + room, cy, 4, room, color);
				if (c.down()) m.rect(cx, cy + room, room, 4, color);
				if (c.right() && c.down() && r.cells().stream().anyMatch(o -> o.col() == c.col() + 1 && o.row() == c.row() + 1))
					m.rect(cx + room, cy + room, 4, 4, color);
				sx += cx + room / 2f;
				sy += cy + room / 2f;
			}
			String mark = switch (r.mark()) {
				case CLEARED, GREEN -> "✔";
				case FAILED -> "✖";
				case UNKNOWN -> "?";
				case NONE -> null;
			};
			if (mark == null) continue;
			int markColor = switch (r.mark()) {
				case GREEN -> Theme.GREEN;
				case FAILED -> Theme.RED;
				case UNKNOWN -> Theme.GRAY;
				default -> Theme.WHITE;
			};
			int n = r.cells().size();
			g.text(font, mark, Math.round(m.x(sx / n)) - font.width(mark) / 2, Math.round(m.y(sy / n)) - 4, markColor, true);
		}
		double px = l.mapX(mc.player.getX()), py = l.mapY(mc.player.getZ());
		MapDecoration self = null;
		double best = Double.MAX_VALUE;
		for (MapDecoration dec : data.getDecorations()) {
			if (dec.type().is(MapDecorationTypes.FRAME)) {
				self = dec;
				break;
			}
			double d = Math.hypot((dec.x() + 128) / 2.0 - px, (dec.y() + 128) / 2.0 - py);
			if (d < best) {
				best = d;
				self = dec;
			}
		}
		if (self != null) {
			px = (self.x() + 128) / 2.0;
			py = (self.y() + 128) / 2.0;
		}
		for (MapDecoration dec : data.getDecorations()) {
			if (dec == self) continue;
			double dx = (dec.x() + 128) / 2.0, dy = (dec.y() + 128) / 2.0;
			if (self == null && Math.abs(dx - px) < 3 && Math.abs(dy - py) < 3) continue;
			arrow(g, m.x((float) dx), m.y((float) dy), dec.rot() * 22.5f, Theme.AQUA);
		}
		float fx = m.x((float) px), fy = m.y((float) py);
		arrow(g, fx, fy, mc.player.getYRot(), Theme.GOLD);
		PlayerFaceExtractor.extractRenderState(g, mc.player.getSkin(), Math.round(fx) - 3, Math.round(fy) - 3, 6);
	}

	private static void arrow(GuiGraphicsExtractor g, float x, float y, float yaw, int color) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().rotate((float) Math.toRadians(yaw + 180));
		for (int i = 0; i < 4; i++) g.fill(-i, -7 + i, i + 1, -6 + i, 0xFF000000 | color);
		g.pose().popMatrix();
	}

	private static void vanilla(GuiGraphicsExtractor g, Minecraft mc, MapId id, MapItemSavedData data, int x, int y, int size) {
		mc.getMapRenderer().extractRenderState(id, data, STATE);
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(size / (float) DungeonLayout.MAP, size / (float) DungeonLayout.MAP);
		g.map(STATE);
		g.pose().popMatrix();
	}

	private static void footer(GuiGraphicsExtractor g, int x, int y) {
		var tab = WorldInfo.tab();
		String time = TabWidgets.field(tab, "Dungeon", "Time"), secrets = TabWidgets.field(tab, "Discoveries", "Secrets Found"),
				percent = TabWidgets.field(tab, "Dungeon", "Secrets Found"), crypts = TabWidgets.field(tab, "Discoveries", "Crypts");
		String line = "§6" + (time != null ? time : "--") + "  §b" + (secrets != null ? secrets : "0")
				+ (percent != null ? " §7(" + percent + ")" : "") + "  §c☠ " + (crypts != null ? crypts : "0");
		Font font = Theme.font();
		g.text(font, WorldInfo.text(line), x + (W - font.width(WorldInfo.text(line))) / 2, y + 1, Theme.WHITE, true);
	}

	private static int roomColor(DungeonLayout.Kind kind) {
		return switch (kind) {
			case NORMAL -> 0xFF7A5230;
			case ENTRANCE -> 0xFF2E8B3A;
			case BLOOD -> 0xFFB02028;
			case PUZZLE -> 0xFF8A3FC8;
			case TRAP -> 0xFFD8862F;
			case MINIBOSS -> 0xFFD8C02F;
			case FAIRY -> 0xFFE070C0;
			case UNOPENED -> 0xFF45403A;
		};
	}

	private static int doorColor(DungeonLayout.DoorKind kind) {
		return switch (kind) {
			case NORMAL -> 0xFF9A6E40;
			case WITHER -> 0xFF141414;
			case BLOOD -> 0xFFE03030;
			case UNOPENED -> 0xFF5A554E;
		};
	}

	private record Map(GuiGraphicsExtractor g, float ox, float oy, float s) {
		float x(float mx) {
			return ox + mx * s;
		}

		float y(float my) {
			return oy + my * s;
		}

		void rect(float mx, float my, float w, float h, int color) {
			g.fill(Math.round(x(mx)), Math.round(y(my)), Math.round(x(mx + w)), Math.round(y(my + h)), color);
		}
	}

	private DungeonMap() {}
}
