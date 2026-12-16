package br.com.crowrvo.loki.quests.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.chat.tabs.infra.ChatLog;
import br.com.crowrvo.loki.discovery.ui.AreaCinematic;
import br.com.crowrvo.loki.quests.domain.TaskNews;
import br.com.crowrvo.loki.shared.skyblock.infra.WorldInfo;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.shared.ui.Theme;
import br.com.crowrvo.loki.shared.ui.UiSounds;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Random;

public final class TaskCinematic {
	private static final long TASK_MS = 5200, CHAPTER_MS = 7200, OUT = 700, STILL = 2600, STAMP = 380, MAX_QUEUE = 4;
	private static final int GOLD = 0xC99A2E, LIGHT = 0xE8C060, DARK = 0x0A0604, CHECK = 0x7CE070;
	private static final Random RANDOM = new Random();
	private static final TaskNews NEWS = new TaskNews();
	private static final Deque<TaskNews.News> QUEUE = new ArrayDeque<>();
	private static final List<float[]> SPARKS = new ArrayList<>();
	private static TaskNews.News current;
	private static long start, lastFrame;
	private static boolean stamped;
	private static int rewardsShown;

	public static void register() {
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			if (!overlay) queue(NEWS.feed(RawText.toLegacy(message), System.currentTimeMillis()));
		});
		ChatLog.block(line -> line.equals("TASK COMPLETE") || line.equals("CHAPTER COMPLETE"), TaskCinematic::on);
		ClientTickEvents.END_CLIENT_TICK.register(mc -> queue(NEWS.flush(System.currentTimeMillis())));
		HudElementRegistry.attachElementAfter(VanillaHudElements.BOSS_BAR, Identifier.fromNamespaceAndPath("loki", "task_complete"), (g, delta) -> TaskCinematic.render(g));
	}

	private static boolean on() {
		return LokiClient.CONFIG.quests.taskCinematic && WorldInfo.skyBlockSidebar();
	}

	private static void queue(TaskNews.News news) {
		if (news != null && on()) show(news);
	}

	public static void show(TaskNews.News news) {
		if (QUEUE.size() < MAX_QUEUE) QUEUE.add(news);
	}

	private static long length() {
		return current.kind() == TaskNews.Kind.CHAPTER ? CHAPTER_MS : TASK_MS;
	}

	private static void render(GuiGraphicsExtractor g) {
		long now = System.currentTimeMillis();
		float dt = lastFrame == 0 ? 0 : Math.min((now - lastFrame) / 1000f, 0.1f);
		lastFrame = now;
		if (current != null && now - start > length()) current = null;
		if (current == null) {
			if (QUEUE.isEmpty() || AreaCinematic.busy()) return;
			current = QUEUE.poll();
			start = now;
			stamped = false;
			rewardsShown = 0;
			SPARKS.clear();
			UiSounds.play(SoundEvents.BOOK_PAGE_TURN, 0.8f, 1f);
			UiSounds.play(SoundEvents.AMETHYST_BLOCK_RESONATE, 1.2f, 0.6f);
		}
		boolean chapter = current.kind() == TaskNews.Kind.CHAPTER, motion = Theme.hudMotion();
		long elapsed = now - start, length = length();
		long t = motion ? elapsed : STILL;
		float out = elapsed > length - OUT ? (length - elapsed) / (float) OUT : 1f;
		if (!stamped && t >= STAMP) {
			stamped = true;
			stamp(chapter);
		}
		Font font = Theme.font();
		int w = g.guiWidth();
		float shake = motion && t >= STAMP && t < STAMP + 160 ? (1 - (t - STAMP) / 160f) * (chapter ? 3 : 2) : 0;
		float cx = w / 2f + (shake > 0 ? (RANDOM.nextFloat() * 2 - 1) * shake : 0);
		float cy = g.guiHeight() * 0.27f + (shake > 0 ? (RANDOM.nextFloat() * 2 - 1) * shake : 0);

		String header = chapter ? "CHAPTER COMPLETE" : "TASK COMPLETE";
		String place = "§6" + current.island() + " §8· §f" + current.chapter();
		String task = chapter ? null : current.task();
		int content = Math.max(width(font, header, 1) + 40, Math.max(font.width(RawText.fromLegacy(place, '§')), task == null ? 0 : font.width(task)) + 30);
		float unroll = ease(clamp(t / 450f)) * (0.4f + 0.6f * ease(out));
		int half = Math.round(unroll * Math.max(110, content / 2 + 24)), bh = chapter ? 26 : 22, icy = Math.round(cy);

		if (chapter && t > STAMP) rays(g, cx, icy - bh - 6, t, out, motion);
		ribbon(g, w, Math.round(cx), icy, half, bh, out);
		seal(g, font, cx, icy - bh - 6, t, out, chapter);

		float headIn = ease(clamp((t - 250) / 600f));
		float tracking = 1 + 5 * (1 - ease(clamp((t - 250) / 900f)));
		spaced(g, font, header, cx, icy - (task == null ? 4 : 6), tracking, alpha(headIn * out) | (chapter ? LIGHT : 0xFFFFFF));
		int sw = Math.round(width(font, header, tracking) / 2f) + 9;
		if (headIn > 0.05f) {
			text(g, font, Component.literal("✦"), cx - sw, icy - (task == null ? 4 : 6), 1f, alpha(headIn * out) | LIGHT);
			text(g, font, Component.literal("✦"), cx + sw, icy - (task == null ? 4 : 6), 1f, alpha(headIn * out) | LIGHT);
		}
		float placeIn = ease(clamp((t - 500) / 500f));
		text(g, font, RawText.fromLegacy(place, '§'), cx, icy - bh + 7, 1f, alpha(placeIn * out * 0.9f) | 0xFFFFFF);
		if (task != null) {
			float taskIn = ease(clamp((t - 750) / 500f));
			text(g, font, Component.literal(task), cx, icy + 9 + (1 - taskIn) * 6, 1f, alpha(taskIn * out) | 0xFFFFFF);
		} else {
			float subIn = ease(clamp((t - 750) / 500f));
			text(g, font, Component.literal("All tasks done"), cx, icy + 10 + (1 - subIn) * 6, 1f, alpha(subIn * out) | 0xA0A0A0);
		}
		if (motion) sparks(g, dt, cx, icy - bh - 6, half, icy + bh, elapsed < length - OUT, out, chapter);
		rewards(g, font, cx, icy + bh + 8, t, out, motion);
	}

	private static void stamp(boolean chapter) {
		if (chapter) {
			UiSounds.play(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1f, 0.7f);
			UiSounds.play(SoundEvents.BELL_BLOCK, 1.2f, 0.5f);
		} else {
			UiSounds.play(SoundEvents.PLAYER_LEVELUP, 1.5f, 0.45f);
			UiSounds.play(SoundEvents.NOTE_BLOCK_BELL.value(), 1.2f, 0.7f);
		}
		UiSounds.play(SoundEvents.ANVIL_LAND, 1.8f, 0.18f);
	}

	private static void ribbon(GuiGraphicsExtractor g, int w, int cx, int cy, int half, int bh, float out) {
		if (half <= 0) return;
		int step = 4, reach = half + 30;
		for (int x = cx - reach; x < cx + reach; x += step) {
			float d = Math.abs(x + step / 2f - cx) / reach;
			float a = 0.72f * (1 - d * d * d) * out;
			if (a <= 0.01f) continue;
			g.fill(x, cy - bh, x + step, cy + bh, alpha(a) | DARK);
			g.fill(x, cy - bh - 3, x + step, cy - bh, alpha(a * 0.35f) | DARK);
			g.fill(x, cy + bh, x + step, cy + bh + 3, alpha(a * 0.35f) | DARK);
		}
		int top = cy - bh, bottom = cy + bh;
		g.fill(cx - half, top, cx + half, top + 1, alpha(out * 0.95f) | GOLD);
		g.fill(cx - half, bottom, cx + half, bottom + 1, alpha(out * 0.95f) | GOLD);
		g.fill(cx - half / 2, bottom - 2, cx + half / 2, bottom - 1, alpha(out * 0.4f) | GOLD);
		if (out > 0.3f && half > 8)
			for (int side = -1; side <= 1; side += 2) {
				Theme.gem(g, cx + side * half - 3, top - 3, 0xFF000000 | LIGHT);
				Theme.gem(g, cx + side * half - 3, bottom - 3, 0xFF000000 | LIGHT);
			}
	}

	private static void seal(GuiGraphicsExtractor g, Font font, float cx, float cy, long t, float out, boolean chapter) {
		float in = ease(clamp(t / 400f));
		if (in <= 0) return;
		int r = chapter ? 13 : 11, x = Math.round(cx), y = Math.round(cy);
		disc(g, x, y, Math.round(r * in), alpha(0.9f * out) | 0x1A100A);
		ring(g, x, y, r * in, alpha(out) | GOLD);
		ring(g, x, y, r * in - 2, alpha(0.45f * out) | GOLD);
		int gems = chapter ? 10 : 6;
		double turn = (1 - in) * Math.PI * 1.5;
		for (int i = 0; i < gems; i++) {
			double a = turn + i * Math.PI * 2 / gems - Math.PI / 2;
			int gx = Math.round(cx + (float) Math.cos(a) * (r + 4) * in), gy = Math.round(cy + (float) Math.sin(a) * (r + 4) * in);
			if (out > 0.25f) Theme.gem(g, gx - 3, gy - 3, 0xFF000000 | (chapter && i % 2 == 0 ? 0xE85050 : LIGHT));
		}
		if (t < STAMP - 220) return;
		float p = clamp((t - (STAMP - 220)) / 220f);
		text(g, Minecraft.getInstance().font, Component.literal("✔"), cx, cy + 1, (chapter ? 1.9f : 1.6f) * (1 + 2.2f * (1 - ease(p))), alpha(p * out) | CHECK);
		float flash = clamp((t - STAMP) / 450f);
		if (flash > 0 && flash < 1) {
			ring(g, x, y, r + 4 + flash * (chapter ? 34 : 24), alpha((1 - flash) * 0.8f * out) | 0xFFF4D0);
			ring(g, x, y, r + 2 + flash * (chapter ? 24 : 16), alpha((1 - flash) * 0.5f * out) | LIGHT);
		}
	}

	private static void rays(GuiGraphicsExtractor g, float cx, float cy, long t, float out, boolean motion) {
		float grow = ease(clamp((t - STAMP) / 600f)), spin = motion ? t / 2600f : 0;
		int count = 12;
		for (int i = 0; i < count; i++) {
			double a = spin + i * Math.PI * 2 / count;
			float len = 46 * grow;
			for (int s = 16; s < len; s += 2) {
				float fade = 1 - s / Math.max(1f, len);
				int px = Math.round(cx + (float) Math.cos(a) * s), py = Math.round(cy + (float) Math.sin(a) * s);
				g.fill(px, py, px + 2, py + 2, alpha(0.35f * fade * out) | LIGHT);
			}
		}
	}

	private static void sparks(GuiGraphicsExtractor g, float dt, float cx, float cy, int half, int bottom, boolean spawn, float out, boolean chapter) {
		if (spawn && RANDOM.nextFloat() < (chapter ? 0.9f : 0.5f)) {
			boolean fromSeal = RANDOM.nextBoolean();
			float x = fromSeal ? cx + (RANDOM.nextFloat() * 2 - 1) * 14 : cx + (RANDOM.nextFloat() * 2 - 1) * half;
			float y = fromSeal ? cy : bottom - 2;
			SPARKS.add(new float[]{x, y, (RANDOM.nextFloat() - 0.5f) * 10, -10 - RANDOM.nextFloat() * 16, 0});
		}
		for (int i = SPARKS.size() - 1; i >= 0; i--) {
			float[] s = SPARKS.get(i);
			s[4] += dt;
			s[0] += s[2] * dt;
			s[1] += s[3] * dt;
			float life = 1 - s[4] / 2f;
			if (life <= 0) {
				SPARKS.remove(i);
				continue;
			}
			int x = Math.round(s[0]), y = Math.round(s[1]);
			g.fill(x, y, x + 1, y + 1, alpha(life * 0.85f * out) | (i % 3 == 0 ? CHECK : LIGHT));
		}
	}

	private static void rewards(GuiGraphicsExtractor g, Font font, float cx, int y, long t, float out, boolean motion) {
		List<String> rewards = current.rewards();
		if (rewards.isEmpty()) return;
		List<Component> lines = new ArrayList<>();
		int width = 0;
		for (String reward : rewards) {
			Component c = RawText.fromLegacy(reward.contains("+") ? reward : "§8+ §r" + reward, '§');
			lines.add(c);
			width = Math.max(width, font.width(c));
		}
		Component label = Theme.title(Component.literal("Rewards"));
		float labelIn = ease(clamp((t - 1100) / 400f));
		text(g, font, label, cx, y + 2, 1f, alpha(labelIn * out) | 0x55FF55);
		int x0 = Math.round(cx - width / 2f), shown = 0;
		for (int i = 0; i < lines.size(); i++) {
			float p = ease(clamp((t - 1350 - i * 220) / 360f));
			if (p <= 0) break;
			shown = i + 1;
			int ly = y + 13 + i * 12, dx = Math.round((1 - p) * -16);
			g.fill(x0 - 6, ly - 2, x0 + width + 6, ly + 10, alpha(0.5f * p * out) | DARK);
			g.fill(x0 - 6, ly - 2, x0 - 5, ly + 10, alpha(p * out) | GOLD);
			g.text(font, lines.get(i), x0 + dx, ly, alpha(p * out) | 0xFFFFFF, true);
		}
		if (motion && shown > rewardsShown) {
			for (int i = rewardsShown; i < shown; i++) UiSounds.play(SoundEvents.NOTE_BLOCK_PLING.value(), 1.2f + 0.15f * i, 0.25f);
			rewardsShown = shown;
		}
	}

	private static void disc(GuiGraphicsExtractor g, int cx, int cy, int r, int color) {
		for (int dy = -r; dy <= r; dy++) {
			int dx = (int) Math.round(Math.sqrt(r * r - dy * dy));
			g.fill(cx - dx, cy + dy, cx + dx + 1, cy + dy + 1, color);
		}
	}

	private static void ring(GuiGraphicsExtractor g, int cx, int cy, float r, int color) {
		if ((color >>> 24) < 4 || r <= 0) return;
		int steps = Math.max(12, Math.round(r * 6.3f));
		for (int i = 0; i < steps; i++) {
			double a = i * Math.PI * 2 / steps;
			int x = Math.round(cx + (float) Math.cos(a) * r), y = Math.round(cy + (float) Math.sin(a) * r);
			g.fill(x, y, x + 1, y + 1, color);
		}
	}

	private static void spaced(GuiGraphicsExtractor g, Font font, String text, float cx, float cy, float tracking, int color) {
		if ((color >>> 24) < 4) return;
		float x = cx - width(font, text, tracking) / 2f;
		for (int i = 0; i < text.length(); i++) {
			Component c = Theme.title("§6" + text.charAt(i));
			g.text(font, c, Math.round(x), Math.round(cy - 4), color, true);
			x += font.width(c) + tracking;
		}
	}

	private static int width(Font font, String text, float tracking) {
		float w = 0;
		for (int i = 0; i < text.length(); i++) w += font.width(Theme.title("§6" + text.charAt(i))) + tracking;
		return Math.round(w - tracking);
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

	private TaskCinematic() {}
}
