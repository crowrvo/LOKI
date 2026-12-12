package br.com.crowrvo.loki.dev.infra;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.codex.infra.SkyItems;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;
import br.com.crowrvo.loki.shared.skyblock.infra.WorldInfo;
import br.com.crowrvo.loki.shared.text.RawText;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class MenuRecorder {
	public static void register() {
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (!(screen instanceof AbstractContainerScreen<?> container)) return;
			ScreenEvents.remove(screen).register(s -> {
				if (LokiClient.CONFIG.dev.recordMenus && WorldInfo.skyBlockSidebar()) save(container);
			});
		});
	}

	private static void save(AbstractContainerScreen<?> screen) {
		JsonObject menu = new JsonObject();
		String title = RawText.toLegacy(screen.getTitle());
		menu.addProperty("title", title);
		menu.addProperty("type", screen.getClass().getSimpleName());
		JsonArray slots = new JsonArray();
		int size = 0;
		for (Slot slot : screen.getMenu().slots) {
			if (slot.container instanceof Inventory) continue;
			size++;
			ItemStack stack = slot.getItem();
			if (stack.isEmpty()) continue;
			JsonObject item = new JsonObject();
			item.addProperty("slot", slot.index);
			item.addProperty("item", BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath());
			if (stack.getCount() > 1) item.addProperty("count", stack.getCount());
			item.addProperty("name", RawText.toLegacy(stack.getHoverName()));
			ItemLore lore = stack.get(DataComponents.LORE);
			if (lore != null && !lore.lines().isEmpty()) {
				JsonArray lines = new JsonArray();
				lore.lines().forEach(l -> lines.add(RawText.toLegacy(l)));
				item.add("lore", lines);
			}
			String id = SkyItems.idOf(stack);
			if (id != null) item.addProperty("id", id);
			slots.add(item);
		}
		menu.addProperty("size", size);
		menu.add("slots", slots);
		String name = TabWidgets.strip(title).replaceAll("[^A-Za-z0-9 ()_-]", "").strip();
		if (name.isEmpty()) name = "untitled";
		Path file = FabricLoader.getInstance().getConfigDir().resolve("loki/menus/" + name + ".json");
		try {
			Files.createDirectories(file.getParent());
			Files.writeString(file, new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(menu), StandardCharsets.UTF_8);
		} catch (IOException e) {
			System.err.println("[loki] could not record menu " + name + ": " + e);
		}
	}

	private MenuRecorder() {}
}
