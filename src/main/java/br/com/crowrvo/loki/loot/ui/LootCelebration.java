package br.com.crowrvo.loki.loot.ui;

import br.com.crowrvo.loki.loot.domain.LootDrops.Tier;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.shared.ui.Theme;
import br.com.crowrvo.loki.shared.ui.UiSounds;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

import java.awt.Color;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public final class LootCelebration {
	private static final int GOLD = 0xE8C872, WHITE = 0xFFFFFF;
	private static final Random RANDOM = new Random();

	private record Cue(long at, Runnable play) {}

	private static final class Show {
		final Tier tier;
		final String title;
		final Component subtitle;
		final ItemStack icon;
		final int accent;
		final boolean rainbow;
		final long length;
		final List<Cue> cues = new ArrayList<>();
		long start;

		Show(Tier tier, String title, Component subtitle, ItemStack icon, int accent, boolean rainbow) {
			this.tier = tier;
			this.title = title;
			this.subtitle = subtitle;
			this.icon = icon;
			this.accent = accent;
			this.rainbow = rainbow;
			this.length = switch (tier) {
				case LIFETIME -> 10_500;
				case RNGESUS -> 7_800;
				case INSANE -> 6_200;
				default -> 5_000;
			};
		}
	}

	private static final class Spark {
		float x, y, vx, vy, gravity, life, age;
		int color, size;
	}

	private static final Deque<Show> QUEUE = new ArrayDeque<>();
	private static final List<Spark> SPARKS = new ArrayList<>();
	private static Show current;
	private static long lastFrame;

	public static void register() {
		HudElementRegistry.attachElementAfter(VanillaHudElements.BOSS_BAR, Identifier.fromNamespaceAndPath("loki", "loot_celebration"), (g, delta) -> render(g));
	}

	public static void show(Tier tier, String title, String subtitle, ItemStack icon, int accent, boolean rainbow, boolean sound) {
		Show s = new Show(tier, title, RawText.fromLegacy(subtitle, '§'), icon, accent, rainbow);
		if (sound) cues(s);
		if (tier == Tier.LIFETIME) QUEUE.addFirst(s);
		else QUEUE.add(s);
	}

	private static void cues(Show s) {
		switch (s.tier) {
			case LIFETIME -> {
				s.cues.add(new Cue(0, () -> play(SoundEvents.WARDEN_HEARTBEAT, 0.8f, 1f)));
				s.cues.add(new Cue(650, () -> play(SoundEvents.WARDEN_HEARTBEAT, 0.8f, 1f)));
				s.cues.add(new Cue(1150, () -> play(SoundEvents.WARDEN_HEARTBEAT, 0.9f, 1f)));
				s.cues.add(new Cue(1500, () -> {
					play(SoundEvents.TOTEM_USE, 1f, 0.9f);
					play(SoundEvents.END_PORTAL_SPAWN, 1f, 0.6f);
					play(SoundEvents.WITHER_SPAWN, 1.4f, 0.25f);
				}));
				s.cues.add(new Cue(2100, () -> play(SoundEvents.RAID_HORN, 1f, 0.7f)));
				s.cues.add(new Cue(3200, () -> {
					play(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1f, 0.9f);
					play(SoundEvents.PLAYER_LEVELUP, 0.6f, 0.7f);
				}));
			}
			case RNGESUS -> {
				s.cues.add(new Cue(0, () -> {
					play(SoundEvents.TRIDENT_THUNDER, 0.8f, 0.8f);
					play(SoundEvents.BEACON_ACTIVATE, 0.6f, 1f);
				}));
				s.cues.add(new Cue(400, () -> play(SoundEvents.END_PORTAL_SPAWN, 1.2f, 0.4f)));
				s.cues.add(new Cue(1700, () -> {
					play(SoundEvents.BELL_RESONATE, 0.5f, 1f);
					play(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.9f, 0.8f);
				}));
			}
			case INSANE -> {
				s.cues.add(new Cue(0, () -> {
					play(SoundEvents.LIGHTNING_BOLT_THUNDER, 1.3f, 0.45f);
					play(SoundEvents.BELL_RESONATE, 0.6f, 1f);
				}));
				s.cues.add(new Cue(500, () -> play(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 0.7f)));
			}
			default -> s.cues.add(new Cue(0, () -> {
				play(SoundEvents.BELL_RESONATE, 0.6f, 1f);
				play(SoundEvents.BEACON_ACTIVATE, 0.7f, 1f);
				play(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 0.7f);
			}));
		}
	}

	private static void play(SoundEvent sound, float pitch, float volume) {
		UiSounds.play(sound, pitch, volume);
	}

	private static void play(Holder<SoundEvent> sound, float pitch, float volume) {
		UiSounds.play(sound, pitch, volume);
	}

	private static void render(GuiGraphicsExtractor g) {
		long now = System.currentTimeMillis();
		float dt = lastFrame == 0 ? 0 : Math.min((now - lastFrame) / 1000f, 0.1f);
		lastFrame = now;
		if (current != null && now - current.start > current.length) {
			current = null;
			SPARKS.clear();
		}
		if (current == null) {
			if (QUEUE.isEmpty()) return;
			current = QUEUE.poll();
			current.start = now;
		}
		Show s = current;
		long age = now - s.start;
		for (Iterator<Cue> it = s.cues.iterator(); it.hasNext(); ) {
			Cue c = it.next();
			if (age < c.at) continue;
			c.play.run();
			it.remove();
		}
		boolean motion = Theme.hudMotion();
		if (!motion) age = Math.max(age, s.tier == Tier.LIFETIME ? 4000 : 2500);
		float out = Math.min(1f, (s.length - (now - s.start)) / 1100f);
		switch (s.tier) {
			case LIFETIME -> lifetime(g, s, age, out, motion, dt);
			case RNGESUS -> rngesus(g, s, age, out, motion, dt);
			case INSANE -> insane(g, s, age, out, motion, dt);
			default -> crazy(g, s, age, out, motion);
		}
		if (motion) sparks(g, dt);
	}

	private static void crazy(GuiGraphicsExtractor g, Show s, long age, float out, boolean motion) {
		float alpha = Math.min(ease(age / 700f), out);
		int w = g.guiWidth(), cy = Math.round(g.guiHeight() * 0.36f);
		band(g, w, cy, 46, alpha, s.accent);
		Font font = Theme.font();
		Component title = Theme.title(spaced(s.title));
		float scale = Math.min(2.5f, w * 0.86f / font.width(title));
		float grow = motion ? Math.min(age / 1600f, 1f) : 1f;
		int ea = Math.round(alpha * 0.45f * (1f - grow) * 255);
		if (motion && ea > 3) text(g, font, title, w / 2f, cy - 9, scale * (1f + 0.22f * ease(grow)), ea << 24 | s.accent);
		text(g, font, title, w / 2f, cy - 9, scale * 1.04f, a(alpha * 0.25f) | s.accent);
		text(g, font, title, w / 2f, cy - 9, scale * (1.08f - 0.08f * ease(age / 700f)), a(alpha) | GOLD);
		subtitle(g, font, s, w / 2, cy + 13, alpha);
	}

	private static void insane(GuiGraphicsExtractor g, Show s, long age, float out, boolean motion, float dt) {
		int w = g.guiWidth(), h = g.guiHeight(), cy = Math.round(h * 0.36f);
		float flash = motion ? Math.max(0, 1f - age / 450f) : 0;
		if (flash > 0) {
			g.fill(0, 0, w, h, a(flash * 0.45f) | s.accent);
			edges(g, w, h, a(flash) | s.accent, 40);
		}
		float alpha = Math.min(ease(age / 350f), out);
		float shake = motion ? 5f * Math.max(0, 1f - (age - 250) / 700f) * (age > 250 ? 1 : 0) : 0;
		int ox = Math.round((RANDOM.nextFloat() - 0.5f) * shake), oy = Math.round((RANDOM.nextFloat() - 0.5f) * shake);
		band(g, w, cy + oy, 52, alpha, s.accent);
		Font font = Theme.font();
		Component title = Theme.title(spaced(s.title));
		float scale = Math.min(3f, w * 0.86f / font.width(title));
		float slam = motion ? 1f + 1.6f * (1f - ease(age / 280f)) : 1f;
		text(g, font, title, w / 2f + ox, cy - 10 + oy, scale * slam * 1.06f, a(alpha * 0.35f) | s.accent);
		text(g, font, title, w / 2f + ox, cy - 10 + oy, scale * slam, a(alpha) | GOLD);
		subtitle(g, font, s, w / 2 + ox, cy + 15 + oy, alpha);
		if (motion && out > 0.3f) for (int i = 0; i < Math.round(dt * 60); i++)
			spark(RANDOM.nextFloat() * w, cy + 20 + RANDOM.nextFloat() * 8, (RANDOM.nextFloat() - 0.5f) * 20, -30 - RANDOM.nextFloat() * 50, -8, 2.2f,
					RANDOM.nextBoolean() ? 0xFF7A2A : 0xFFC040, RANDOM.nextInt(3) == 0 ? 2 : 1);
	}

	private static void rngesus(GuiGraphicsExtractor g, Show s, long age, float out, boolean motion, float dt) {
		int w = g.guiWidth(), h = g.guiHeight(), cx = w / 2, cy = Math.round(h * 0.38f);
		float alpha = Math.min(ease(age / 600f), out);
		g.fill(0, 0, w, h, a(alpha * 0.55f));
		edges(g, w, h, a(alpha * 0.8f), 60);
		float flash = motion ? Math.max(0, 1f - age / 350f) : 0;
		if (flash > 0) g.fill(0, 0, w, h, a(flash * 0.35f) | GOLD);
		rays(g, cx, cy, Math.max(w, h) * 0.6f, 14, age / 9000f, alpha * 0.32f, s, false);
		band(g, w, cy, 58, alpha, s.accent);
		Font font = Theme.font();
		String spaced = spaced(s.title);
		float scale = Math.min(3.2f, w * 0.88f / font.width(Theme.title(spaced)));
		letters(g, font, spaced, cx, cy - 11, scale, age - 200, 75, alpha, GOLD, s.accent, motion);
		float subAlpha = Math.min(ease((age - 200 - spaced.length() * 75L) / 500f), out);
		subtitle(g, font, s, cx, cy + 17, subAlpha);
		if (motion && out > 0.3f) for (int i = 0; i < Math.round(dt * 40); i++) {
			double angle = RANDOM.nextDouble() * Math.PI * 2;
			float r = 30 + RANDOM.nextFloat() * w * 0.4f;
			spark(cx + (float) Math.cos(angle) * r, cy + (float) Math.sin(angle) * r * 0.5f, (float) -Math.sin(angle) * 25, (float) Math.cos(angle) * 12 - 10, 0, 1.8f,
					RANDOM.nextInt(4) == 0 ? WHITE : GOLD, 1);
		}
	}

	private static void lifetime(GuiGraphicsExtractor g, Show s, long age, float out, boolean motion, float dt) {
		int w = g.guiWidth(), h = g.guiHeight(), cx = w / 2, cy = Math.round(h * 0.45f);
		long burst = 1500, since = age - burst;
		if (since < 0) {
			float dark = ease(age / 1200f) * 0.94f;
			g.fill(0, 0, w, h, a(dark));
			float beat = (float) Math.max(0, Math.sin(age / 650f * Math.PI * 2));
			edges(g, w, h, a(beat * 0.5f) | s.accent, 80);
			return;
		}
		float alpha = out;
		g.fill(0, 0, w, h, a(alpha * (0.94f - 0.2f * ease(since / 1500f))));
		rays(g, cx, cy, Math.max(w, h) * 0.75f, 20, since / 7000f, alpha * 0.4f, s, true);
		rays(g, cx, cy, Math.max(w, h) * 0.5f, 12, -since / 11000f, alpha * 0.25f, s, true);
		if (motion) for (int i = 0; i < 3; i++) {
			float t = (since - i * 160) / 1100f;
			if (t < 0 || t > 1) continue;
			ring(g, cx, cy, ease(t) * Math.max(w, h) * 0.8f, 3, a((1f - t) * 0.9f) | (i == 1 ? WHITE : color(s, i * 0.3f)));
		}
		int gems = 16;
		float radius = 58 + (motion ? 6f * (float) Math.sin(since / 600.0) : 0);
		for (int i = 0; i < gems; i++) {
			double angle = i * Math.PI * 2 / gems + since / 2500.0;
			int gx = cx + (int) Math.round(Math.cos(angle) * radius) - 3, gy = cy + (int) Math.round(Math.sin(angle) * radius) - 3;
			if (alpha > 0.4f) Theme.gem(g, gx, gy, 0xFF000000 | color(s, i / (float) gems + since / 4000f));
		}
		float pop = motion ? 1f + 0.6f * (1f - ease(since / 500f)) : 1f;
		float bob = motion ? (float) Math.sin(since / 500.0) * 3 : 0;
		if (alpha > 0.3f && !s.icon.isEmpty()) {
			float size = 4.2f * pop;
			g.pose().pushMatrix();
			g.pose().translate(cx, cy + bob);
			g.pose().scale(size, size);
			g.item(s.icon, -8, -8);
			g.pose().popMatrix();
		}
		Font font = Theme.font();
		String spaced = spaced(s.title);
		float scale = Math.min(3.4f, w * 0.9f / font.width(Theme.title(spaced)));
		float shake = motion ? 7f * Math.max(0, 1f - since / 900f) : 0;
		int ox = Math.round((RANDOM.nextFloat() - 0.5f) * shake), oy = Math.round((RANDOM.nextFloat() - 0.5f) * shake);
		letters(g, font, spaced, cx + ox, cy - 92 + oy, scale, since - 300, 60, alpha, GOLD, color(s, since / 3000f), motion);
		float subAlpha = Math.min(ease((since - 300 - spaced.length() * 60L) / 600f), alpha);
		band(g, w, cy + 82, 30, subAlpha, color(s, 0));
		subtitle(g, font, s, cx, cy + 78, subAlpha);
		float flash = motion ? Math.max(0, 1f - since / 500f) : 0;
		if (flash > 0) g.fill(0, 0, w, h, a(flash) | WHITE);
		if (!motion) return;
		if (since < 120 && SPARKS.size() < 50) for (int i = 0; i < 220; i++) {
			double angle = RANDOM.nextDouble() * Math.PI * 2;
			float speed = 80 + RANDOM.nextFloat() * 260;
			spark(cx, cy, (float) Math.cos(angle) * speed, (float) Math.sin(angle) * speed - 60, 140, 2.5f + RANDOM.nextFloat() * 2,
					color(s, RANDOM.nextFloat()), 1 + RANDOM.nextInt(3));
		}
		if (out > 0.3f) for (int i = 0; i < Math.round(dt * 30); i++)
			spark(RANDOM.nextFloat() * w, -4, (RANDOM.nextFloat() - 0.5f) * 15, 20 + RANDOM.nextFloat() * 30, 10, 6f,
					RANDOM.nextInt(3) == 0 ? WHITE : color(s, RANDOM.nextFloat()), RANDOM.nextInt(4) == 0 ? 2 : 1);
	}

	private static int color(Show s, float t) {
		if (s.rainbow) return Color.HSBtoRGB(((t % 1f) + 1f) % 1f, 0.65f, 1f) & 0xFFFFFF;
		return ((int) Math.floor(t * 3) & 1) == 0 ? s.accent : GOLD;
	}

	private static void band(GuiGraphicsExtractor g, int w, int cy, int height, float alpha, int accent) {
		if (alpha <= 0.01f) return;
		int top = cy - height / 2, strips = 48, step = Math.max(1, (w + strips - 1) / strips);
		for (int x = 0; x < w; x += step) {
			float fade = Math.min(1f, (1f - Math.abs((x + step / 2f) / w * 2f - 1f)) * 2.2f);
			int dark = a(alpha * fade * 0.72f);
			g.fillGradient(x, top - 10, x + step, top, 0, dark);
			g.fill(x, top, x + step, top + height, dark);
			g.fillGradient(x, top + height, x + step, top + height + 10, dark, 0);
			int line = a(alpha * fade * fade * 0.9f);
			g.fill(x, top, x + step, top + 1, line | accent);
			g.fill(x, top + height - 1, x + step, top + height, line | accent);
		}
	}

	private static void edges(GuiGraphicsExtractor g, int w, int h, int color, int size) {
		g.fillGradient(0, 0, w, size, color, color & 0xFFFFFF);
		g.fillGradient(0, h - size, w, h, color & 0xFFFFFF, color);
	}

	private static void rays(GuiGraphicsExtractor g, int cx, int cy, float length, int count, float turn, float alpha, Show s, boolean colored) {
		if (alpha <= 0.01f) return;
		for (int i = 0; i < count; i++) {
			float angle = (float) (i * Math.PI * 2 / count + turn * Math.PI * 2);
			int color = colored ? color(s, i / (float) count) : GOLD;
			g.pose().pushMatrix();
			g.pose().translate(cx, cy);
			g.pose().rotate(angle);
			int segments = 6;
			for (int k = 0; k < segments; k++) {
				float y0 = 12 + k * length / segments, y1 = 12 + (k + 1) * length / segments;
				int half = 2 + k * 3;
				float fade = alpha * (1f - k / (float) segments);
				g.fill(-half, Math.round(y0), half, Math.round(y1), a(fade) | color);
			}
			g.pose().popMatrix();
		}
	}

	private static void ring(GuiGraphicsExtractor g, int cx, int cy, float radius, int thick, int color) {
		int points = Math.max(24, Math.min(240, Math.round(radius * 0.8f)));
		for (int i = 0; i < points; i++) {
			double angle = i * Math.PI * 2 / points;
			int x = cx + (int) Math.round(Math.cos(angle) * radius), y = cy + (int) Math.round(Math.sin(angle) * radius);
			g.fill(x - thick / 2, y - thick / 2, x + thick - thick / 2 + 1, y + thick - thick / 2 + 1, color);
		}
	}

	private static void letters(GuiGraphicsExtractor g, Font font, String text, float cx, float cy, float scale, long age, long stagger, float alpha, int color, int glow, boolean motion) {
		float total = font.width(Theme.title(text)) * scale, x = cx - total / 2;
		for (int i = 0; i < text.length(); i++) {
			Component letter = Theme.title(String.valueOf(text.charAt(i)));
			float lw = font.width(letter) * scale;
			float t = motion ? Math.clamp((age - i * stagger) / 260f, 0f, 1f) : 1f;
			if (t > 0 && text.charAt(i) != ' ') {
				float slam = 1f + 2.2f * (1f - ease(t));
				float la = Math.min(alpha, ease(t));
				text(g, font, letter, x + lw / 2, cy, scale * slam * 1.08f, a(la * 0.35f) | glow);
				text(g, font, letter, x + lw / 2, cy, scale * slam, a(la) | color);
			}
			x += lw;
		}
	}

	private static void subtitle(GuiGraphicsExtractor g, Font font, Show s, int cx, int y, float alpha) {
		if (alpha <= 0.02f) return;
		boolean icon = !s.icon.isEmpty() && s.tier != Tier.LIFETIME;
		int iconW = icon ? 20 : 0, tw = font.width(s.subtitle) + iconW, x = cx - tw / 2;
		if (icon && alpha > 0.5f) g.item(s.icon, x, y - 4);
		g.text(font, s.subtitle, x + iconW, y, a(alpha) | WHITE, true);
	}

	private static void spark(float x, float y, float vx, float vy, float gravity, float life, int color, int size) {
		if (SPARKS.size() > 600) return;
		Spark p = new Spark();
		p.x = x;
		p.y = y;
		p.vx = vx;
		p.vy = vy;
		p.gravity = gravity;
		p.life = life;
		p.color = color;
		p.size = size;
		SPARKS.add(p);
	}

	private static void sparks(GuiGraphicsExtractor g, float dt) {
		for (Iterator<Spark> it = SPARKS.iterator(); it.hasNext(); ) {
			Spark p = it.next();
			p.age += dt;
			if (p.age >= p.life) {
				it.remove();
				continue;
			}
			p.vx *= 1f - 0.8f * dt;
			p.vy += p.gravity * dt;
			p.x += p.vx * dt;
			p.y += p.vy * dt;
			float fade = 1f - p.age / p.life;
			int x = Math.round(p.x), y = Math.round(p.y);
			g.fill(x, y, x + p.size, y + p.size, a(Math.min(1f, fade * 1.5f)) | p.color);
		}
	}

	private static void text(GuiGraphicsExtractor g, Font font, Component text, float cx, float cy, float scale, int color) {
		if ((color >>> 24) < 4) return;
		g.pose().pushMatrix();
		g.pose().translate(cx, cy);
		g.pose().scale(scale, scale);
		g.text(font, text, -font.width(text) / 2, -4, color, false);
		g.pose().popMatrix();
	}

	private static String spaced(String title) {
		StringBuilder b = new StringBuilder();
		for (char c : title.toCharArray()) {
			if (!b.isEmpty()) b.append(' ');
			b.append(c);
		}
		return b.toString();
	}

	private static int a(float alpha) {
		return Math.round(Math.clamp(alpha, 0f, 1f) * 255) << 24;
	}

	private static float ease(float t) {
		t = Math.clamp(t, 0f, 1f);
		return 1f - (1f - t) * (1f - t) * (1f - t);
	}

	private LootCelebration() {}
}
