package br.com.crowrvo.loki.levelup.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.chat.tabs.infra.ChatLog;
import br.com.crowrvo.loki.chronicle.domain.Journal;
import br.com.crowrvo.loki.chronicle.infra.JournalLog;
import br.com.crowrvo.loki.levelup.LevelUpConfig;
import br.com.crowrvo.loki.levelup.domain.LevelUps.Kind;
import br.com.crowrvo.loki.levelup.domain.LevelUps.LevelUp;
import br.com.crowrvo.loki.levelup.domain.LevelUps;
import br.com.crowrvo.loki.loot.domain.LootDrops.Tier;
import br.com.crowrvo.loki.loot.ui.LootCelebration;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.shared.ui.Theme;
import br.com.crowrvo.loki.shared.ui.Toasts;
import br.com.crowrvo.loki.shared.ui.UiSounds;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Random;

public final class LevelUpCinematic {
	private static final long LENGTH = 4000, CRACK = 1500;
	private static final int GOLD = 0xE8C060, CYAN = 0x55FFFF, GREEN = 0x55FF55, ORANGE = 0xFFAA00;
	private static final Deque<LevelUp> QUEUE = new ArrayDeque<>();
	private static final List<float[]> SHARDS = new ArrayList<>();
	private static final Random RANDOM = new Random();
	private static LevelUp current;
	private static long start, lastFrame, bestiaryAt;
	private static boolean cracked;

	public static void register() {
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			if (overlay) return;
			LevelUp up = read(RawText.toLegacy(message));
			if (up != null) JournalLog.record(up.kind() == Kind.COLLECTION ? Journal.Kind.COLLECTION : Journal.Kind.LEVEL, switch (up.kind()) {
				case SKILL -> "§3";
				case COLLECTION -> "§e";
				case GARDEN -> "§2Garden §a";
				case BESTIARY -> "§6";
			} + up.name() + " §f" + up.to());
		});
		ChatLog.block(line -> line.startsWith("SKILL LEVEL UP "), () -> LokiClient.CONFIG.levelUp.skills);
		ChatLog.block(line -> line.startsWith("COLLECTION LEVEL UP "), () -> LokiClient.CONFIG.levelUp.collections);
		ChatLog.block(line -> line.startsWith("GARDEN MILESTONE "), () -> LokiClient.CONFIG.levelUp.garden);
		ChatLog.block(line -> line.equals("BESTIARY MILESTONE"), () -> LokiClient.CONFIG.levelUp.bestiary);
		HudElementRegistry.attachElementAfter(VanillaHudElements.BOSS_BAR, Identifier.fromNamespaceAndPath("loki", "level_up"), (g, delta) -> render(g));
	}

	public static LevelUp read(String legacy) {
		long now = System.currentTimeMillis();
		if (LevelUps.bestiaryHeader(legacy)) {
			bestiaryAt = now;
			return null;
		}
		LevelUp up = now - bestiaryAt < 1000 ? LevelUps.bestiary(legacy) : null;
		if (up != null) bestiaryAt = 0;
		else up = LevelUps.read(legacy);
		if (up == null) return null;
		LevelUpConfig c = LokiClient.CONFIG.levelUp;
		Style s = style(up.kind());
		if (up.kind() == Kind.COLLECTION) {
			if (c.collections) Toasts.show("§6Collection §e" + up.name() + " §f" + up.to(), ItemStack.EMPTY, c.sound ? Toasts.Sound.CHIME : Toasts.Sound.NONE);
		} else if (s.on()) {
			if (up.milestone()) LootCelebration.show(Tier.INSANE, s.mastery(), s.name() + up.name() + " §f" + up.to(), ItemStack.EMPTY, s.glow(), false, c.sound);
			else QUEUE.add(up);
		}
		return up;
	}

	private record Style(boolean on, String header, String name, int gem, String mastery, int glow) {}

	private static Style style(Kind kind) {
		LevelUpConfig c = LokiClient.CONFIG.levelUp;
		return switch (kind) {
			case GARDEN -> new Style(c.garden, "§aGARDEN MILESTONE", "§2", GREEN, "GARDEN MASTERY", GREEN);
			case BESTIARY -> new Style(c.bestiary, "§6BESTIARY MILESTONE", "§6", ORANGE, "BESTIARY MASTERY", ORANGE);
			default -> new Style(c.skills, "§bSKILL LEVEL UP", "§3", CYAN, "SKILL MASTERY", 0x55D8FF);
		};
	}

	private static void play(SoundEvent sound, float pitch, float volume) {
		if (LokiClient.CONFIG.levelUp.sound) UiSounds.play(sound, pitch, volume);
	}

	private static void play(Holder<SoundEvent> sound, float pitch, float volume) {
		if (LokiClient.CONFIG.levelUp.sound) UiSounds.play(sound, pitch, volume);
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
			cracked = false;
			SHARDS.clear();
			play(SoundEvents.AMETHYST_BLOCK_RESONATE, 1f, 1f);
			play(SoundEvents.BEACON_ACTIVATE, 1.4f, 0.6f);
		}
		boolean motion = Theme.hudMotion();
		long t = motion ? now - start : CRACK + 600;
		float fade = t > LENGTH - 700 ? (LENGTH - t) / 700f : 1f;
		float cx = g.guiWidth() / 2f, cy = g.guiHeight() * 0.24f;
		Font font = Theme.font();
		Style style = style(current.kind());

		float open = ease(Math.min(1f, t / 500f));
		int half = Math.round(open * 110);
		g.fill(Math.round(cx) - half, Math.round(cy) + 22, Math.round(cx) + half, Math.round(cy) + 23, alpha(fade * 0.9f) | GOLD);
		g.fill(Math.round(cx) - half / 2, Math.round(cy) + 25, Math.round(cx) + half / 2, Math.round(cy) + 26, alpha(fade * 0.5f) | GOLD);

		float radius = 18 + open * 22 + (motion ? (float) Math.sin(t / 300.0) * 1.5f : 0);
		float spin = motion ? t / 1400f : 0;
		for (int i = 0; i < 12; i++) {
			double a = spin + i * Math.PI / 6;
			int gx = Math.round(cx + (float) Math.cos(a) * radius) - 3, gy = Math.round(cy + (float) Math.sin(a) * radius * 0.55f) - 3;
			if (fade > 0.3f) Theme.gem(g, gx, gy, i % 3 == 0 ? 0xFF000000 | style.gem() : 0xFF000000 | GOLD);
		}

		float nameIn = ease(clamp((t - 250) / 600f));
		text(g, font, Theme.title(style.header()), cx, cy - 28 - (1 - nameIn) * 12, 1.2f, alpha(nameIn * fade) | 0xFFFFFF);
		text(g, font, Theme.title(style.name() + current.name()), cx, cy + 34, 1.6f, alpha(nameIn * fade) | 0xFFFFFF);

		if (t < CRACK) {
			if (current.from() != null) {
				float shake = motion && t > CRACK - 600 ? (t - (CRACK - 600)) / 600f * 2.5f : 0;
				float ox = shake * (RANDOM.nextFloat() - 0.5f) * 2, oy = shake * (RANDOM.nextFloat() - 0.5f) * 2;
				text(g, font, Component.literal(current.from()), cx + ox, cy + oy, 3f, alpha(clamp(t / 400f) * fade) | 0x888888);
			}
		} else {
			if (!cracked) {
				cracked = true;
				play(SoundEvents.ANVIL_LAND, 1.6f, 0.5f);
				play(SoundEvents.PLAYER_LEVELUP, 1f, 0.9f);
				play(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.2f, 0.6f);
				if (motion) for (int i = 0; i < 28; i++) {
					double a = RANDOM.nextDouble() * Math.PI * 2;
					float speed = 40 + RANDOM.nextFloat() * 90;
					SHARDS.add(new float[]{cx, cy, (float) Math.cos(a) * speed, (float) Math.sin(a) * speed - 30, 0, i % 2});
				}
			}
			float slam = clamp((t - CRACK) / 220f);
			float scale = 5f - 2f * ease(slam);
			if (t - CRACK < 160) {
				int flash = alpha((1 - (t - CRACK) / 160f) * 0.35f) | 0xFFFFFF;
				g.fill(0, 0, g.guiWidth(), g.guiHeight(), flash);
			}
			text(g, font, Component.literal(current.to()), cx, cy, scale, alpha(slam * fade) | 0xFFE878);
		}

		for (float[] s : SHARDS) {
			s[4] += dt;
			s[3] += 160 * dt;
			s[0] += s[2] * dt;
			s[1] += s[3] * dt;
			float life = 1f - s[4] / 1.2f;
			if (life <= 0) continue;
			int x = Math.round(s[0]), y = Math.round(s[1]);
			g.fill(x, y, x + 2, y + 2, alpha(life * fade) | (s[5] == 0 ? 0x888888 : GOLD));
		}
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

	private LevelUpCinematic() {}
}
