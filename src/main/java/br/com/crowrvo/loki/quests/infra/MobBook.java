package br.com.crowrvo.loki.quests.infra;

import br.com.crowrvo.loki.nameplates.domain.MobTag;
import br.com.crowrvo.loki.quests.domain.MobNames;
import br.com.crowrvo.loki.shared.text.RawText;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public final class MobBook {
	private static final Gson GSON = new Gson();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("loki/mob_names.json");
	private static final MobNames NAMES = new MobNames();
	private static final Map<Entity, Component> READ = new WeakHashMap<>();
	private static boolean dirty;
	private static int tick;

	public static void register() {
		load();
		ClientTickEvents.END_CLIENT_TICK.register(MobBook::tick);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> save());
	}

	public static MobNames names() {
		return NAMES;
	}

	private static void tick(Minecraft mc) {
		if (++tick % 40 != 0 || mc.level == null) return;
		for (Entity e : mc.level.entitiesForRendering()) {
			Component name = e instanceof ArmorStand ? e.getCustomName() : null;
			if (name == null || READ.get(e) == name) continue;
			READ.put(e, name);
			MobTag tag = MobTag.parse(RawText.toLegacy(name));
			if (tag != null && NAMES.add(tag.name())) dirty = true;
		}
		if (tick % 1_200 == 0) save();
	}

	private static void load() {
		try {
			if (!Files.exists(FILE)) return;
			List<String> saved = GSON.fromJson(Files.readString(FILE, StandardCharsets.UTF_8), new TypeToken<List<String>>() {}.getType());
			if (saved != null) saved.forEach(NAMES::add);
		} catch (Exception e) {
			System.err.println("[loki] could not read mob names: " + e);
		}
	}

	private static void save() {
		if (!dirty) return;
		try {
			Files.createDirectories(FILE.getParent());
			Files.writeString(FILE, GSON.toJson(NAMES.all()), StandardCharsets.UTF_8);
			dirty = false;
		} catch (Exception e) {
			System.err.println("[loki] could not save mob names: " + e);
		}
	}

	private MobBook() {}
}
