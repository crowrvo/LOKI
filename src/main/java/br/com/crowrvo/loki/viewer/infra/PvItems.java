package br.com.crowrvo.loki.viewer.infra;

import br.com.crowrvo.loki.codex.domain.NeuData;
import br.com.crowrvo.loki.codex.infra.SkyItems;
import br.com.crowrvo.loki.codex.infra.NeuRepo;
import br.com.crowrvo.loki.prices.domain.Networth;
import br.com.crowrvo.loki.prices.domain.Upgrades;
import br.com.crowrvo.loki.viewer.domain.Bestiary;
import com.google.gson.JsonParser;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class PvItems {
	public record Item(String id, String name, List<String> lore, ItemStack stack, int count, Networth.Piece piece) {
		public boolean empty() {
			return id.isEmpty();
		}
	}

	public static final Item EMPTY = new Item("", "", List.of(), ItemStack.EMPTY, 0, null);

	public static List<Item> decode(String base64) {
		List<Item> items = new ArrayList<>();
		if (base64 == null || base64.isEmpty()) return items;
		try {
			CompoundTag root = NbtIo.readCompressed(new ByteArrayInputStream(Base64.getDecoder().decode(base64)), NbtAccounter.unlimitedHeap());
			ListTag list = root.getListOrEmpty("i");
			for (int i = 0; i < list.size(); i++) items.add(item(list.getCompoundOrEmpty(i)));
		} catch (Exception e) {
			System.err.println("[loki] could not read inventory: " + e);
		}
		return items;
	}

	private static Item item(CompoundTag tag) {
		CompoundTag extra = tag.getCompoundOrEmpty("tag").getCompoundOrEmpty("ExtraAttributes");
		String id = NeuData.neuId(extra.getStringOr("id", ""));
		if (id.isEmpty()) return EMPTY;
		CompoundTag display = tag.getCompoundOrEmpty("tag").getCompoundOrEmpty("display");
		List<String> lore = new ArrayList<>();
		ListTag lines = display.getListOrEmpty("Lore");
		for (int i = 0; i < lines.size(); i++) lore.add(lines.getStringOr(i, ""));
		int count = tag.getByteOr("Count", (byte) 1);
		return new Item(id, display.getStringOr("Name", id), List.copyOf(lore), SkyItems.stack(id), count, piece(id, count, extra));
	}

	private static Networth.Piece piece(String id, int count, CompoundTag extra) {
		CompoundTag gemTag = extra.getCompoundOrEmpty("gems");
		Map<String, String> gems = new HashMap<>();
		for (String k : gemTag.keySet()) {
			Tag t = gemTag.get(k);
			if (t instanceof CompoundTag c) c.getString("quality").ifPresent(q -> gems.put(k, q));
			else gemTag.getString(k).ifPresent(v -> gems.put(k, v));
		}
		return new Networth.Piece(id, count, extra.getString("petInfo").orElse(null), ints(extra.getCompoundOrEmpty("enchantments")),
				ints(extra.getCompoundOrEmpty("runes")), extra.getIntOr("rarity_upgrades", 0), extra.getIntOr("hot_potato_count", 0),
				extra.getIntOr("art_of_war_count", 0), gems, extra.getString("modifier").orElse(null),
				Math.max(extra.getIntOr("upgrade_level", 0), extra.getIntOr("dungeon_item_level", 0)));
	}

	private static Map<String, Integer> ints(CompoundTag tag) {
		Map<String, Integer> out = new HashMap<>();
		for (String k : tag.keySet()) out.put(k, tag.getIntOr(k, 0));
		return out;
	}

	private static Upgrades upgrades;
	private static String upgradesFrom;

	public static Upgrades upgrades() {
		String stones = NeuRepo.constant("reforgestones"), costs = NeuRepo.constant("essencecosts");
		if (stones == null || costs == null) return Upgrades.NONE;
		if (upgrades == null || !costs.equals(upgradesFrom)) {
			upgrades = Upgrades.parse(stones, costs);
			upgradesFrom = costs;
		}
		return upgrades;
	}

	private static List<Bestiary.Island> bestiary = List.of();
	private static String bestiaryFrom;

	public static List<Bestiary.Island> bestiary() {
		String json = NeuRepo.constant("bestiary");
		if (json == null) return List.of();
		if (!json.equals(bestiaryFrom)) {
			bestiary = Bestiary.parse(JsonParser.parseString(json).getAsJsonObject());
			bestiaryFrom = json;
		}
		return bestiary;
	}

	private PvItems() {}
}
