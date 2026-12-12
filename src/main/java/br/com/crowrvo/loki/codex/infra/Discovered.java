package br.com.crowrvo.loki.codex.infra;

import br.com.crowrvo.loki.codex.domain.NeuData;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;
import br.com.crowrvo.loki.shared.text.RawText;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class Discovered {
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("loki/discovered.json");
	private static final Gson GSON = new Gson();
	private static final Set<String> SHARED = Set.of("PET", "ENCHANTED_BOOK", "RUNE", "UNIQUE_RUNE", "POTION", "ATTRIBUTE_SHARD",
			"NEW_YEAR_CAKE", "PARTY_HAT_CRAB", "PARTY_HAT_SLOTH", "BALLOON_HAT_2024", "DUNGEON_STONE");
	private static final ExecutorService WIKI = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "loki-discovered-wiki");
		t.setDaemon(true);
		return t;
	});

	record Entry(String item, String name, List<String> lore, String wiki) {}

	private static Map<String, Entry> entries;

	static synchronized List<NeuData.Item> load() {
		if (entries == null) {
			entries = new LinkedHashMap<>();
			try {
				if (Files.exists(FILE)) entries.putAll(Objects.requireNonNullElse(GSON.fromJson(Files.readString(FILE, StandardCharsets.UTF_8),
						new TypeToken<LinkedHashMap<String, Entry>>() {}.getType()), Map.of()));
			} catch (Exception e) {
				System.err.println("[loki] could not read discovered items: " + e);
			}
		}
		List<NeuData.Item> out = new ArrayList<>();
		entries.forEach((id, e) -> out.add(item(NeuData.neuId(id), e)));
		return out;
	}

	static void learn(String id, ItemStack stack) {
		if (!NeuRepo.loaded() || NeuRepo.ITEMS.containsKey(id) || SHARED.contains(id) || !id.matches("[A-Z0-9_:;\\-]{2,64}")) return;
		synchronized (Discovered.class) {
			load();
			if (entries.containsKey(id)) return;
		}
		String name = RawText.toLegacy(stack.getHoverName());
		ItemLore lore = stack.get(DataComponents.LORE);
		List<String> lines = lore == null ? List.of() : lore.lines().stream().map(RawText::toLegacy).toList();
		Entry entry = new Entry(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath(), name, lines, "");
		synchronized (Discovered.class) {
			load();
			if (entries.containsKey(id)) return;
			entries.put(id, entry);
		}
		System.out.println("[loki] discovered " + id + " (not in the NEU repo)");
		if (NeuRepo.addMissing(item(id, entry))) NeuRepo.reindex();
		save();
		lookUp(id, TabWidgets.strip(name).trim());
	}

	private static void lookUp(String id, String name) {
		WIKI.execute(() -> {
			String page = WikiRepo.search(name).join();
			if (page == null) return;
			Entry updated;
			synchronized (Discovered.class) {
				Entry e = entries.get(id);
				if (e == null) return;
				updated = new Entry(e.item, e.name, e.lore, page);
				entries.put(id, updated);
			}
			save();
			Minecraft.getInstance().execute(() -> NeuRepo.replaceDiscovered(item(id, updated)));
		});
	}

	private static NeuData.Item item(String id, Entry e) {
		return new NeuData.Item(id, e.item, 0, e.name, e.lore, "", "", e.wiki, null);
	}

	private static synchronized void save() {
		try {
			Files.createDirectories(FILE.getParent());
			Files.writeString(FILE, GSON.toJson(entries), StandardCharsets.UTF_8);
		} catch (Exception e) {
			System.err.println("[loki] could not save discovered items: " + e);
		}
	}

	private Discovered() {}
}
