package br.com.crowrvo.loki.discovery.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.chat.tabs.infra.ChatLog;
import br.com.crowrvo.loki.discovery.DiscoveryConfig;
import br.com.crowrvo.loki.discovery.domain.Discoveries;
import br.com.crowrvo.loki.shared.skyblock.infra.WorldInfo;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.shared.ui.Theme;
import br.com.crowrvo.loki.shared.ui.UiSounds;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Random;

public final class AreaCinematic {
	private static final long LENGTH = 6500, STILL = 2800, OUT = 900, PAIR_MS = 300, TIPS_MS = 3000;
	private static final int GOLD = 0xC99A2E, LIGHT = 0xE8C060, MAX_TIPS = 4;
	private static final String RUNES = "ᚠᚢᚦᚨᚱᚲᚷᚹᚺᚾᛁᛃᛇᛈᛉᛊᛏᛒᛖᛗᛚᛜᛞᛟ";
	private static final String HEADER = "NEW AREA DISCOVERED";
	private static final Random RANDOM = new Random();

	private static final class Shown {
		final Discoveries.Area area;
		final List<String> tips = new ArrayList<>();
		final long at = System.currentTimeMillis();

		Shown(Discoveries.Area area) {
			this.area = area;
		}
	}

	private static final Deque<Shown> QUEUE = new ArrayDeque<>();
	private static final List<float[]> MOTES = new ArrayList<>();
	private static final Discoveries.Notes NOTES = new Discoveries.Notes();
	private static Shown current, latest;
	private static long start, lastFrame, titleAt, bannerAt;
	private static String title;
	private static int letters;
	private static boolean chimed;

	public static void register() {
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			if (overlay) return;
			String tip = NOTES.feed(RawText.toLegacy(message));
			if (tip != null && latest != null && System.currentTimeMillis() - latest.at < TIPS_MS && latest.tips.size() < MAX_TIPS) latest.tips.add(tip);
		});
		ChatLog.block(line -> line.equals("NEW AREA DISCOVERED!"), AreaCinematic::on);
		HudElementRegistry.attachElementAfter(VanillaHudElements.BOSS_BAR, Identifier.fromNamespaceAndPath("loki", "area_discovery"), (g, delta) -> AreaCinematic.render(g));
	}

	private static boolean on() {
		return LokiClient.CONFIG.discovery.areas && WorldInfo.skyBlockSidebar();
	}

	public static boolean onTitle(Component text) {
		if (!on()) return false;
		String legacy = RawText.toLegacy(text);
		long now = System.currentTimeMillis();
		if (now - bannerAt < PAIR_MS) {
			bannerAt = 0;
			show(legacy);
			return true;
		}
		title = legacy;
		titleAt = now;
		return false;
	}

	public static boolean onSubtitle(Component text) {
		if (!on() || !Discoveries.banner(RawText.toLegacy(text))) return false;
		if (title != null && System.currentTimeMillis() - titleAt < PAIR_MS) {
			show(title);
			title = null;
		} else bannerAt = System.currentTimeMillis();
		return true;
	}

	public static void show(String legacyName) {
		Discoveries.Area area = Discoveries.area(legacyName);
		if (area == null) return;
		latest = new Shown(area);
		QUEUE.add(latest);
	}

	public static boolean busy() {
		return current != null || !QUEUE.isEmpty();
	}

	public static void tip(String legacy) {
		if (latest != null && latest.tips.size() < MAX_TIPS) latest.tips.add(legacy);
	}

	private static void play(SoundEvent sound, float pitch, float volume) {
		if (LokiClient.CONFIG.discovery.sound) UiSounds.play(sound, pitch, volume);
	}

	private static void play(Holder<SoundEvent> sound, float pitch, float volume) {
		if (LokiClient.CONFIG.discovery.sound) UiSounds.play(sound, pitch, volume);
	}

	private static void render(GuiGraphicsExtractor g) {
		long now = System.currentTimeMillis();
		float dt = lastFrame == 0 ? 0 : Math.min((now - lastFrame) / 1000f, 0.1f);
		lastFrame = now;
		if (current != null && now - start > LENGTH) current = null;
		if (current == null) {
			current = QUEUE.poll();
			if (current == null) return;
			start = now;
			letters = 0;
			chimed = false;
			MOTES.clear();
			play(SoundEvents.AMETHYST_BLOCK_RESONATE, 0.6f, 1f);
			play(SoundEvents.BEACON_ACTIVATE, 0.7f, 0.45f);
		}
		long elapsed = now - start;
		boolean motion = Theme.hudMotion();
		long t = motion ? elapsed : STILL;
		float out = elapsed > LENGTH - OUT ? (LENGTH - elapsed) / (float) OUT : 1f;
		int w = g.guiWidth();
		float cx = w / 2f, cy = g.guiHeight() * 0.27f;
		Font font = Theme.font();

		float open = ease(clamp(t / 600f)) * (0.35f + 0.65f * ease(out));
		int bh = Math.round(30 * open), half = Math.round(open * w * 0.36f), icy = Math.round(cy);
		band(g, w, cx, icy, bh, out);

		int top = icy - bh, bottom = icy + bh;
		g.fill(Math.round(cx) - half, top, Math.round(cx) + half, top + 1, alpha(out * 0.95f) | GOLD);
		g.fill(Math.round(cx) - half, bottom, Math.round(cx) + half, bottom + 1, alpha(out * 0.95f) | GOLD);
		g.fill(Math.round(cx) - half / 2, top + 2, Math.round(cx) + half / 2, top + 3, alpha(out * 0.4f) | GOLD);
		g.fill(Math.round(cx) - half / 2, bottom - 2, Math.round(cx) + half / 2, bottom - 1, alpha(out * 0.4f) | GOLD);
		if (out > 0.3f && half > 6) {
			for (int side = -1; side <= 1; side += 2) {
				Theme.gem(g, Math.round(cx) + side * half - 3, top - 3, 0xFF000000 | LIGHT);
				Theme.gem(g, Math.round(cx) + side * half - 3, bottom - 3, 0xFF000000 | LIGHT);
			}
		}
		if (bh > 20) runes(g, cx, half, top + 5, bottom - 12, t, out);

		float headIn = ease(clamp((t - 200) / 700f));
		float tracking = 1 + 6 * (1 - ease(clamp((t - 200) / 1100f)));
		spaced(g, font, "§6" + HEADER, cx, icy - 17, tracking, alpha(headIn * out) | 0xFFFFFF);
		int sw = Math.round(width(font, HEADER, tracking) / 2f) + 10;
		if (headIn > 0.05f) {
			text(g, font, Component.literal("✦"), cx - sw, icy - 17, 1f, alpha(headIn * out) | LIGHT);
			text(g, font, Component.literal("✦"), cx + sw, icy - 17, 1f, alpha(headIn * out) | LIGHT);
		}

		name(g, font, current.area, cx, icy + 6, t, out, motion);
		if (motion) motes(g, dt, cx, half, top, bottom, elapsed, out);
		if (LokiClient.CONFIG.discovery.tips) tips(g, font, cx, bottom + 8, t, out);
	}

	private static void band(GuiGraphicsExtractor g, int w, float cx, int cy, int bh, float out) {
		if (bh <= 0) return;
		int step = 6;
		for (int x = 0; x < w; x += step) {
			float d = Math.abs(x + step / 2f - cx) / (w / 2f);
			float a = 0.68f * (1 - d * d) * out;
			if (a <= 0.01f) continue;
			g.fill(x, cy - bh, x + step, cy + bh, alpha(a) | 0x0A0604);
			g.fill(x, cy - bh - 4, x + step, cy - bh, alpha(a * 0.35f) | 0x0A0604);
			g.fill(x, cy + bh, x + step, cy + bh + 4, alpha(a * 0.35f) | 0x0A0604);
		}
	}

	private static void runes(GuiGraphicsExtractor g, float cx, int half, int y1, int y2, long t, float out) {
		Font vanilla = Minecraft.getInstance().font;
		float shift = t / 45f;
		int gap = 11;
		for (int row = 0; row < 2; row++) {
			int y = row == 0 ? y1 : y2;
			float dir = row == 0 ? 1 : -1;
			for (int i = -half / gap - 1; i <= half / gap + 1; i++) {
				float x = cx + i * gap + (dir * shift) % gap;
				float d = Math.abs(x - cx) / Math.max(1, half);
				if (d > 1) continue;
				int index = Math.floorMod(i * 7 + (int) Math.floor(dir * shift / gap) * (row == 0 ? -1 : 1) + row * 5, RUNES.length());
				float a = 0.32f * (1 - d * d) * out;
				String r = String.valueOf(RUNES.charAt(index));
				g.text(vanilla, r, Math.round(x - vanilla.width(r) / 2f), y, alpha(a) | LIGHT, false);
			}
		}
	}

	private static void name(GuiGraphicsExtractor g, Font font, Discoveries.Area area, float cx, float cy, long t, float out, boolean motion) {
		String text = area.name();
		float scale = Math.min(2.4f, 0.7f * g.guiWidth() / Math.max(1, font.width(Theme.title(area.colors() + text))));
		float total = font.width(Theme.title(area.colors() + text)) * scale, left = cx - total / 2;
		long begin = 700, per = Math.max(35, Math.min(80, 900 / Math.max(1, text.length())));
		int shown = 0;
		for (int i = 0; i < text.length(); i++) {
			float p = clamp((t - begin - i * per) / 320f);
			if (p <= 0) break;
			shown = i + 1;
			char ch = text.charAt(i);
			if (ch == ' ') continue;
			Component letter = Theme.title(area.colors() + ch);
			float x = left + font.width(Theme.title(area.colors() + text.substring(0, i))) * scale + font.width(letter) * scale / 2;
			float rise = (1 - ease(p)) * -12;
			float pop = 1 + (1 - ease(p)) * 0.5f;
			text(g, font, letter, x, cy + rise, scale * pop, alpha(p * out) | 0xFFFFFF);
		}
		if (motion && shown > letters) {
			for (int i = letters; i < shown; i++)
				if (text.charAt(i) != ' ') play(SoundEvents.NOTE_BLOCK_CHIME, 0.7f + 0.9f * i / Math.max(1, text.length()), 0.12f);
			letters = shown;
		}
		long done = begin + text.length() * per + 320;
		if (t >= done && !chimed) {
			chimed = true;
			play(SoundEvents.NOTE_BLOCK_BELL, 0.75f, 0.6f);
			play(SoundEvents.AMETHYST_BLOCK_CHIME, 0.8f, 1f);
		}
		float sweep = clamp((t - done) / 700f);
		if (motion && sweep > 0 && sweep < 1) {
			int h = Math.round(9 * scale), y = Math.round(cy - h / 2f);
			int x = Math.round(left - 16 + (total + 32) * sweep);
			g.enableScissor(Math.round(left), y, Math.round(left + total), y + h);
			g.fill(x, y, x + 5, y + h, alpha(0.35f * out) | 0xFFF4D0);
			g.fill(x - 6, y, x, y + h, alpha(0.15f * out) | 0xFFF4D0);
			g.disableScissor();
		}
	}

	private static void motes(GuiGraphicsExtractor g, float dt, float cx, int half, int top, int bottom, long elapsed, float out) {
		if (elapsed < LENGTH - OUT && RANDOM.nextFloat() < 0.6f)
			MOTES.add(new float[]{cx + (RANDOM.nextFloat() * 2 - 1) * half, bottom - 2, (RANDOM.nextFloat() - 0.5f) * 6, -8 - RANDOM.nextFloat() * 14, 0});
		for (int i = MOTES.size() - 1; i >= 0; i--) {
			float[] m = MOTES.get(i);
			m[4] += dt;
			m[0] += m[2] * dt;
			m[1] += m[3] * dt;
			float life = 1 - m[4] / 2.4f;
			if (life <= 0 || m[1] < top) {
				MOTES.remove(i);
				continue;
			}
			int x = Math.round(m[0]), y = Math.round(m[1]);
			g.fill(x, y, x + 1, y + 1, alpha(life * 0.8f * out) | LIGHT);
		}
	}

	private static void tips(GuiGraphicsExtractor g, Font font, float cx, int y, long t, float out) {
		List<String> tips = current.tips;
		if (tips.isEmpty()) return;
		int width = 0;
		List<Component> lines = new ArrayList<>();
		for (String tip : tips) {
			Component c = RawText.fromLegacy("§6◆ §r" + tip, '§');
			lines.add(c);
			width = Math.max(width, font.width(c));
		}
		int x0 = Math.round(cx - width / 2f);
		for (int i = 0; i < lines.size(); i++) {
			float p = ease(clamp((t - 1800 - i * 220) / 380f));
			if (p <= 0) break;
			int ly = y + i * 12, dx = Math.round((1 - p) * -14);
			g.fill(x0 - 6, ly - 2, x0 + width + 6, ly + 10, alpha(0.45f * p * out) | 0x0A0604);
			g.text(font, lines.get(i), x0 + dx, ly, alpha(p * out) | 0xFFFFFF, true);
		}
	}

	private static void spaced(GuiGraphicsExtractor g, Font font, String legacy, float cx, float cy, float tracking, int color) {
		if ((color >>> 24) < 4) return;
		String codes = legacy.substring(0, 2), text = legacy.substring(2);
		float x = cx - width(font, text, tracking) / 2f;
		for (int i = 0; i < text.length(); i++) {
			Component c = Theme.title(codes + text.charAt(i));
			g.text(font, c, Math.round(x), Math.round(cy - 4), color, true);
			x += font.width(c) + tracking;
		}
	}

	private static float width(Font font, String text, float tracking) {
		float w = 0;
		for (int i = 0; i < text.length(); i++) w += font.width(Theme.title("§6" + text.charAt(i))) + tracking;
		return w - tracking;
	}

	private static void text(GuiGraphicsExtractor g, Font font, Component text, float cx, float cy, float scale, int color) {
		if ((color >>> 24) < 4) return;
		g.pose().pushMatrix();
		g.pose().translate(cx, cy);
		g.pose().scale(scale, scale);
		g.text(font, text, -font.width(text) / 2, -4, color, true);
		g.pose().popMatrix();
	}

	private static float ease(float x) {
		return 1 - (1 - x) * (1 - x) * (1 - x);
	}

	private static float clamp(float x) {
		return Math.max(0, Math.min(1, x));
	}

	private static int alpha(float a) {
		return Math.round(clamp(a) * 255) << 24;
	}

	private AreaCinematic() {}
}
