package br.com.crowrvo.loki.nameplates.ui;

import br.com.crowrvo.loki.dungeon.infra.DungeonFocus;
import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.nameplates.NameplatesConfig;
import br.com.crowrvo.loki.nameplates.domain.MobTag;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.shared.ui.Theme;
import br.com.crowrvo.loki.shared.ui.WorldProjection;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public final class Nameplates {
	private record Parsed(Component name, MobTag tag) {}

	private record Plate(ArmorStand stand, double distance) {}

	private record Sight(boolean clear, int at) {}

	private static final int COLLECT_TICKS = 2, SIGHT_TICKS = 4;
	private static final Map<Entity, Parsed> PARSED = new WeakHashMap<>();
	private static final Map<Entity, Sight> SIGHT = new WeakHashMap<>();
	private static int tick;
	private static List<Plate> plates = List.of();

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(Nameplates::collect);
		HudElementRegistry.attachElementBefore(VanillaHudElements.CROSSHAIR, Identifier.fromNamespaceAndPath("loki", "nameplates"),
				g -> render(g, g.deltaTracker().getGameTimeDeltaPartialTick(true)));
	}

	public static boolean replaces(Entity entity) {
		return LokiClient.CONFIG.nameplates.enabled && !DungeonFocus.hidesWorld() && entity instanceof ArmorStand && tag(entity) != null;
	}

	private static MobTag tag(Entity entity) {
		Component name = entity.getCustomName();
		if (name == null) return null;
		Parsed p = PARSED.get(entity);
		if (p == null || p.name != name) {
			p = new Parsed(name, MobTag.parse(RawText.toLegacy(name)));
			PARSED.put(entity, p);
		}
		return p.tag;
	}

	private static void collect(Minecraft mc) {
		NameplatesConfig c = LokiClient.CONFIG.nameplates;
		if (!c.enabled || DungeonFocus.hidesWorld() || mc.level == null || mc.player == null) {
			plates = List.of();
			return;
		}
		if (++tick % COLLECT_TICKS != 0) return;
		List<Plate> found = new ArrayList<>();
		double max = c.range * c.range;
		for (Entity e : mc.level.entitiesForRendering()) {
			if (!(e instanceof ArmorStand stand) || !e.hasCustomName()) continue;
			double d = e.distanceToSqr(mc.player);
			if (d > max) continue;
			if (tag(e) != null) found.add(new Plate(stand, Math.sqrt(d)));
		}
		found.sort(Comparator.comparingDouble(Plate::distance));
		List<Plate> shown = new ArrayList<>();
		for (Plate p : found) {
			if (shown.size() >= c.maxPlates) break;
			if (clear(mc, p.stand)) shown.add(p);
		}
		plates = shown.reversed();
	}

	private static boolean clear(Minecraft mc, Entity stand) {
		Sight s = SIGHT.get(stand);
		if (s == null || tick - s.at() >= SIGHT_TICKS) {
			s = new Sight(mc.player.hasLineOfSight(stand), tick);
			SIGHT.put(stand, s);
		}
		return s.clear();
	}

	private static void render(GuiGraphicsExtractor g, float partial) {
		if (plates.isEmpty()) return;
		NameplatesConfig c = LokiClient.CONFIG.nameplates;
		Font font = Theme.font();
		for (Plate p : plates) {
			MobTag tag = p.stand.isRemoved() ? null : tag(p.stand);
			if (tag == null) continue;
			Vec3 at = p.stand.getPosition(partial).add(0, p.stand.getBbHeight() + 0.35, 0);
			float[] s = WorldProjection.screen(g, at);
			if (s == null) continue;
			float sx = s[0], sy = s[1];
			float scale = (float) Math.clamp(1.25 - p.distance / (c.range * 1.2), 0.5, 1);
			g.pose().pushMatrix();
			g.pose().translate(sx, sy);
			g.pose().scale(scale, scale);
			draw(g, font, tag, c.numbers && scale >= 0.8f);
			g.pose().popMatrix();
		}
	}

	private static void draw(GuiGraphicsExtractor g, Font font, MobTag t, boolean numbers) {
		String level = t.level() < 0 ? "" : "§e" + t.level() + " ";
		Component name = Theme.title(level + "§" + t.color() + t.name());
		int w = Math.max(font.width(name) + 16, 64), x = -w / 2, y = -Theme.NAMEPLATE_H - Theme.HUD_THIN_H;
		float alpha = t.dead() ? 0.45f : 1f;
		Theme.nameplate(g, x, y, w, alpha);
		g.text(font, name, x + (w - font.width(name)) / 2, y + 4, (int) (alpha * 255) << 24 | 0xFFFFFF, true);
		if (t.dead()) return;
		Theme.hudBarThin(g, x, y + Theme.NAMEPLATE_H - 1, w, (float) t.fraction(), health(t.fraction()));
		if (!numbers) return;
		String hp = t.maxHealth() == null ? t.health() : t.health() + "/" + t.maxHealth();
		Font vanilla = Minecraft.getInstance().font;
		g.text(vanilla, hp, -vanilla.width(hp) / 2, y + Theme.NAMEPLATE_H + Theme.HUD_THIN_H, 0xFFFFFFFF, true);
	}

	private static int health(double fraction) {
		return fraction > 0.5 ? 0xFF4CB04C : fraction > 0.25 ? 0xFFE0B030 : 0xFFC83C3C;
	}

	private Nameplates() {}
}
