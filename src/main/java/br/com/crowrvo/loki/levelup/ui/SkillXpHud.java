package br.com.crowrvo.loki.levelup.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.hud.domain.HudElement;
import br.com.crowrvo.loki.hud.infra.HudLayouts;
import br.com.crowrvo.loki.hud.ui.HudPiece;
import br.com.crowrvo.loki.levelup.domain.SkillGains;
import br.com.crowrvo.loki.prices.domain.Prices;
import br.com.crowrvo.loki.profiles.ui.ProfilesScreen;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.shared.ui.Theme;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.Locale;

public final class SkillXpHud {
	private static final int W = HudElement.SKILL_XP.width, H = HudElement.SKILL_XP.height, FLOAT_MS = 1_000;
	private static final SkillGains gains = new SkillGains();
	private static float shown;
	private static String shownSkill;
	private static long frameAt;

	public static void register() {
		ClientReceiveMessageEvents.MODIFY_GAME.register((message, overlay) -> {
			if (!overlay || !enabled()) return message;
			String legacy = RawText.toLegacy(message);
			gains.read(ChatFormatting.stripFormatting(legacy), System.currentTimeMillis());
			if (SkillGains.parse(ChatFormatting.stripFormatting(legacy)) == null) return message;
			return RawText.fromLegacy(SkillGains.strip(legacy), '§');
		});
		HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, Identifier.fromNamespaceAndPath("loki", "skill_xp"), (g, delta) -> render(g));
	}

	private static final java.util.ArrayDeque<long[]> TEST = new java.util.ArrayDeque<>();

	public static void test() {
		long now = System.currentTimeMillis();
		for (int i = 0; i < 8; i++) TEST.add(new long[] {now + i * 450L, 3_300 + i * 8});
	}

	private static boolean enabled() {
		return LokiClient.CONFIG.levelUp.skillXp && LokiClient.CONFIG.hud.enabled;
	}

	private static void render(GuiGraphicsExtractor g) {
		long now = System.currentTimeMillis();
		while (!TEST.isEmpty() && TEST.getFirst()[0] <= now) gains.read("+7.8 Mining (" + String.format(Locale.ROOT, "%,d", TEST.removeFirst()[1]) + "/3.5k)", now);
		SkillGains.Gain last = gains.last();
		if (!enabled() || !gains.visible(now) || last == null) {
			HudLayouts.forget(HudElement.SKILL_XP);
			frameAt = now;
			return;
		}
		float target = (float) last.fraction();
		if (!last.skill().equals(shownSkill) || target < shown || !Theme.hudMotion()) {
			shownSkill = last.skill();
			shown = target;
		} else {
			shown = Math.min(target, shown + Math.max(0.004f, (target - shown) * 0.12f) * Math.min(4, (now - frameAt) / 16f));
		}
		frameAt = now;

		Font font = Theme.font();
		int[] xy = HudPiece.begin(g, HudElement.SKILL_XP, W, H);
		int x = xy[0], y = xy[1];
		Component name = Theme.title("§b" + last.skill() + (gains.comboHits() > 1 ? " §e+" + amount(gains.combo()) : ""));
		int nw = Math.max(90, font.width(name) + 36), nx = x + (W - nw) / 2;
		Theme.nameplate(g, nx, y, nw, 1f);
		g.item(ProfilesScreen.skillIcon(last.skill()), nx + 4, y);
		g.text(font, name, nx + 22, y + 4, Theme.WHITE, true);

		int barY = y + Theme.NAMEPLATE_H + 2;
		Theme.hudBar(g, x, barY, W, target, 0xFFE8F4A0, shown, Theme.XP_FILL, false);
		Font vanilla = Minecraft.getInstance().font;
		String text = last.maxed() ? "MAX §7" + amount(last.current()) + " XP"
				: last.percent() >= 0 ? String.format(Locale.ROOT, "%.1f%%", last.percent())
				: amount(last.current()) + "§7/§f" + amount(last.next()) + " §7(" + String.format(Locale.ROOT, "%.1f%%", target * 100) + ")";
		g.text(vanilla, text, x + (W - vanilla.width(text)) / 2, barY + 3, Theme.WHITE, true);

		double rate = gains.perHour(now);
		String info = "§3+" + amount(last.amount()) + (rate > 0 ? " §8· §7" + Prices.coins(rate) + " XP/h" : "")
				+ (!last.maxed() && last.percent() < 0 && rate > 0 ? " §8· §7" + eta((last.next() - last.current()) / rate) : "");
		Component line = RawText.fromLegacy(info, '§');
		g.text(font, line, x + (W - font.width(line)) / 2, barY + Theme.HUD_BAR_H + 2, Theme.WHITE, true);

		long since = now - gains.lastAt();
		if (Theme.hudMotion() && since < FLOAT_MS) {
			float t = since / (float) FLOAT_MS;
			int alpha = (int) (255 * (1 - t * t));
			String pop = "+" + amount(last.amount());
			int px = x + Math.round(W * shown) - vanilla.width(pop) / 2, py = barY - 2 - Math.round(14 * t);
			g.text(vanilla, pop, Math.clamp(px, x, x + W - vanilla.width(pop)), py, alpha << 24 | 0x7FFF55, true);
		}
		HudPiece.end(g);
	}

	private static String eta(double hours) {
		long minutes = Math.round(hours * 60);
		if (minutes < 1) return "<1m to level";
		if (minutes < 60) return minutes + "m to level";
		return minutes / 60 + "h " + minutes % 60 + "m to level";
	}

	private static String amount(double n) {
		if (n >= 100_000) return Prices.coins(n);
		if (n == Math.rint(n)) return String.format(Locale.ROOT, "%,d", (long) n);
		return String.format(Locale.ROOT, "%,.1f", n);
	}

	private SkillXpHud() {}
}
