package br.com.crowrvo.loki.stash.infra;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.codex.domain.Codex;
import br.com.crowrvo.loki.codex.domain.NeuData;
import br.com.crowrvo.loki.codex.infra.NeuRepo;
import br.com.crowrvo.loki.codex.infra.SkyItems;
import br.com.crowrvo.loki.inventory.infra.Equipment;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;
import br.com.crowrvo.loki.shared.skyblock.infra.Menus;
import br.com.crowrvo.loki.shared.skyblock.infra.SkyProfile;
import br.com.crowrvo.loki.shared.skyblock.domain.Islands;
import br.com.crowrvo.loki.shared.skyblock.infra.WorldInfo;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.stash.domain.Stash;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

public final class StashTracker {
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("loki/stash.json");
	private static final Gson GSON = new GsonBuilder().create();
	private static final Pattern STORAGE_TITLE = Pattern.compile("^(Ender Chest \\(\\d+/\\d+\\)|.*Backpack.*)$");
	private static final int MAX_PINS = 3;

	private static final class Saved {
		Map<String, Stash> profiles = new LinkedHashMap<>();
		Map<String, List<String>> pinned = new LinkedHashMap<>();
		Map<String, Map<String, Long>> amounts = new LinkedHashMap<>();
		List<String> pins;
	}

	private static Saved saved = new Saved();
	private static boolean dirty;
	private static long savedAt;
	private static int tick;

	public static void register() {
		if (!enabled()) return;
		load();
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (++tick % 10 != 0 || mc.player == null || !WorldInfo.skyBlockSidebar() || SkyProfile.key() == null) return;
			if (!Islands.RIFT.contains(WorldInfo.area())) readInventory(mc.player);
			if (dirty && System.currentTimeMillis() - savedAt > 30_000) save();
		});
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			if (!overlay && SkyProfile.key() != null && TabWidgets.strip(RawText.toLegacy(message)).startsWith("[Sacks]")) readSackMessage(message);
		});
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (screen instanceof AbstractContainerScreen<?> menu) Menus.onChange(menu, () -> readMenu(menu));
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> save());
	}

	public static boolean enabled() {
		return LokiClient.CONFIG.inventory.supercrafter;
	}

	public static Stash stash() {
		String key = SkyProfile.key();
		if (key == null) return new Stash();
		Stash stash = saved.profiles.get(key);
		if (stash == null) {
			stash = saved.profiles.remove(SkyProfile.name(key));
			saved.profiles.put(key, stash != null ? stash : (stash = new Stash()));
			dirty = true;
		}
		return stash;
	}

	public static long owned(String id) {
		if (!enabled()) return 0;
		return id.equals(NeuData.COINS) ? purse() : stash().count(id);
	}

	private static long purse() {
		var currencies = WorldInfo.sidebar().currencies();
		String value = currencies.getOrDefault("Purse", currencies.get("Piggy"));
		if (value == null) return 0;
		String digits = TabWidgets.strip(value).trim().split(" ")[0].replace(",", "");
		try {
			return (long) Double.parseDouble(digits);
		} catch (NumberFormatException e) {
			return 0;
		}
	}

	public static List<String> pins() {
		String key = SkyProfile.key();
		if (key == null) return List.of();
		List<String> pins = saved.pinned.get(key);
		if (pins == null) {
			pins = saved.pins != null ? new ArrayList<>(saved.pins) : new ArrayList<>();
			saved.pins = null;
			saved.pinned.put(key, pins);
			dirty = true;
		}
		return pins;
	}

	public static boolean pinned(String id) {
		return pins().contains(id);
	}

	public static void togglePin(String id) {
		if (SkyProfile.key() == null) return;
		List<String> pins = pins();
		if (pins.remove(id)) amounts().remove(id);
		else {
			pins.add(id);
			if (pins.size() > MAX_PINS) amounts().remove(pins.removeFirst());
		}
		dirty = true;
		Plans.forget();
	}

	public static List<Codex.Need> shared(Codex codex) {
		List<NeuData.Recipe> recipes = new ArrayList<>();
		List<Long> times = new ArrayList<>();
		for (String key : pins()) {
			NeuData.Recipe r = codex.pinned(key);
			if (r == null) continue;
			recipes.add(r);
			times.add(Codex.times(r, wanted(key, r)));
		}
		return recipes.size() < 2 ? List.of() : codex.total(recipes, times, StashTracker::owned);
	}

	public static long wanted(String key, NeuData.Recipe r) {
		Long n = amounts().get(key);
		return n != null && n > 0 ? n : Math.max(1, (long) r.output().amount());
	}

	public static void want(String key, long items) {
		if (SkyProfile.key() == null) return;
		amounts().put(key, Math.max(1, items));
		dirty = true;
		Plans.forget();
	}

	private static Map<String, Long> amounts() {
		String key = SkyProfile.key();
		if (key == null) return new HashMap<>();
		if (saved.amounts == null) saved.amounts = new LinkedHashMap<>();
		return saved.amounts.computeIfAbsent(key, k -> new LinkedHashMap<>());
	}

	private static void readInventory(Player player) {
		Map<String, Long> items = new HashMap<>(), armor = new HashMap<>(), equipment = new HashMap<>();
		for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) count(player.getInventory().getItem(i), items);
		for (EquipmentSlot slot : EquipmentSlot.VALUES) if (slot.isArmor()) count(player.getItemBySlot(slot), armor);
		for (ItemStack stack : Equipment.worn()) count(stack, equipment);
		update(Stash.INVENTORY, items);
		update(Stash.ARMOR, armor);
		update(Stash.EQUIPMENT, equipment);
	}

	private static void update(String source, Map<String, Long> items) {
		if (items.equals(stash().sources.getOrDefault(source, Map.of()))) return;
		stash().set(source, items);
		dirty = true;
	}

	private static void count(ItemStack stack, Map<String, Long> into) {
		if (stack.isEmpty()) return;
		String id = SkyItems.idOf(stack);
		if (id != null) into.merge(id, (long) stack.getCount(), Long::sum);
	}

	private static void readMenu(AbstractContainerScreen<?> menu) {
		String title = TabWidgets.strip(RawText.toLegacy(menu.getTitle())).trim();
		boolean storage = STORAGE_TITLE.matcher(title).matches(), sack = title.contains("Sack"), wardrobe = title.startsWith("Wardrobe");
		if (!storage && !sack && !wardrobe || SkyProfile.key() == null) return;
		List<Slot> slots = menu.getMenu().slots.stream().filter(s -> !(s.container instanceof Inventory)).toList();
		if (slots.stream().allMatch(s -> s.getItem().isEmpty())) return;
		if (storage) {
			Map<String, Long> items = new HashMap<>();
			for (Slot s : slots) count(s.getItem(), items);
			update(Stash.STORAGE + title, items);
			return;
		}
		if (wardrobe) {
			readWardrobe(title, slots);
			return;
		}
		var codex = NeuRepo.CODEX;
		for (Slot s : slots) {
			ItemStack stack = s.getItem();
			ItemLore lore = stack.get(DataComponents.LORE);
			if (stack.isEmpty() || lore == null) continue;
			List<String> lines = lore.lines().stream().map(l -> TabWidgets.strip(RawText.toLegacy(l))).toList();
			Stash.sackItem(TabWidgets.strip(RawText.toLegacy(stack.getHoverName())).trim(), lines).forEach((name, n) -> {
				String id = codex.idByName(name);
				if (id == null || stash().sources.getOrDefault(Stash.SACKS, Map.of()).getOrDefault(id, -1L) == n) return;
				stash().put(Stash.SACKS, id, n);
				stash().sacksSynced = true;
				dirty = true;
			});
		}
	}

	private static void readWardrobe(String title, List<Slot> slots) {
		if (slots.size() < 45) return;
		Map<String, Long> items = new HashMap<>();
		for (int col = 0; col < 9; col++) {
			String button = TabWidgets.strip(RawText.toLegacy(slots.get(36 + col).getItem().getHoverName()));
			if (button.contains("Equipped")) continue;
			for (int row = 0; row < 4; row++) count(slots.get(row * 9 + col).getItem(), items);
		}
		update(Stash.WARDROBE + title, items);
	}

	private static void readSackMessage(Component message) {
		Optional<String> hover = message.visitUnbounded((Style style, String text) -> style.getHoverEvent() instanceof HoverEvent.ShowText(Component value)
				? Optional.of(RawText.toLegacy(value)) : Optional.empty(), Style.EMPTY);
		if (hover.isEmpty()) return;
		var codex = NeuRepo.CODEX;
		Stash.sackChanges(TabWidgets.strip(hover.get()), codex::idByName).forEach((id, delta) -> stash().add(Stash.SACKS, id, delta));
		dirty = true;
	}

	private static void load() {
		try {
			if (Files.exists(FILE)) saved = GSON.fromJson(Files.readString(FILE, StandardCharsets.UTF_8), Saved.class);
			if (saved == null) saved = new Saved();
		} catch (Exception e) {
			System.err.println("[loki] could not read stash: " + e);
		}
	}

	private static void save() {
		savedAt = System.currentTimeMillis();
		if (!dirty) return;
		try {
			Files.createDirectories(FILE.getParent());
			Files.writeString(FILE, GSON.toJson(saved), StandardCharsets.UTF_8);
			dirty = false;
		} catch (Exception e) {
			System.err.println("[loki] could not save stash: " + e);
		}
	}

	private StashTracker() {}
}
