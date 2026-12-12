package br.com.crowrvo.loki.shared.skyblock.infra;

import br.com.crowrvo.loki.shared.skyblock.domain.Islands;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class SkyProfile {
	private static final long SETTLE_MS = 2000;

	private static Level level;
	private static long changedAt;
	private static String profile;

	public static String key() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level != level) {
			level = mc.level;
			changedAt = System.currentTimeMillis();
			profile = null;
		}
		if (level == null || System.currentTimeMillis() - changedAt < SETTLE_MS) return null;
		String shown = fromTab();
		if (shown != null) profile = shown;
		return profile == null ? null : mc.getUser().getProfileId() + "/" + profile;
	}

	public static String name(String key) {
		return key.substring(key.indexOf('/') + 1);
	}

	public static Path file(String key, String name, String legacy) {
		Path loki = FabricLoader.getInstance().getConfigDir().resolve("loki");
		Path file = loki.resolve("profiles").resolve(key).resolve(name), old = loki.resolve(legacy);
		try {
			if (!Files.exists(file) && Files.exists(old)) {
				Files.createDirectories(file.getParent());
				Files.move(old, file);
			}
		} catch (IOException e) {
			System.err.println("[loki] could not move " + old + ": " + e);
		}
		return file;
	}

	private static String fromTab() {
		for (var section : WorldInfo.tab()) {
			if (!section.is("Profile")) continue;
			String name = TabWidgets.strip(section.value()).trim();
			if (name.isEmpty()) continue;
			name = name.split(" ")[0];
			return Islands.RIFT.contains(WorldInfo.area()) ? new StringBuilder(name).reverse().toString() : name;
		}
		return null;
	}

	private SkyProfile() {}
}
