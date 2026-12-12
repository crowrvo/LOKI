package br.com.crowrvo.loki.codex.infra;

import br.com.crowrvo.loki.shared.skyblock.infra.Menus;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.mojang.authlib.properties.Property;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public final class SkyLooks {
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("loki/looks.json");
	private static final Gson GSON = new Gson();

	record Look(String item, String model, String texture, Integer color) {}

	private static Map<String, Look> looks = new HashMap<>();
	private static boolean dirty;
	private static int tick;

	public static void register() {
		load();
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (++tick % 20 != 0 || mc.player == null) return;
			Inventory inv = mc.player.getInventory();
			for (int i = 0; i < inv.getContainerSize(); i++) learn(inv.getItem(i));
			if (dirty && tick % 600 == 0) save();
		});
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (!(screen instanceof AbstractContainerScreen<?> menu)) return;
			Menus.onChange(menu, () -> {
				for (Slot slot : menu.getMenu().slots) learn(slot.getItem());
			});
			ScreenEvents.remove(screen).register(s -> save());
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> save());
	}

	private static void learn(ItemStack stack) {
		if (stack.isEmpty()) return;
		String id = SkyItems.idOf(stack);
		if (id == null) return;
		Discovered.learn(id, stack);
		if (!NeuRepo.ITEMS.containsKey(id)) return;
		Identifier model = stack.get(DataComponents.ITEM_MODEL);
		var profile = stack.get(DataComponents.PROFILE);
		String texture = profile == null ? null : profile.partialProfile().properties().get("textures").stream()
				.map(Property::value).findFirst().orElse(null);
		DyedItemColor dye = stack.get(DataComponents.DYED_COLOR);
		Look look = new Look(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), model == null ? null : model.toString(),
				texture, dye == null ? null : dye.rgb());
		synchronized (SkyLooks.class) {
			if (look.equals(looks.get(id))) return;
			looks.put(id, look);
			dirty = true;
		}
		SkyItems.forget(id);
	}

	static synchronized Look of(String id) {
		return looks.get(id);
	}

	private static void load() {
		try {
			if (Files.exists(FILE)) looks = Objects.requireNonNullElseGet(GSON.fromJson(Files.readString(FILE, StandardCharsets.UTF_8),
					new TypeToken<HashMap<String, Look>>() {}.getType()), HashMap::new);
		} catch (Exception e) {
			System.err.println("[loki] could not read item looks: " + e);
		}
	}

	private static synchronized void save() {
		if (!dirty) return;
		try {
			Files.createDirectories(FILE.getParent());
			Files.writeString(FILE, GSON.toJson(looks), StandardCharsets.UTF_8);
			dirty = false;
		} catch (Exception e) {
			System.err.println("[loki] could not save item looks: " + e);
		}
	}

	private SkyLooks() {}
}
