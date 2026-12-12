package br.com.crowrvo.loki.codex.infra;

import br.com.crowrvo.loki.codex.domain.HypixelRecipe;
import br.com.crowrvo.loki.codex.domain.NeuData;
import br.com.crowrvo.loki.codex.domain.NeuData.Recipe;
import br.com.crowrvo.loki.prices.domain.Prices;
import br.com.crowrvo.loki.shared.skyblock.infra.Menus;
import br.com.crowrvo.loki.shared.text.RawText;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.ItemLore;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public final class LearnedRecipes {
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("loki/recipes.json");
	private static final Gson GSON = new Gson();

	private static Map<String, List<JsonObject>> saved;

	public static void register() {
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (screen instanceof AbstractContainerScreen<?> menu && menu.getMenu().slots.size() >= 54) {
				Menus.onChange(menu, () -> read(menu));
			}
		});
	}

	static synchronized List<Recipe> load() {
		if (saved == null) {
			saved = new LinkedHashMap<>();
			try {
				if (Files.exists(FILE)) saved.putAll(Objects.requireNonNullElse(GSON.fromJson(Files.readString(FILE, StandardCharsets.UTF_8),
						new TypeToken<LinkedHashMap<String, List<JsonObject>>>() {}.getType()), Map.of()));
			} catch (Exception e) {
				System.err.println("[loki] could not read learned recipes: " + e);
			}
		}
		List<Recipe> out = new ArrayList<>(fixes());
		saved.forEach((id, list) -> list.forEach(o -> out.add(HypixelRecipe.fromJson(id, o))));
		return out;
	}

	private static void read(AbstractContainerScreen<?> menu) {
		if (!NeuRepo.loaded()) return;
		if (readShop(menu)) return;
		Map<Integer, HypixelRecipe.Cell> cells = new HashMap<>();
		for (Slot slot : menu.getMenu().slots) {
			if (slot.container instanceof Inventory || slot.getItem().isEmpty()) continue;
			ItemStack stack = slot.getItem();
			String id = Objects.requireNonNullElseGet(SkyItems.idOf(stack), () -> BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().toUpperCase(Locale.ROOT));
			cells.put(slot.getContainerSlot(), new HypixelRecipe.Cell(id, stack.getCount(), RawText.toLegacy(stack.getHoverName())));
		}
		Recipe recipe = HypixelRecipe.read(cells);
		if (recipe == null || known(recipe)) return;
		String id = recipe.output().id();
		synchronized (LearnedRecipes.class) {
			load();
			saved.computeIfAbsent(id, k -> new ArrayList<>()).add(HypixelRecipe.toJson(recipe));
		}
		System.out.println("[loki] learned the recipe of " + id + " from Hypixel");
		NeuRepo.addRecipe(recipe);
		save();
	}

	private static boolean readShop(AbstractContainerScreen<?> menu) {
		List<Slot> slots = menu.getMenu().slots.stream().filter(s -> !(s.container instanceof Inventory) && !s.getItem().isEmpty()).toList();
		if (slots.stream().noneMatch(s -> NeuData.strip(RawText.toLegacy(s.getItem().getHoverName())).equals("Sell Item"))) return false;
		var codex = NeuRepo.CODEX;
		String npc = codex.shopkeeper(slots.stream().map(s -> itemId(s.getItem())).filter(Objects::nonNull).toList());
		if (npc == null) return true;
		for (Slot slot : slots) {
			ItemStack stack = slot.getItem();
			ItemLore lore = stack.get(DataComponents.LORE);
			String id = itemId(stack);
			if (lore == null || id == null) continue;
			List<NeuData.Stack> cost = HypixelRecipe.shopCost(lore.lines().stream().map(l -> NeuData.strip(RawText.toLegacy(l))).toList(), codex::idByName);
			if (cost == null) continue;
			Recipe known = codex.recipes(id).stream().filter(r -> r.type() == NeuData.Type.NPC_SHOP && r.extra().equals(npc))
					.findFirst().orElse(null);
			if (known == null || known.inputs().equals(cost)) continue;
			Recipe seen = new Recipe(NeuData.Type.NPC_SHOP, cost, List.of(new NeuData.Stack(id, Math.max(1, stack.getCount()))), known.extra(), List.of(HypixelRecipe.SOURCE));
			synchronized (LearnedRecipes.class) {
				load();
				List<JsonObject> list = saved.computeIfAbsent(id, k -> new ArrayList<>());
				list.removeIf(o -> o.has("npc") && o.get("npc").getAsString().equals(known.extra()));
				list.add(HypixelRecipe.shopJson(seen));
			}
			System.out.println("[loki] corrected the shop cost of " + id + " from Hypixel");
			NeuRepo.replaceShop(seen);
			save();
		}
		return true;
	}

	public static String itemId(ItemStack stack) {
		String id = SkyItems.idOf(stack);
		if (!"PET".equals(id)) return id;
		List<String> keys = Prices.keys(id, stack.get(DataComponents.CUSTOM_DATA).copyTag().getStringOr("petInfo", null), null, null);
		return keys.isEmpty() ? null : keys.getFirst();
	}

	private static List<Recipe> fixes() {
		List<Recipe> out = new ArrayList<>();
		try (var in = LearnedRecipes.class.getResourceAsStream("/assets/loki/codex/recipe_fixes.json")) {
			if (in == null) return out;
			Map<String, List<JsonObject>> fixes = GSON.fromJson(new String(in.readAllBytes(), StandardCharsets.UTF_8),
					new TypeToken<LinkedHashMap<String, List<JsonObject>>>() {}.getType());
			fixes.forEach((id, list) -> list.forEach(o -> out.add(HypixelRecipe.fromJson(id, o))));
		} catch (Exception e) {
			System.err.println("[loki] could not read recipe fixes: " + e);
		}
		return out;
	}

	private static boolean known(Recipe recipe) {
		String id = recipe.output().id();
		boolean crafting = false;
		for (Recipe r : NeuRepo.CODEX.recipes(id)) {
			if (r.type() != NeuData.Type.CRAFTING || !r.output().id().equals(id)) continue;
			if (r.inputs().equals(recipe.inputs())) return true;
			crafting = true;
		}
		return crafting && !learned(id);
	}

	private static synchronized boolean learned(String id) {
		load();
		return saved.getOrDefault(id, List.of()).stream().anyMatch(o -> !o.has("type"));
	}

	private static synchronized void save() {
		try {
			Files.createDirectories(FILE.getParent());
			Files.writeString(FILE, GSON.toJson(saved), StandardCharsets.UTF_8);
		} catch (Exception e) {
			System.err.println("[loki] could not save learned recipes: " + e);
		}
	}

	private LearnedRecipes() {}
}
