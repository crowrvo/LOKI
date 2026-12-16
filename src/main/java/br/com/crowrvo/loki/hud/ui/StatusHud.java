package br.com.crowrvo.loki.hud.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.chat.tabs.infra.TabManager;
import br.com.crowrvo.loki.dev.infra.DataLog;
import br.com.crowrvo.loki.hud.HudConfig;
import br.com.crowrvo.loki.hud.domain.AbilityCost;
import br.com.crowrvo.loki.hud.domain.AbilityNotices;
import br.com.crowrvo.loki.hud.domain.ActionBarStats;
import br.com.crowrvo.loki.hud.domain.RiftClock;
import br.com.crowrvo.loki.hud.domain.ActionBarStats.Stat;
import br.com.crowrvo.loki.hud.domain.HudElement;
import br.com.crowrvo.loki.hud.domain.StatusEstimate;
import br.com.crowrvo.loki.hud.infra.HudLayouts;
import br.com.crowrvo.loki.hud.mixin.HudAccessor;
import br.com.crowrvo.loki.shared.skyblock.domain.Sidebar;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;
import br.com.crowrvo.loki.shared.skyblock.domain.Islands;
import br.com.crowrvo.loki.shared.skyblock.infra.WorldInfo;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.shared.ui.Theme;
import br.com.crowrvo.loki.shared.ui.Toasts;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;


import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

public final class StatusHud {
	private static final long STATS_TIMEOUT_MS = 4000;
	private static final int RIFT_FILL = 0xFFA040D0, RIFT_TEXT = 0xFFD890FF;
	private static final int BAR_W = 106;
	private static float shownVitality = -1;

	private static final StatusEstimate ESTIMATE = new StatusEstimate();
	private static ActionBarStats stats;
	private static long statsAt;
	private static float shownHealth = -1, shownMana = -1;
	private static final RiftClock RIFT = new RiftClock();

	public static void register() {
		Identifier early = Identifier.fromNamespaceAndPath("loki", "before_others");
		ClientReceiveMessageEvents.MODIFY_GAME.addPhaseOrdering(early, Event.DEFAULT_PHASE);
		ClientReceiveMessageEvents.MODIFY_GAME.register(early, (message, overlay) -> {
			DataLog.game(message, overlay);
			abilityFailed(message, overlay);
			return overlay ? onActionBar(message) : message;
		});
		TabManager.quietInAll(text -> alerts() && AbilityNotices.failed(text));
		HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, Identifier.fromNamespaceAndPath("loki", "status"),
				(g, delta) -> render(g));
		UseItemCallback.EVENT.register((player, level, hand) -> {
			if (level.isClientSide() && hand == InteractionHand.MAIN_HAND && ESTIMATE.known()) {
				ESTIMATE.spend(AbilityCost.of(loreOf(player.getItemInHand(hand)), true, player.isShiftKeyDown()), System.currentTimeMillis());
			}
			return InteractionResult.PASS;
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ESTIMATE.clear());
		hideWhen(VanillaHudElements.HEALTH_BAR, c -> c.health);
		hideWhen(VanillaHudElements.FOOD_BAR, c -> c.mana);
		hideWhen(VanillaHudElements.ARMOR_BAR, c -> c.defense);
		hideWhen(VanillaHudElements.AIR_BAR, c -> c.air);
		hideWhen(VanillaHudElements.MOUNT_HEALTH, c -> c.health);
		hideWhen(VanillaHudElements.EXPERIENCE_LEVEL, c -> c.experience);
		hideWhen(VanillaHudElements.INFO_BAR, c -> c.experience && !Minecraft.getInstance().player.isPassenger());
		hideWhen(VanillaHudElements.HELD_ITEM_TOOLTIP, c -> c.heldItem);
		HudElementRegistry.replaceElement(VanillaHudElements.OVERLAY_MESSAGE, original -> (g, delta) -> {
			Component message = ((HudAccessor) Minecraft.getInstance().gui.hud).loki$overlayMessage();
			if (message != null && message.getString().isBlank()) return;
			original.extractRenderState(g, delta);
		});
	}

	private static List<String> loreOf(ItemStack stack) {
		ItemLore lore = stack.get(DataComponents.LORE);
		if (lore == null) return List.of();
		return lore.lines().stream().map(l -> ChatFormatting.stripFormatting(l.getString())).toList();
	}

	private static void hideWhen(Identifier element, Predicate<HudConfig> replaced) {
		HudElementRegistry.replaceElement(element, original -> (g, delta) -> {
			HudConfig c = LokiClient.CONFIG.hud;
			if (c.enabled && c.hideVanilla && Minecraft.getInstance().player != null && replaced.test(c)) return;
			original.extractRenderState(g, delta);
		});
	}

	private static Component onActionBar(Component message) {
		String legacy = RawText.toLegacy(message);
		RIFT.read(legacy, System.currentTimeMillis());
		announcePlace(ChatFormatting.stripFormatting(legacy));
		ActionBarStats parsed = ActionBarStats.parse(ChatFormatting.stripFormatting(legacy));
		if (parsed == null) return message;
		statsAt = System.currentTimeMillis();
		ESTIMATE.update(parsed, statsAt);
		HudConfig c = LokiClient.CONFIG.hud;
		if (!c.enabled || !c.cleanActionBar) return message;
		Set<Stat> shown = EnumSet.noneOf(Stat.class);
		if (c.health) shown.add(Stat.HEALTH);
		if (c.defense) shown.add(Stat.DEFENSE);
		if (c.mana) shown.addAll(List.of(Stat.MANA, Stat.OVERFLOW));
		if (c.vitality) shown.add(Stat.VITALITY);
		if (c.pressure) shown.add(Stat.PRESSURE);
		if (c.drillFuel) shown.add(Stat.FUEL);
		if (c.water) shown.add(Stat.WATER);
		if (c.riftTime && rift()) shown.add(Stat.RIFT_TIME);
		if (c.areaToast) shown.add(Stat.PLACE);
		return RawText.fromLegacy(ActionBarStats.clean(legacy, shown), '§');
	}

	private static String lastPlace;
	private static long placeAt;

	private static void announcePlace(String plain) {
		String place = ActionBarStats.place(plain);
		HudConfig c = LokiClient.CONFIG.hud;
		if (place == null || !c.enabled || !c.areaToast) return;
		long now = System.currentTimeMillis();
		if (!place.equals(lastPlace) || now - placeAt > PLACE_REPEAT_MS) {
			String area = WorldInfo.area();
			String island = area == null || area.isEmpty() || area.equalsIgnoreCase(place) ? "" : "  \u00a78-  \u00a76" + area;
			Toasts.show("\u00a77Entering \u00a7e" + place + island, new ItemStack(Items.FILLED_MAP), Toasts.Sound.NONE);
		}
		lastPlace = place;
		placeAt = now;
	}

	private static boolean onSkyBlock() {
		return WorldInfo.skyBlockSidebar() || System.currentTimeMillis() - statsAt < STATS_TIMEOUT_MS;
	}

	private static boolean rift() {
		return Islands.RIFT.contains(WorldInfo.area());
	}

	static final int DRAWER_W = 150, DRAWER_H = Theme.BAR_WING_H, DRAWER_BAR_Y = 6, CHAIN_W = Theme.CHAIN_LINK,
			DEFENSE_W = 44, HEALTH_W = 2 * DRAWER_W + 2 * CHAIN_W + DEFENSE_W, MANA_W = 2 * DRAWER_W + 2 * CHAIN_W,
			BAR_FROM_KNOT = 26, MANA_X = 12, DRAWER_BAR_W = DRAWER_W - BAR_FROM_KNOT - 13,
			GAUGE_ROW = 10, GAUGE_TEXT_W = 34, GAUGES_W = 11 + BAR_W + 3 + GAUGE_TEXT_W,
			GAUGES_H = 2 * GAUGE_ROW - 1, TEMP_H = Theme.THERMO_H + 10, SAGA_GAP = 182 - 2 * SagaBars.W, BADGE_W = 90, BADGE_H = 9;

	private record Gauge(String glyph, float fraction, int fill, String text, int color, SagaBars.Look look, String name) {}

	private static void drawGauges(GuiGraphicsExtractor g, Font font, HudConfig c, Player p, boolean sky, int sw, int sh) {
		List<Gauge> gauges = new ArrayList<>(3);
		if (c.air && (p.isUnderWater() || p.getAirSupply() < p.getMaxAirSupply())) {
			float air = Math.max(0, p.getAirSupply()) / (float) p.getMaxAirSupply();
			gauges.add(new Gauge("air_small", air, Theme.AIR_FILL, Math.round(air * 100) + "%", Theme.AIR_FILL, SagaBars.AIR, "Air"));
		}
		if (c.pressure && sky && stats.hasPressure()) {
			gauges.add(new Gauge("pressure_small", stats.pressure() / 100f, Theme.PRESSURE_FILL, stats.pressure() + "%", Theme.PRESSURE_TEXT, SagaBars.PRESSURE, "Pressure"));
		}
		if (Theme.saga() && c.temperature && sky) {
			Sidebar side = WorldInfo.sidebar();
			if (side.cold() != Sidebar.NONE)
				gauges.add(new Gauge(null, Math.min(side.cold(), 100) / 100f, Theme.COLD_FILL, "-" + side.cold() + "❄", Theme.COLD_TEXT, SagaBars.COLD, "Cold"));
			else if (side.heat() != Sidebar.NONE)
				gauges.add(new Gauge(null, Math.min(side.heat(), 100) / 100f, Theme.HEAT_FILL, side.heat() + "♨", Theme.HEAT_TEXT, SagaBars.HEAT, "Heat"));
		}
		if (gauges.isEmpty()) {
			HudLayouts.forget(HudElement.GAUGES);
			return;
		}
		if (Theme.saga()) {
			int[] box = HudPiece.begin(g, HudElement.GAUGES, 2 * SagaBars.W + SAGA_GAP, SagaBars.ROW);
			for (int i = 0; i < Math.min(2, gauges.size()); i++) {
				Gauge gauge = gauges.get(i);
				int bw = sagaBarW(), x = i == 0 ? box[0] + SagaBars.W - bw : box[0] + SagaBars.W + SAGA_GAP;
				SagaBars.draw(g, gauge.look, x, box[1], bw, gauge.fraction, 0, null, gauge.look.danger(gauge.fraction), Theme.hudMotion());
				String text = gauge.name + " " + gauge.text;
				Theme.outlined(g, font, text, x + bw - font.width(text), box[1] + 1, gauge.color);
			}
			HudPiece.end(g);
			return;
		}
		int[] box = HudPiece.begin(g, HudElement.GAUGES, GAUGES_W, GAUGES_H);
		int y = box[1] + GAUGES_H - 9;
		for (Gauge gauge : gauges) {
			Theme.glyph(g, gauge.glyph, box[0], y, 9);
			Theme.hudBarThin(g, box[0] + 11, y + 1, BAR_W, gauge.fraction, gauge.fill);
			g.text(font, font.plainSubstrByWidth(gauge.text, GAUGE_TEXT_W), box[0] + 11 + BAR_W + 3, y + 1, gauge.color, true);
			y -= GAUGE_ROW;
		}
		HudPiece.end(g);
	}

	private static boolean riftClock(HudConfig c) {
		return c.riftTime && rift() && RIFT.active(System.currentTimeMillis());
	}

	private static void drawRiftTime(GuiGraphicsExtractor g, Font font, HudConfig c) {
		if (!rift()) RIFT.reset();
		if (!c.riftTime || !rift() || !RIFT.active(System.currentTimeMillis())) {
			HudLayouts.forget(HudElement.RIFT_TIME);
			return;
		}
		if (Theme.saga()) {
			HudLayouts.forget(HudElement.RIFT_TIME);
			return;
		}
		int fill = RIFT.paused() ? 0xFF6A6A6A : RIFT.left() < 60 ? Theme.HEALTH_FILL : RIFT_FILL;
		int side = GAUGE_TEXT_W + 3;
		int[] box = HudPiece.begin(g, HudElement.RIFT_TIME, BAR_W + 2 * side, 9);
		Theme.glyph(g, "rift_time_small", box[0] + side - 11, box[1], 9);
		Theme.hudBarThin(g, box[0] + side, box[1] + 1, BAR_W, RIFT.fraction(), fill);
		g.text(font, font.plainSubstrByWidth(RIFT.text(), GAUGE_TEXT_W), box[0] + side + BAR_W + 3, box[1] + 1, RIFT.paused() ? Theme.GRAY : RIFT_TEXT, true);
		HudPiece.end(g);
	}

	private static void drawTemperature(GuiGraphicsExtractor g, Font font, HudConfig c, boolean sky, int sw, int sh) {
		Sidebar side = WorldInfo.sidebar();
		boolean cold = sky && side.cold() != Sidebar.NONE, heat = sky && side.heat() != Sidebar.NONE;
		if (!c.temperature || !cold && !heat || Theme.saga()) {
			HudLayouts.forget(HudElement.TEMPERATURE);
			return;
		}
		int value = cold ? side.cold() : side.heat();
		int[] box = HudPiece.begin(g, HudElement.TEMPERATURE, Theme.THERMO_W, TEMP_H);
		String text = cold ? "-" + value : String.valueOf(value);
		int color = cold ? Theme.COLD_TEXT : Theme.HEAT_TEXT;
		g.text(font, text, box[0] + (Theme.THERMO_W - font.width(text)) / 2 + 1, box[1], color, true);
		Theme.thermometer(g, box[0], box[1] + 10, Math.min(value, 100) / 100f, cold ? Theme.COLD_FILL : Theme.HEAT_FILL);
		HudPiece.end(g);
	}

	public static void drawers(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		Player p = mc.player;
		HudConfig c = LokiClient.CONFIG.hud;
		if (!c.enabled || p == null || p.isSpectator()) return;
		Font font = Theme.font();
		int sw = g.guiWidth(), sh = g.guiHeight();
		stats = ESTIMATE.current(System.currentTimeMillis());
		boolean sky = stats != null && onSkyBlock();
		int push = Theme.saga() ? 2 * TRACK_ROOM : 0;
		g.pose().pushMatrix();
		g.pose().translate(0, -push);
		if (Theme.saga()) {
			if (c.health) {
				int[] box = HudPiece.begin(g, HudElement.HEALTH, SagaBars.W, 2 * SagaBars.ROW);
				int bw = sagaBarW(), bx = box[0] + SagaBars.W - bw;
				drawHealth(g, font, c, p, sky, bx, box[1] + SagaBars.ROW, bw);
				if (c.vitality && sky && stats.hasVitality() && !rift()) drawVitality(g, font, c, bx, box[1], bw);
				HudPiece.end(g);
			} else HudLayouts.forget(HudElement.HEALTH);
			if (c.defense) {
				g.pose().translate(0, push);
				int[] box = HudPiece.begin(g, HudElement.DEFENSE, BADGE_W, BADGE_H);
				drawDefenseBadge(g, font, c, p, sky, box[0], box[1]);
				HudPiece.end(g);
				g.pose().translate(0, -push);
			} else HudLayouts.forget(HudElement.DEFENSE);
		} else if (c.health || c.defense) {
			HudLayouts.forget(HudElement.DEFENSE);
			int[] box = HudPiece.begin(g, HudElement.HEALTH, HEALTH_W, DRAWER_H);
			int vitality = box[0], link = vitality + DRAWER_W, health = link + 2 * CHAIN_W + DEFENSE_W, y = box[1];
			Theme.chain(g, link, y + (DRAWER_H - Theme.CHAIN_H) / 2, 2 * CHAIN_W + DEFENSE_W);
			Theme.barWing(g, vitality, y, DRAWER_W, true);
			Theme.barWing(g, health, y, DRAWER_W, true);
			if (c.defense) drawDefense(g, font, c, p, sky, link, y, 2 * CHAIN_W + DEFENSE_W);
			if (c.health) drawHealth(g, font, c, p, sky, health + BAR_FROM_KNOT, y + DRAWER_BAR_Y, DRAWER_BAR_W);
			if (c.health && c.vitality && sky && stats.hasVitality() && !rift()) drawVitality(g, font, c, vitality + BAR_FROM_KNOT, y + DRAWER_BAR_Y, DRAWER_BAR_W);
			HudPiece.end(g);
		} else HudLayouts.forget(HudElement.HEALTH);
		if (c.mana && Theme.saga()) {
			int[] box = HudPiece.begin(g, HudElement.MANA, SagaBars.W, 2 * SagaBars.ROW);
			boolean drill = c.drillFuel && sky && stats.hasFuel(), water = c.water && sky && stats.hasWater();
			int bw = sagaBarW();
			drawMana(g, font, c, p, sky, box[0], box[1] + SagaBars.ROW, bw);
			if (drill) drawTank(g, font, c, p, box[0], box[1], stats.fuel(), stats.maxFuel(), Theme.FUEL_FILL, "fuel_small", bw);
			else if (water) drawTank(g, font, c, p, box[0], box[1], stats.water(), stats.maxWater(), Theme.WATER_FILL, "water_small", bw);
			else fuelAt = 0;
			HudPiece.end(g);
		} else if (c.mana) {
			int[] box = HudPiece.begin(g, HudElement.MANA, MANA_W, DRAWER_H);
			int link = box[0] + DRAWER_W, tank = link + 2 * CHAIN_W, y = box[1];
			boolean drill = c.drillFuel && sky && stats.hasFuel(), water = c.water && sky && stats.hasWater();
			if (drill || water) Theme.chain(g, link, y + (DRAWER_H - Theme.CHAIN_H) / 2, 2 * CHAIN_W);
			Theme.barWing(g, box[0], y, DRAWER_W, false);
			drawMana(g, font, c, p, sky, box[0] + MANA_X, y + DRAWER_BAR_Y, DRAWER_BAR_W);
			if (drill || water) {
				Theme.barWing(g, tank, y, DRAWER_W, false);
				if (drill) drawTank(g, font, c, p, tank + MANA_X, y + DRAWER_BAR_Y, stats.fuel(), stats.maxFuel(), Theme.FUEL_FILL, "fuel_small", DRAWER_BAR_W);
				else drawTank(g, font, c, p, tank + MANA_X, y + DRAWER_BAR_Y, stats.water(), stats.maxWater(), Theme.WATER_FILL, "water_small", DRAWER_BAR_W);
			} else fuelAt = 0;
			HudPiece.end(g);
		} else HudLayouts.forget(HudElement.MANA);
		g.pose().popMatrix();
	}

	private static void render(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		Player p = mc.player;
		HudConfig c = LokiClient.CONFIG.hud;
		if (!c.enabled || p == null || p.isSpectator()) return;
		if (MenuBar.lift() == 0) drawers(g);
		Font font = Theme.font();
		int sw = g.guiWidth(), sh = g.guiHeight(), cx = sw / 2, h = sh - MenuBar.lift();
		stats = ESTIMATE.current(System.currentTimeMillis());
		boolean sky = stats != null && onSkyBlock();
		int push = Theme.saga() ? 2 * TRACK_ROOM : 0;
		g.pose().pushMatrix();
		g.pose().translate(0, -push);
		drawGauges(g, font, c, p, sky, sw, sh);
		g.pose().popMatrix();
		drawRiftTime(g, font, c);
		drawTemperature(g, font, c, sky, sw, sh);
		int[] xp = HudPiece.begin(g, HudElement.EXPERIENCE, 182, Theme.SOCKET);
		if (Theme.saga() && riftClock(c)) drawRiftBar(g, font, xp[0], xp[1]);
		else if (c.experience && !p.isPassenger()) drawExperience(g, font, p, xp[0], xp[1]);
		HudPiece.end(g);
		int bottom = xp[1] - 2, mid = xp[0] + Math.round(91 * HudLayouts.scale(HudElement.EXPERIENCE));
		if (Theme.saga()) {
			mid = cx;
			if (c.health) bottom = Math.min(bottom, HudLayouts.box(HudElement.HEALTH, sw, sh)[1] - 2 - push);
			if (c.mana) bottom = Math.min(bottom, HudLayouts.box(HudElement.MANA, sw, sh)[1] - 2 - push);
		}
		if (c.heldItem) bottom = drawHeldItem(g, font, mid, bottom);
		drawAlerts(g, font, mid, bottom);
		if (c.hotbar) Theme.hotbarGem(g, cx - 91 + MenuBar.hotbarShift() + p.getInventory().getSelectedSlot() * 20, h - 22);
	}

	private static final long PLACE_REPEAT_MS = 60_000;
	private static final int HELD_PAD_X = 16, HELD_H = 20;

	private static int drawHeldItem(GuiGraphicsExtractor g, Font font, int cx, int bottom) {
		HudAccessor hud = (HudAccessor) Minecraft.getInstance().gui.hud;
		ItemStack stack = hud.loki$lastToolHighlight();
		int timer = hud.loki$toolHighlightTimer();
		if (timer <= 0 || stack.isEmpty()) return bottom;
		float alpha = Math.min(1f, timer / 10f);
		Component name = Theme.title(Component.empty().append(stack.getHoverName()).withStyle(stack.getRarity().color()));
		int w = font.width(name) + 2 * HELD_PAD_X, h = HELD_H, y = bottom - h;
		Theme.nameplate(g, cx - w / 2, y, w, h, alpha);
		g.text(font, name, cx - font.width(name) / 2, y + (h - 8) / 2, ARGB.white(alpha), true);
		return y - 2;
	}

	private record Alert(String text, String key, long at) {}

	private static final List<Alert> ALERTS = new ArrayList<>();
	private static final long ALERT_MS = 2500, ALERT_FADE_MS = 400;
	private static final int ALERT_COLOR = 0xFFFF5555, MAX_ALERTS = 3;

	private static boolean alerts() {
		HudConfig c = LokiClient.CONFIG.hud;
		return c.enabled && c.abilityAlerts;
	}

	private static void abilityFailed(Component message, boolean overlay) {
		String plain = ChatFormatting.stripFormatting(message.getString());
		if (!(overlay ? AbilityNotices.failedIn(plain) : AbilityNotices.failed(plain))) return;
		long now = System.currentTimeMillis();
		ESTIMATE.reject(now);
		if (overlay || !alerts()) return;
		String key = AbilityNotices.key(plain);
		ALERTS.removeIf(a -> a.key.equals(key));
		ALERTS.add(new Alert(plain.strip(), key, now));
		if (ALERTS.size() > MAX_ALERTS) ALERTS.removeFirst();
	}

	private static void drawAlerts(GuiGraphicsExtractor g, Font font, int cx, int bottom) {
		long now = System.currentTimeMillis();
		ALERTS.removeIf(a -> now - a.at > ALERT_MS);
		int y = bottom;
		for (int i = ALERTS.size() - 1; i >= 0; i--) {
			Alert a = ALERTS.get(i);
			float alpha = Math.clamp((ALERT_MS - (now - a.at)) / (float) ALERT_FADE_MS, 0.05f, 1f);
			y -= font.lineHeight + 2;
			Theme.outlined(g, font, a.text, cx - font.width(a.text) / 2, y, ARGB.color(Math.round(alpha * 255), ALERT_COLOR));
		}
	}

	private static void drawHealth(GuiGraphicsExtractor g, Font font, HudConfig c, Player p, boolean sky, int x, int y, int w) {
		float cur, max, extra;
		if (sky && stats.hasHealth() && !rift()) {
			max = stats.maxHealth();
			cur = Math.min(stats.health(), max);
			extra = Math.max(0, stats.health() - max);
		} else {
			cur = p.getHealth();
			max = p.getMaxHealth();
			extra = p.getAbsorptionAmount();
		}
		shownHealth = ease(shownHealth, max > 0 ? cur / max : 0);
		if (Theme.saga()) {
			float total = max + extra;
			SagaBars.draw(g, SagaBars.HEALTH, x, y, w, total > 0 ? shownHealth * max / total : 0, total > 0 ? extra / total : 0,
					SagaBars.ABSORPTION, SagaBars.HEALTH.danger(max > 0 ? cur / max : 0), Theme.hudMotion());
			if (c.numbers) sagaLabel(g, font, x, y, w, num(cur), num(max), extra > 0 ? "+" + num(extra) : null, Theme.GOLD);
			return;
		}
		Theme.hudBar(g, x, y, w, shownHealth, Theme.HEALTH_FILL, max > 0 ? Math.min(1, extra / max) : 0, Theme.GOLD_FILL, Theme.hudMotion());
		medallion(g, c, "health", x - 6, y - 4, Theme.HEALTH_FILL);
		if (c.numbers) label(g, font, x + 15, x + w - 12, y, num(cur + extra) + "/" + num(max), extra > 0 ? Theme.GOLD : Theme.WHITE);
	}

	private static void drawVitality(GuiGraphicsExtractor g, Font font, HudConfig c, int x, int y, int w) {
		float max = stats.maxVitality();
		shownVitality = ease(shownVitality, max > 0 ? stats.vitality() / max : 0);
		if (Theme.saga()) {
			SagaBars.draw(g, SagaBars.VITALITY, x, y, w, shownVitality, 0, null, 0, Theme.hudMotion());
			if (c.numbers) sagaLabel(g, font, x, y, w, num(stats.vitality()), num(max), null, 0);
			return;
		}
		Theme.hudBar(g, x, y, w, shownVitality, Theme.VITALITY_FILL, 0, 0, Theme.hudMotion());
		medallion(g, c, "vitality", x - 6, y - 4, Theme.VITALITY_FILL);
		if (c.numbers) label(g, font, x + 15, x + w - 12, y, num(stats.vitality()) + "/" + num(max), Theme.WHITE);
	}

	private static void drawMana(GuiGraphicsExtractor g, Font font, HudConfig c, Player p, boolean sky, int x, int y, int w) {
		if (Theme.saga()) {
			drawSagaMana(g, font, c, p, sky, x, y, w);
			return;
		}
		int iconX = x + w - Theme.ICON + 6;
		if (sky && stats.hasMana()) {
			float max = stats.maxMana(), total = stats.mana() + stats.overflowMana(), scale = Math.max(max, total);
			shownMana = ease(shownMana, scale > 0 ? total / scale : 0);
			float manaPart = total > 0 ? shownMana * stats.mana() / total : 0;
			Theme.hudBarSplit(g, x, y, w, manaPart, Theme.MANA_FILL, shownMana - manaPart, Theme.OVERFLOW_FILL, Theme.hudMotion());
			medallion(g, c, "mana", iconX, y - 4, Theme.MANA_FILL);
			if (c.numbers) {
				label(g, font, x + 12, iconX, y, num(total) + "/" + num(max), stats.overflowMana() > 0 ? Theme.AQUA : Theme.WHITE);
			}
		} else if (sky) {
			Theme.hudBar(g, x, y, w, 0, Theme.MANA_FILL, 0, 0, false);
			medallion(g, c, "mana", iconX, y - 4, Theme.MANA_FILL);
			if (c.numbers) label(g, font, x + 12, iconX, y, "?", Theme.GRAY);
		} else {
			int food = p.getFoodData().getFoodLevel();
			shownMana = ease(shownMana, food / 20f);
			Theme.hudBar(g, x, y, w, shownMana, Theme.FOOD_FILL, 0, 0, false);
			medallion(g, c, "food", iconX, y - 4, Theme.FOOD_FILL);
			if (c.numbers) label(g, font, x + 12, iconX, y, food + "/20", Theme.WHITE);
		}
	}

	private static void drawSagaMana(GuiGraphicsExtractor g, Font font, HudConfig c, Player p, boolean sky, int x, int y, int w) {
		boolean motion = Theme.hudMotion();
		if (sky && stats.hasMana()) {
			float max = stats.maxMana(), total = stats.mana() + stats.overflowMana(), scale = Math.max(max, total);
			shownMana = ease(shownMana, scale > 0 ? total / scale : 0);
			float manaPart = total > 0 ? shownMana * stats.mana() / total : 0;
			SagaBars.draw(g, SagaBars.MANA, x, y, w, manaPart, shownMana - manaPart, SagaBars.OVERFLOW, 0, motion);
			if (c.numbers) sagaLabel(g, font, x, y, w, num(stats.mana()), num(max),
					stats.overflowMana() > 0 ? "+" + num(stats.overflowMana()) : null, 0xFFB57BFF);
		} else if (sky) {
			SagaBars.draw(g, SagaBars.MANA, x, y, w, 0, 0, null, 0, false);
			if (c.numbers) sagaLabel(g, font, x, y, w, "?", null, null, 0);
		} else {
			int food = p.getFoodData().getFoodLevel();
			shownMana = ease(shownMana, food / 20f);
			SagaBars.draw(g, SagaBars.FOOD, x, y, w, shownMana, 0, null, 0, motion);
			if (c.numbers) sagaLabel(g, font, x, y, w, String.valueOf(food), "20", null, 0);
		}
	}

	private static final int MUTED = 0xFFA99A80;

	private static void sagaLabel(GuiGraphicsExtractor g, Font font, int x, int y, int w, String value, String max, String extra, int extraColor) {
		for (int pass = 0; pass < 3; pass++) {
			if (pass == 1) {
				value = value.replace(",", "");
				if (max != null) max = max.replace(",", "");
				if (extra != null) extra = extra.replace(",", "");
			}
			if (pass == 2) max = null;
			String rest = max == null ? "" : " / " + max, tail = extra == null ? "" : " " + extra;
			int width = font.width(value + rest + tail);
			if (width > w - 9 && pass < 2) continue;
			int tx = x + w - width;
			Theme.outlined(g, font, value, tx, y + 1, Theme.WHITE);
			tx += font.width(value);
			if (!rest.isEmpty()) Theme.outlined(g, font, rest, tx, y + 1, MUTED);
			tx += font.width(rest);
			if (!tail.isEmpty()) Theme.outlined(g, font, tail, tx, y + 1, extraColor);
			return;
		}
	}

	private static float fuelLevel, fuelSpeed, fuelTilt, fuelTiltSpeed, lastYaw;
	private static double lastVx, lastVz;
	private static long fuelAt;

	private static void drawTank(GuiGraphicsExtractor g, Font font, HudConfig c, Player p, int x, int y, int amount, int max, int fill, String glyph, int w) {
		slosh(p, max > 0 ? Math.min(1, amount / (float) max) : 0);
		if (Theme.saga()) {
			SagaBars.draw(g, fill == Theme.FUEL_FILL ? SagaBars.FUEL : SagaBars.WATER, x, y, w, fuelLevel, 0, null, 0, Theme.hudMotion());
			if (c.numbers) sagaLabel(g, font, x, y, w, num(amount), num(max), null, 0);
			return;
		}
		Theme.fuelBar(g, x, y, w, fuelLevel, fuelTilt, fill, Theme.hudMotion());
		int iconX = x + w - Theme.ICON + 6;
		if (Theme.saga()) medallion(g, c, glyph.replace("_small", ""), iconX, y - 4, fill);
		else {
			Theme.socket(g, iconX, y - 4);
			Theme.glyph(g, glyph, iconX + 7, y + 2, 9);
			if (c.runeGlow) Theme.runeGlow(g, iconX + Theme.ICON / 2, y - 4 + Theme.ICON / 2, fill);
		}
		if (c.numbers) label(g, font, x + 12, iconX, y, num(amount) + "/" + num(max), Theme.WHITE);
	}

	private static void slosh(Player p, float target) {
		long now = System.nanoTime();
		var v = p.getDeltaMovement();
		float yaw = p.getYRot();
		if (fuelAt == 0 || !Theme.hudMotion()) {
			fuelLevel = target;
			fuelSpeed = fuelTilt = fuelTiltSpeed = 0;
		} else {
			float dt = Math.min(0.1f, (now - fuelAt) / 1e9f);
			double rad = Math.toRadians(yaw), dvx = v.x - lastVx, dvz = v.z - lastVz;
			double sideways = -dvx * Math.cos(rad) - dvz * Math.sin(rad);
			fuelTiltSpeed += (float) (-sideways * 150 - Mth.wrapDegrees(yaw - lastYaw) * 0.6);
			fuelTiltSpeed += (-60 * fuelTilt - 5 * fuelTiltSpeed) * dt;
			fuelTilt = Math.clamp(fuelTilt + fuelTiltSpeed * dt, -4, 4);
			fuelSpeed += (40 * (target - fuelLevel) - 7 * fuelSpeed) * dt;
			fuelLevel = Math.clamp(fuelLevel + fuelSpeed * dt, 0, 1);
		}
		fuelAt = now;
		lastVx = v.x;
		lastVz = v.z;
		lastYaw = yaw;
	}

	private static void drawDefense(GuiGraphicsExtractor g, Font font, HudConfig c, Player p, boolean sky, int x, int y, int span) {
		if (sky && rift()) return;
		int value = sky ? (stats.hasDefense() ? stats.defense() : ActionBarStats.NONE) : p.getArmorValue();
		if (value <= 0) return;
		String text = num(value);
		int overlap = 10;
		if (Theme.ICON - overlap + font.width(text) + 5 > span) text = text.replace(",", "");
		int w = Theme.ICON - overlap + font.width(text) + 5, total = overlap + w;
		int mx = x + (span - total) / 2, sx = mx + overlap, sy = y + (DRAWER_H - Theme.SOCKET) / 2;
		Theme.socketWide(g, sx, sy, w);
		g.text(font, text, mx + Theme.ICON + 1, sy + 7, Theme.GREEN, true);
		medallion(g, c, "defense", mx, sy, Theme.GREEN);
	}

	private static void drawDefenseBadge(GuiGraphicsExtractor g, Font font, HudConfig c, Player p, boolean sky, int x, int y) {
		int value = sky && rift() ? ActionBarStats.NONE : sky ? (stats.hasDefense() ? stats.defense() : ActionBarStats.NONE) : p.getArmorValue();
		if (value > 0) {
			String text = num(value);
			Theme.glyph(g, "shield_small", x + 1, y, 7, 8);
			Theme.outlined(g, font, text, x + 11, y + 1, Theme.GREEN);
			x += 11 + font.width(text) + 8;
		}
		String speed = sky ? TabWidgets.field(WorldInfo.tab(), null, "Speed") : null;
		if (speed == null || speed.isEmpty()) return;
		Theme.glyph(g, "speed_small", x, y, 9);
		Theme.outlined(g, font, speed, x + 11, y + 1, Theme.WHITE);
	}

	private static final int TRACK_ROOM = 4;

	private static int sagaBarW() {
		return (MenuBar.hotbarSlots() * 20 + 2 - SAGA_GAP) / 2;
	}

	private static void sagaTrack(GuiGraphicsExtractor g, Font font, int x, int y, SagaBars.Look look, float value, String text, int color) {
		int span = MenuBar.hotbarSlots() * 20 + 2, x0 = x + (182 - span) / 2, top = y + Theme.SOCKET - SagaBars.ROW, tw = font.width(text) + 3;
		Theme.outlined(g, font, text, x0, top + SagaBars.LINE - 3, color);
		SagaBars.draw(g, look, x0 + tw, top, span - tw, value, 0, null, look.danger(value), Theme.hudMotion());
	}

	private static float shownXp = -1;
	private static int shownLevel = -1;

	private static void drawRiftBar(GuiGraphicsExtractor g, Font font, int x, int y) {
		sagaTrack(g, font, x, y - TRACK_ROOM, RIFT.paused() ? SagaBars.PAUSED : SagaBars.RIFT, RIFT.fraction(), RIFT.text(), RIFT.paused() ? Theme.GRAY : RIFT_TEXT);
	}

	private static void drawExperience(GuiGraphicsExtractor g, Font font, Player p, int x, int y) {
		if (Theme.saga()) {
			if (p.experienceLevel != shownLevel) shownXp = p.experienceProgress;
			shownLevel = p.experienceLevel;
			shownXp = Theme.hudMotion() ? ease(shownXp, p.experienceProgress) : p.experienceProgress;
			sagaTrack(g, font, x, y - TRACK_ROOM, SagaBars.XP, shownXp, String.valueOf(p.experienceLevel), 0xFF80FF20);
			return;
		}
		Theme.hudBarThin(g, x, y + (Theme.SOCKET - Theme.HUD_THIN_H) / 2, 182, p.experienceProgress, Theme.XP_FILL);
		String level = String.valueOf(p.experienceLevel);
		int textW = font.width(level) - 1, cx = x + 91;
		int sw = Math.max(Theme.SOCKET, textW + 14);
		if (sw == Theme.SOCKET) Theme.socket(g, cx - sw / 2, y);
		else Theme.socketWide(g, cx - sw / 2, y, sw);
		int tx = cx - textW / 2, ty = y + 7;
		for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) g.text(font, level, tx + d[0], ty + d[1], 0xFF000000, false);
		g.text(font, level, tx, ty, 0xFF80FF20, false);
	}

	private static void medallion(GuiGraphicsExtractor g, HudConfig c, String name, int x, int y, int glow) {
		if (Theme.saga()) {
			rune(g, name, x + Theme.ICON / 2, y + Theme.ICON / 2, glow);
			return;
		}
		Theme.icon(g, name, x, y);
		if (c.runeGlow) Theme.runeGlow(g, x + Theme.ICON / 2, y + Theme.ICON / 2, glow);
	}

	private static void rune(GuiGraphicsExtractor g, String name, int cx, int cy, int color) {
		switch (name) {
			case "health", "vitality", "mana", "fuel", "water" -> Theme.glyph(g, name + "_small", cx - 4, cy - 4, 9);
			case "defense" -> Theme.glyph(g, "shield_small", cx - 3, cy - 4, 7, 8);
			default -> Theme.outlined(g, Theme.font(), "\u25CF", cx - 3, cy - 4, color);
		}
	}

	private static void label(GuiGraphicsExtractor g, Font font, int from, int to, int y, String text, int color) {
		if (font.width(text) > to - from) text = text.replace(",", "");
		int tx = from + (to - from - font.width(text)) / 2 + 1;
		if (Theme.saga()) Theme.outlined(g, font, text, tx, y + 3, color);
		else g.text(font, text, tx, y + 3, color, true);
	}

	private static float ease(float shown, float target) {
		if (shown < 0 || Math.abs(shown - target) < 0.002f) return target;
		return shown + (target - shown) * 0.2f;
	}

	private static String num(float v) {
		int n = Math.round(v);
		return n >= 10000 ? String.format("%.1fk", n / 1000f) : String.format("%,d", n);
	}

	private StatusHud() {}
}
