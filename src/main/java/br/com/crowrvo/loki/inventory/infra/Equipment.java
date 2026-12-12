package br.com.crowrvo.loki.inventory.infra;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;
import br.com.crowrvo.loki.shared.skyblock.infra.Menus;
import br.com.crowrvo.loki.shared.skyblock.infra.SkyProfile;
import br.com.crowrvo.loki.shared.text.RawText;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.item.ItemStack;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public final class Equipment {
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("loki/equipment.json");
	private static final int[] SLOTS = {10, 19, 28, 37};

	private static JsonObject saved = new JsonObject();
	private static String shownProfile;
	private static ItemStack[] shown;

	public static void register() {
		if (!LokiClient.CONFIG.inventory.equipment) return;
		load();
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (screen instanceof AbstractContainerScreen<?> menu && source(menu)) {
				Menus.onChange(menu, () -> read(menu));
				ScreenEvents.remove(screen).register(s -> save());
			}
		});
	}

	private static boolean source(AbstractContainerScreen<?> menu) {
		String title = TabWidgets.strip(RawText.toLegacy(menu.getTitle()));
		return title.contains("Your Equipment") || title.endsWith("Loadouts");
	}

	private static void read(AbstractContainerScreen<?> menu) {
		RegistryOps<JsonElement> ops = ops();
		if (ops == null || menu.getMenu().slots.size() <= SLOTS[3]) return;
		JsonArray items = new JsonArray();
		boolean any = false;
		for (int slot : SLOTS) {
			ItemStack stack = menu.getMenu().getSlot(slot).getItem();
			any |= !stack.isEmpty();
			boolean empty = stack.isEmpty() || BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().endsWith("glass_pane")
					|| TabWidgets.strip(RawText.toLegacy(stack.getHoverName())).startsWith("Empty");
			items.add(empty ? new JsonObject() : ItemStack.CODEC.encodeStart(ops, stack).result().orElse(new JsonObject()));
		}
		String profile = SkyProfile.key();
		if (!any || profile == null || items.equals(saved.get(profile))) return;
		saved.add(profile, items);
		if (profile.equals(shownProfile)) shown = null;
	}

	public static List<ItemStack> worn() {
		return List.of(items());
	}

	private static ItemStack[] items() {
		String profile = SkyProfile.key();
		if (shown != null && Objects.equals(profile, shownProfile)) return shown;
		ItemStack[] out = new ItemStack[4];
		Arrays.fill(out, ItemStack.EMPTY);
		if (profile == null) return out;
		if (!saved.has(profile) && saved.has(SkyProfile.name(profile))) saved.add(profile, saved.remove(SkyProfile.name(profile)));
		RegistryOps<JsonElement> ops = ops();
		JsonElement items = saved.get(profile);
		if (ops == null || items == null || !items.isJsonArray()) return out;
		for (int i = 0; i < Math.min(4, items.getAsJsonArray().size()); i++) {
			JsonElement item = items.getAsJsonArray().get(i);
			if (item.isJsonObject() && !item.getAsJsonObject().isEmpty())
				out[i] = ItemStack.CODEC.parse(ops, item).result().orElse(ItemStack.EMPTY);
		}
		shownProfile = profile;
		return shown = out;
	}

	private static RegistryOps<JsonElement> ops() {
		var level = Minecraft.getInstance().level;
		return level == null ? null : RegistryOps.create(JsonOps.INSTANCE, level.registryAccess());
	}

	private static void load() {
		try {
			if (Files.exists(FILE)) saved = JsonParser.parseString(Files.readString(FILE, StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (Exception e) {
			System.err.println("[loki] could not read equipment: " + e);
		}
	}

	private static void save() {
		try {
			Files.createDirectories(FILE.getParent());
			Files.writeString(FILE, saved.toString(), StandardCharsets.UTF_8);
		} catch (IOException e) {
			System.err.println("[loki] could not save equipment: " + e);
		}
	}

	private Equipment() {}
}
