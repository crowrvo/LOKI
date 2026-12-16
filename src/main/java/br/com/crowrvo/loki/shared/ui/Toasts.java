package br.com.crowrvo.loki.shared.ui;

import br.com.crowrvo.loki.shared.text.RawText;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public final class Toasts {
	private static final long SHOW_MS = 5000, FADE_MS = 300;
	private static final int MAX = 3, TOP = 34;

	public enum Sound {NONE, BELL, CHIME, FANFARE}

	private record Pending(Component text, ItemStack icon) {}

	private record Toast(Component text, ItemStack icon, long at) {}

	private static final List<Toast> SHOWN = new ArrayList<>();
	private static final Deque<Pending> QUEUE = new ArrayDeque<>();

	public static void register() {
		HudElementRegistry.attachElementAfter(VanillaHudElements.BOSS_BAR, Identifier.fromNamespaceAndPath("loki", "toasts"), (g, delta) -> render(g));
	}

	public static void show(String legacy, boolean sound) {
		show(legacy, ItemStack.EMPTY, sound ? Sound.BELL : Sound.NONE);
	}

	public static void show(String legacy, ItemStack icon, Sound sound) {
		QUEUE.add(new Pending(RawText.fromLegacy(legacy, '§'), icon));
		switch (sound) {
			case BELL -> UiSounds.play(SoundEvents.NOTE_BLOCK_BELL, 1.2f, 0.25f);
			case CHIME -> {
				UiSounds.play(SoundEvents.AMETHYST_BLOCK_RESONATE, 1.2f, 1f);
				UiSounds.play(SoundEvents.NOTE_BLOCK_BELL, 1.4f, 0.25f);
			}
			case FANFARE -> UiSounds.play(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1f, 0.25f);
			case NONE -> {}
		}
	}

	private static void render(GuiGraphicsExtractor g) {
		long now = System.currentTimeMillis();
		SHOWN.removeIf(t -> now - t.at > SHOW_MS);
		while (SHOWN.size() < MAX && !QUEUE.isEmpty()) {
			Pending p = QUEUE.poll();
			SHOWN.add(new Toast(p.text, p.icon, now));
		}
		Font font = Theme.font();
		int y = TOP;
		for (Toast t : SHOWN) {
			long age = now - t.at;
			float alpha = Math.clamp(Math.min(age, SHOW_MS - age) / (float) FADE_MS, 0.02f, 1f);
			int iconW = t.icon.isEmpty() ? 0 : 18;
			int w = font.width(t.text) + 14 + iconW, x = (g.guiWidth() - w) / 2;
			Theme.nameplate(g, x, y, w, alpha);
			if (iconW > 0 && alpha > 0.5f) g.item(t.icon, x + 6, y + (Theme.NAMEPLATE_H - 16) / 2);
			g.text(font, t.text, x + 7 + iconW, y + 4, (int) (alpha * 255) << 24 | 0xFFFFFF, true);
			y += Theme.NAMEPLATE_H + 2;
		}
	}

	private Toasts() {}
}
