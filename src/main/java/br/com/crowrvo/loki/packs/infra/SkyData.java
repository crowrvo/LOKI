package br.com.crowrvo.loki.packs.infra;

import br.com.crowrvo.loki.packs.domain.ItemTraits;
import br.com.crowrvo.loki.shared.skyblock.domain.Rarity;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;

import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Function;

public final class SkyData {
	private static final Map<ItemStack, Item> CACHE = new WeakHashMap<>();
	private static final Map<String, Function<Item, Object>> TYPES = Map.ofEntries(
			Map.entry("has_dye_fallback", i -> ItemTraits.dyeFallback(i.name(), i.tag.contains("dye_item"))),
			Map.entry("has_skin_fallback", i -> ItemTraits.skinFallback(i.name(), i.tag.contains("skin"))),
			Map.entry("applied_dye", i -> i.tag.getString("dye_item").orElse(null)),
			Map.entry("helmet_skin", i -> i.tag.getString("skin").orElse(null)),
			Map.entry("modifier", i -> i.tag.getString("modifier").orElse(null)),
			Map.entry("fungi_cutter_mode", i -> i.tag.getString("fungi_cutter_mode").orElse(null)),
			Map.entry("rarity", i -> {
				Rarity r = Rarity.of(i.lore());
				return r == null ? null : r.name().toLowerCase(Locale.ROOT);
			}),
			Map.entry("fuel", i -> ItemTraits.fuel(i.lore())),
			Map.entry("midas_weapon_paid", i -> {
				long paid = i.tag.getIntOr("winning_bid", 0) + (long) i.tag.getIntOr("additional_coins", 0);
				return paid == 0 ? null : paid;
			}),
			Map.entry("personal_accessory_active", i -> {
				String id = i.id == null ? "" : i.id;
				if (!id.startsWith("PERSONAL_COMPACTOR") && !id.startsWith("PERSONAL_DELETOR")) return null;
				var flag = i.tag.getInt("PERSONAL_DELETOR_ACTIVE");
				return flag.isPresent() ? (Object) (flag.get() == 1) : ItemTraits.accessoryActive(i.lore());
			}));

	public static final class Item {
		private final WeakReference<ItemStack> stack;
		final String id;
		final CompoundTag tag;
		private List<String> lore;
		private List<ItemTraits.Gem> gems;
		private final Map<String, Object> values = new HashMap<>();

		private Item(ItemStack stack) {
			this.stack = new WeakReference<>(stack);
			CustomData data = stack.get(DataComponents.CUSTOM_DATA);
			this.tag = data == null ? new CompoundTag() : data.copyTag();
			this.id = tag.getString("id").orElse(null);
		}

		String name() {
			ItemStack s = stack.get();
			return s == null ? "" : s.getHoverName().getString();
		}

		List<String> lore() {
			if (lore == null) {
				ItemStack s = stack.get();
				ItemLore l = s == null ? null : s.get(DataComponents.LORE);
				lore = l == null ? List.of() : l.lines().stream().map(Component::getString).toList();
			}
			return lore;
		}

		List<ItemTraits.Gem> gems() {
			if (gems == null) {
				Map<String, String> flat = new LinkedHashMap<>();
				CompoundTag g = tag.getCompoundOrEmpty("gems");
				for (String key : g.keySet()) {
					Tag v = g.get(key);
					if (v instanceof CompoundTag c) flat.put(key, c.getString("quality").orElse(""));
					else if (v != null) flat.put(key, v.asString().orElse(""));
				}
				gems = ItemTraits.gems(flat);
			}
			return gems;
		}
	}

	private SkyData() {}

	public static synchronized Item of(ItemStack stack) {
		return CACHE.computeIfAbsent(stack, Item::new);
	}

	public static String id(ItemStack stack) {
		return of(stack).id;
	}

	public static Identifier modelId(ItemStack stack) {
		String id = id(stack);
		if (id == null) return null;
		String path = id.toLowerCase(Locale.ROOT).replace(':', '.');
		return Identifier.isValidPath(path) ? Identifier.fromNamespaceAndPath("skyblock", path) : null;
	}

	public static Object value(ItemStack stack, String type) {
		Function<Item, Object> f = TYPES.get(type);
		if (f == null) return null;
		Item item = of(stack);
		synchronized (item) {
			if (item.values.containsKey(type)) return item.values.get(type);
			Object v = f.apply(item);
			item.values.put(type, v);
			return v;
		}
	}

	public static boolean hasGems(ItemStack stack, int amount, String slot, String quality) {
		return ItemTraits.hasGems(of(stack).gems(), amount, slot, quality);
	}
}
