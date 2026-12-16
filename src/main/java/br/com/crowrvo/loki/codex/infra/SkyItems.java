package br.com.crowrvo.loki.codex.infra;

import br.com.crowrvo.loki.codex.domain.NeuData;
import br.com.crowrvo.loki.codex.domain.PetStats;
import br.com.crowrvo.loki.shared.text.RawText;
import com.google.common.collect.LinkedHashMultimap;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.ResolvableProfile;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class SkyItems {
	private static final Pattern TEXTURE = Pattern.compile("Value:\"([A-Za-z0-9+/=]+)\"");
	private static final String[] COLORS = {"white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
			"light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"};
	private static final Map<String, String> LEGACY = new HashMap<>();
	private static final Map<String, ItemStack> CACHE = new HashMap<>();
	private static final Pattern ITEM_MODEL = Pattern.compile("ItemModel:\"([a-z0-9_.-]+:[a-z0-9_./-]+)\"");
	private static final Identifier NO_MODEL = Identifier.fromNamespaceAndPath("loki", "no_such_item_model");
	private static Object models;

	static {
		String[][] pairs = {
				{"gold_sword", "golden_sword"}, {"gold_axe", "golden_axe"}, {"gold_pickaxe", "golden_pickaxe"},
				{"gold_spade", "golden_shovel"}, {"gold_hoe", "golden_hoe"}, {"wood_sword", "wooden_sword"},
				{"wood_axe", "wooden_axe"}, {"wood_pickaxe", "wooden_pickaxe"}, {"wood_spade", "wooden_shovel"},
				{"wood_hoe", "wooden_hoe"}, {"stone_spade", "stone_shovel"}, {"iron_spade", "iron_shovel"},
				{"diamond_spade", "diamond_shovel"}, {"gold_helmet", "golden_helmet"}, {"gold_chestplate", "golden_chestplate"},
				{"gold_leggings", "golden_leggings"}, {"gold_boots", "golden_boots"}, {"gold_ingot", "gold_ingot"},
				{"gold_nugget", "gold_nugget"}, {"gold_block", "gold_block"}, {"gold_ore", "gold_ore"},
				{"gold_record", "music_disc_13"}, {"green_record", "music_disc_cat"}, {"record_11", "music_disc_11"},
				{"skull", "skeleton_skull"}, {"ink_sack", "ink_sac"}, {"red_rose", "poppy"}, {"yellow_flower", "dandelion"},
				{"log", "oak_log"}, {"log_2", "acacia_log"}, {"planks", "oak_planks"}, {"wood_step", "oak_slab"},
				{"sapling", "oak_sapling"}, {"leaves", "oak_leaves"}, {"leaves_2", "acacia_leaves"}, {"wool", "white_wool"},
				{"carpet", "white_carpet"}, {"stained_glass", "white_stained_glass"}, {"stained_glass_pane", "white_stained_glass_pane"},
				{"stained_hardened_clay", "white_terracotta"}, {"hardened_clay", "terracotta"}, {"melon", "melon_slice"},
				{"melon_block", "melon"}, {"speckled_melon", "glistering_melon_slice"}, {"reeds", "sugar_cane"},
				{"fireworks", "firework_rocket"}, {"firework_charge", "firework_star"}, {"enchanted_book", "enchanted_book"},
				{"web", "cobweb"}, {"red_mushroom", "red_mushroom"}, {"huge_mushroom_1", "brown_mushroom_block"},
				{"huge_mushroom_2", "red_mushroom_block"}, {"monster_egg", "infested_stone"}, {"spawn_egg", "pig_spawn_egg"},
				{"monster_spawner", "spawner"}, {"mob_spawner", "spawner"}, {"netherrack", "netherrack"},
				{"nether_brick", "nether_bricks"}, {"netherbrick", "nether_brick"}, {"quartz_ore", "nether_quartz_ore"},
				{"lit_pumpkin", "jack_o_lantern"}, {"snow_ball", "snowball"}, {"boat", "oak_boat"}, {"bed", "red_bed"},
				{"wooden_door", "oak_door"}, {"fence", "oak_fence"}, {"fence_gate", "oak_fence_gate"},
				{"trap_door", "oak_trapdoor"}, {"sign", "oak_sign"}, {"cooked_fished", "cooked_cod"}, {"cooked_fish", "cooked_cod"},
				{"fish", "cod"}, {"raw_fish", "cod"}, {"pork", "porkchop"}, {"grilled_pork", "cooked_porkchop"},
				{"mushroom_soup", "mushroom_stew"}, {"wooden_button", "oak_button"}, {"wooden_pressure_plate", "oak_pressure_plate"},
				{"stone_slab", "stone_slab"}, {"double_plant", "sunflower"}, {"tallgrass", "short_grass"}, {"grass", "grass_block"},
				{"brick_block", "bricks"}, {"stonebrick", "stone_bricks"}, {"end_stone", "end_stone"}, {"mycel", "mycelium"},
				{"waterlily", "lily_pad"}, {"redstone_lamp", "redstone_lamp"}, {"golden_rail", "powered_rail"},
				{"chest_minecart", "chest_minecart"}, {"command_block_minecart", "command_block_minecart"},
				{"silver_glazed_terracotta", "light_gray_glazed_terracotta"}, {"dye", "ink_sac"}, {"coal", "coal"},
				{"sponge", "sponge"}, {"prismarine", "prismarine"}, {"quartz_block", "quartz_block"},
				{"exp_bottle", "experience_bottle"}, {"eye_of_ender", "ender_eye"}, {"empty_map", "map"},
				{"clock", "clock"}, {"watch", "clock"}, {"book_and_quill", "writable_book"}, {"writable_book", "writable_book"},
				{"potion", "potion"}, {"banner", "white_banner"}, {"carrot_on_a_stick", "carrot_on_a_stick"},
				{"iron_bars", "iron_bars"}, {"stone_stairs", "cobblestone_stairs"}, {"magma_cream", "magma_cream"},
		};
		for (String[] p : pairs) LEGACY.put(p[0], p[1]);
	}

	public static synchronized ItemStack shown(String skyblockId) {
		Object missing = Minecraft.getInstance().getModelManager().getItemModel(NO_MODEL);
		if (missing != models) {
			CACHE.clear();
			models = missing;
		}
		return CACHE.computeIfAbsent(skyblockId, SkyItems::build);
	}

	public static synchronized ItemStack stack(String skyblockId) {
		Object missing = Minecraft.getInstance().getModelManager().getItemModel(NO_MODEL);
		if (missing != models) {
			CACHE.clear();
			models = missing;
		}
		ItemStack cached = CACHE.get(skyblockId);
		if (cached != null) return cached.copy();
		ItemStack built = build(skyblockId);
		CACHE.put(skyblockId, built);
		return built.copy();
	}

	public static synchronized void clearCache() { CACHE.clear(); }

	static synchronized void forget(String id) { CACHE.remove(id); }

	public static ItemStack pet(String id, int level) {
		NeuData.Item item = NeuRepo.ITEMS.get(id);
		ItemStack stack = stack(id);
		if (item == null) return stack;
		List<String> lore = new ArrayList<>();
		for (String l : item.lore()) lore.add(PetStats.fill(id, level, l));
		return named(stack, PetStats.fill(id, level, item.name()), lore, id);
	}

	public static List<Component> petTooltip(String id, int level) {
		NeuData.Item item = NeuRepo.ITEMS.get(id);
		if (item == null) return List.of(Component.literal(id));
		List<Component> out = new ArrayList<>();
		out.add(noItalic(PetStats.fill(id, level, item.name())));
		for (String l : item.lore()) out.add(noItalic(PetStats.fill(id, level, l)));
		return out;
	}

	private static ItemStack build(String id) {
		if (PetStats.isPet(id)) return petBase(id);
		return buildRaw(id);
	}

	private static ItemStack petBase(String id) {
		ItemStack stack = buildRaw(id);
		NeuData.Item item = NeuRepo.ITEMS.get(id);
		if (item == null) return stack;
		int lvl = PetStats.maxLevel(id);
		List<String> lore = new ArrayList<>();
		for (String l : item.lore()) lore.add(PetStats.fill(id, lvl, l));
		return named(stack, PetStats.fill(id, lvl, item.name()), lore, id);
	}

	private static ItemStack buildRaw(String id) {
		if (id.equals("SKYBLOCK_COIN")) return named(new ItemStack(Items.GOLD_NUGGET), "§6Coins", List.of(), id);
		NeuData.Item item = NeuRepo.ITEMS.get(id);
		if (item == null) return named(new ItemStack(Items.BARRIER), "§c" + id, List.of("§7Unknown item"), id);
		SkyLooks.Look look = SkyLooks.of(id);
		Item base = look == null ? null : BuiltInRegistries.ITEM.getOptional(Identifier.tryParse(look.item())).orElse(null);
		ItemStack stack = new ItemStack(base != null ? base : modernItem(item.itemId(), item.damage()));
		String texture = look != null && look.texture() != null ? look.texture() : headTexture(item);
		if (stack.is(Items.PLAYER_HEAD) && texture != null) {
			LinkedHashMultimap<String, Property> props = LinkedHashMultimap.create();
			props.put("textures", new Property("textures", texture));
			UUID uuid = UUID.nameUUIDFromBytes(texture.getBytes(StandardCharsets.UTF_8));
			stack.set(DataComponents.PROFILE, ResolvableProfile.createResolved(new GameProfile(uuid, "", new PropertyMap(props))));
		}
		if (look != null && look.color() != null) stack.set(DataComponents.DYED_COLOR, new DyedItemColor(look.color()));
		Identifier modelId = look != null ? (look.model() == null ? null : Identifier.tryParse(look.model())) : neuModel(item);
		if (modelId != null && hasModel(modelId)) stack.set(DataComponents.ITEM_MODEL, modelId);
		return named(stack, item.name().isEmpty() ? id : item.name(), item.lore(), id);
	}

	private static String headTexture(NeuData.Item item) {
		Matcher m = TEXTURE.matcher(item.nbt());
		return m.find() ? m.group(1) : null;
	}

	private static Identifier neuModel(NeuData.Item item) {
		Matcher m = ITEM_MODEL.matcher(item.nbt());
		return m.find() ? Identifier.tryParse(m.group(1)) : null;
	}

	private static ItemStack named(ItemStack stack, String name, List<String> lore, String id) {
		stack.set(DataComponents.CUSTOM_NAME, noItalic(name));
		List<Component> lines = new ArrayList<>();
		for (String l : lore) lines.add(noItalic(l));
		stack.set(DataComponents.LORE, new ItemLore(lines));
		CompoundTag tag = new CompoundTag();
		tag.putString("id", NeuData.hypixelId(id));
		stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
		return stack;
	}

	private static boolean hasModel(Identifier id) {
		var models = Minecraft.getInstance().getModelManager();
		var model = models.getItemModel(id);
		return model != null && model != models.getItemModel(NO_MODEL);
	}

	private static Component noItalic(String legacy) {
		return RawText.fromLegacy("§r" + legacy, '§').copy().withStyle(s -> s.withItalic(false));
	}

	static Item modernItem(String legacyId, int damage) {
		String name = legacyId.startsWith("minecraft:") ? legacyId.substring(10) : legacyId;
		if (name.equals("skull")) {
			return switch (damage) {
				case 1 -> Items.WITHER_SKELETON_SKULL;
				case 2 -> Items.ZOMBIE_HEAD;
				case 3 -> Items.PLAYER_HEAD;
				case 4 -> Items.CREEPER_HEAD;
				default -> Items.SKELETON_SKULL;
			};
		}
		if (damage > 0 && damage < 16) {
			String color = COLORS[damage];
			switch (name) {
				case "wool", "carpet", "stained_glass", "stained_glass_pane", "banner" -> name = color + "_" + name;
				case "stained_hardened_clay" -> name = color + "_terracotta";
				case "dye" -> name = COLORS[15 - damage] + "_dye";
				default -> { }
			}
		}
		if (name.equals("dye") && damage == 0) return Items.INK_SAC;
		if (name.equals("dye") && damage == 4) return Items.LAPIS_LAZULI;
		if (name.equals("dye") && damage == 3) return Items.COCOA_BEANS;
		if (name.equals("dye") && damage == 15) return Items.BONE_MEAL;
		Item direct = lookup(name);
		if (direct != null) return direct;
		String mapped = LEGACY.get(name);
		Item legacy = mapped != null ? lookup(mapped) : null;
		return legacy != null ? legacy : Items.PAPER;
	}

	private static Item lookup(String name) {
		Identifier key = Identifier.tryParse("minecraft:" + name);
		if (key == null) return null;
		return BuiltInRegistries.ITEM.getOptional(key).filter(i -> i != Items.AIR).orElse(null);
	}

	public static String idOf(ItemStack stack) {
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		if (data == null) return null;
		String id = data.copyTag().getStringOr("id", "");
		return id.isEmpty() ? null : NeuData.neuId(id);
	}

	private SkyItems() {}
}
