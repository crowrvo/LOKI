package br.com.crowrvo.loki.shared.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.shared.skyblock.infra.Menus;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

public final class UiSounds {
	private static final long CLICK_GAP_MS = 80, HOVER_MS = 100;
	private static long clickedAt, hoveredAt;

	public static void register() {
		Menus.onClick(UiSounds::click);
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (screen.getClass().getName().startsWith("br.com.crowrvo.loki.")) page();
			ScreenMouseEvents.beforeMouseClick(screen).register((s, event) -> {
				if (!(s instanceof TitleScreen) && System.currentTimeMillis() - hoveredAt < HOVER_MS) click();
			});
		});
	}

	public static void hovered() {
		hoveredAt = System.currentTimeMillis();
	}

	public static void click() {
		long now = System.currentTimeMillis();
		if (!LokiClient.CONFIG.sounds.interfaceSounds || now - clickedAt < CLICK_GAP_MS) return;
		clickedAt = now;
		play(SoundEvents.WOODEN_BUTTON_CLICK_ON, 1.25f + (float) Math.random() * 0.15f, 0.5f);
	}

	public static void page() {
		if (LokiClient.CONFIG.sounds.interfaceSounds) play(SoundEvents.BOOK_PAGE_TURN, 0.9f + (float) Math.random() * 0.2f, 0.9f);
	}

	public static void play(SoundEvent sound, float pitch, float volume) {
		play(Holder.direct(sound), pitch, volume);
	}

	public static void play(Holder<SoundEvent> sound, float pitch, float volume) {
		float v = volume * LokiClient.CONFIG.sounds.volume / 100f;
		if (v > 0.001f) Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound.value(), pitch, v));
	}

	private UiSounds() {}
}
