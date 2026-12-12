package br.com.crowrvo.loki.viewer.domain;

import br.com.crowrvo.loki.viewer.domain.SkyLevels.Level;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public record SkyPlayer(String uuid, long fetchedAt, List<Profile> profiles) {
	public static final List<String> SKILLS = List.of("Farming", "Mining", "Combat", "Foraging", "Fishing", "Enchanting", "Alchemy",
			"Taming", "Carpentry", "Runecrafting", "Social");
	public static final List<String> CLASSES = List.of("healer", "mage", "berserk", "archer", "tank");
	public static final List<String> SLAYERS = List.of("zombie", "spider", "wolf", "enderman", "blaze", "vampire");

	public record Skill(String name, Level level) {}

	public record Slayer(String boss, Level level, long[] kills) {
		public String title() {
			return switch (boss) {
				case "zombie" -> "Revenant";
				case "spider" -> "Tarantula";
				case "wolf" -> "Sven";
				case "enderman" -> "Voidgloom";
				case "blaze" -> "Inferno";
				case "vampire" -> "Riftstalker";
				default -> boss;
			};
		}
	}

	public record Pet(String type, String tier, double exp, boolean active, String heldItem, int candy, String skin) {
		public String title() {
			StringBuilder out = new StringBuilder();
			for (String word : type.toLowerCase(Locale.ROOT).split("_")) {
				if (word.isEmpty()) continue;
				if (!out.isEmpty()) out.append(' ');
				out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
			}
			return out.toString();
		}
	}

	public record Floor(int tier, int completions, int played, int bestScore, long fastestSPlus) {}

	public record Dungeons(int secrets, List<Floor> normal, List<Floor> master) {
		public int completions(boolean masterMode) {
			int n = 0;
			for (Floor f : masterMode ? master : normal) n += f.completions();
			return n;
		}
	}

	public record Accessories(int magicalPower, String power, int powers) {}

	public record Heart(Map<String, Long> powders, Map<String, Integer> mining, Map<String, Integer> foraging, String miningAbility, String foragingAbility, int miningTier) {}

	public record Bag(String name, String data) {}

	public record Stat(String label, double value, String text) {}

	public record Profile(String id, String name, String mode, boolean selected, int members, Double bank, double purse,
						  long firstJoin, double skyblockLevel, int fairySouls, List<Skill> skills, Level catacombs,
						  Map<String, Level> classes, String selectedClass, List<Slayer> slayers, Pet pet,
						  String armor, String equipment, List<Pet> pets, Dungeons dungeons, Accessories accessories, Heart heart,
						  List<Bag> bags, Map<String, Long> sacks, List<Stat> misc,
						  Map<String, Long> collection, List<String> collectionTiers, List<String> minions, Map<String, Long> bestiary) {
		public boolean inventoryApi() {
			return !bags.isEmpty();
		}

		public boolean skillsApi() {
			return !skills.isEmpty();
		}

		public double skillAverage() {
			double total = 0;
			int n = 0;
			for (Skill s : skills) {
				if (s.name().equals("Runecrafting") || s.name().equals("Social")) continue;
				total += s.level().level();
				n++;
			}
			return n == 0 ? 0 : total / n;
		}

		public List<Stat> summary(long now) {
			List<Stat> out = new ArrayList<>();
			out.add(new Stat("SkyBlock Level", skyblockLevel, String.valueOf((int) skyblockLevel)));
			if (skillsApi()) out.add(new Stat("Skill Average", skillAverage(), String.format(Locale.ROOT, "%.2f", skillAverage())));
			out.add(new Stat("Catacombs", catacombs.exact(), String.format(Locale.ROOT, "%.1f", catacombs.exact())));
			out.add(new Stat("Secrets", dungeons.secrets(), String.format(Locale.ROOT, "%,d", dungeons.secrets())));
			double slayerXp = 0;
			for (Slayer s : slayers) slayerXp += s.level().xp();
			out.add(new Stat("Slayer XP", slayerXp, String.format(Locale.ROOT, "%,d", (long) slayerXp)));
			out.add(new Stat("Magical Power", accessories.magicalPower(), String.valueOf(accessories.magicalPower())));
			out.add(new Stat("Pets", pets.size(), String.valueOf(pets.size())));
			out.add(new Stat("Fairy Souls", fairySouls, String.valueOf(fairySouls)));
			out.add(new Stat("Purse", purse, String.format(Locale.ROOT, "%,d", (long) purse)));
			if (bank != null) out.add(new Stat("Bank", bank, String.format(Locale.ROOT, "%,d", bank.longValue())));
			if (firstJoin > 0) out.add(new Stat("Age (years)", ageYears(now), String.format(Locale.ROOT, "%.1f", ageYears(now))));
			return out;
		}

		public double ageYears(long now) {
			return firstJoin <= 0 ? 0 : (now - firstJoin) / (365.25 * 24 * 3600 * 1000);
		}
	}

	public Profile selected() {
		for (Profile p : profiles) if (p.selected()) return p;
		return profiles.isEmpty() ? null : profiles.getFirst();
	}

	public static SkyPlayer parse(JsonObject json) {
		List<Profile> profiles = new ArrayList<>();
		for (JsonElement e : array(json, "profiles")) {
			if (e.isJsonObject()) profiles.add(profile(e.getAsJsonObject()));
		}
		return new SkyPlayer(string(json, "uuid", ""), (long) number(json, "fetchedAt"), List.copyOf(profiles));
	}

	private static Profile profile(JsonObject p) {
		JsonObject m = object(p, "member");
		JsonObject experience = object(object(m, "player_data"), "experience");
		List<Skill> skills = new ArrayList<>();
		if (!experience.isEmpty()) {
			for (String name : SKILLS) {
				double xp = number(experience, "SKILL_" + name.toUpperCase(Locale.ROOT));
				skills.add(new Skill(name, SkyLevels.skill(name, xp)));
			}
		}
		JsonObject dungeons = object(m, "dungeons");
		JsonObject classData = object(dungeons, "player_classes");
		Map<String, Level> classes = new LinkedHashMap<>();
		for (String c : CLASSES) classes.put(c, SkyLevels.catacombs(number(object(classData, c), "experience")));
		JsonObject bosses = object(object(m, "slayer"), "slayer_bosses");
		List<Slayer> slayers = new ArrayList<>();
		for (String boss : SLAYERS) {
			JsonObject b = object(bosses, boss);
			long[] kills = new long[5];
			for (int t = 0; t < 5; t++) kills[t] = (long) number(b, "boss_kills_tier_" + t);
			slayers.add(new Slayer(boss, SkyLevels.slayer(boss, number(b, "xp")), kills));
		}
		JsonObject inventory = object(m, "inventory");
		return new Profile(
				string(p, "id", ""),
				string(p, "name", "?"),
				string(p, "mode", "normal"),
				p.has("selected") && p.get("selected").getAsBoolean(),
				array(p, "members").size(),
				bank(p, object(m, "profile")),
				number(object(m, "currencies"), "coin_purse"),
				(long) number(object(m, "profile"), "first_join"),
				number(object(m, "leveling"), "experience") / 100,
				(int) number(object(m, "fairy_soul"), "total_collected"),
				List.copyOf(skills),
				SkyLevels.catacombs(number(object(object(dungeons, "dungeon_types"), "catacombs"), "experience")),
				classes,
				string(dungeons, "selected_dungeon_class", ""),
				List.copyOf(slayers),
				pets(object(m, "pets_data")).stream().filter(Pet::active).findFirst().orElse(null),
				string(object(inventory, "inv_armor"), "data", null),
				string(object(inventory, "equipment_contents"), "data", null),
				pets(object(m, "pets_data")),
				dungeons(dungeons),
				accessories(object(m, "accessory_bag_storage")),
				heart(m),
				bags(inventory),
				sacks(object(inventory, "sacks_counts")),
				misc(m),
				sacks(object(m, "collection")),
				strings(array(object(m, "player_data"), "unlocked_coll_tiers")),
				strings(array(object(m, "player_data"), "crafted_generators")),
				counts(object(object(m, "bestiary"), "kills")));
	}

	private static Double bank(JsonObject p, JsonObject profile) {
		boolean coop = p.has("bank") && !p.get("bank").isJsonNull(), personal = profile.has("bank_account");
		if (!coop && !personal) return null;
		return (coop ? p.get("bank").getAsDouble() : 0) + number(profile, "bank_account");
	}

	private static List<Pet> pets(JsonObject petsData) {
		List<Pet> out = new ArrayList<>();
		for (JsonElement e : array(petsData, "pets")) {
			if (!e.isJsonObject()) continue;
			JsonObject pet = e.getAsJsonObject();
			out.add(new Pet(string(pet, "type", "?"), string(pet, "tier", "COMMON"), number(pet, "exp"),
					pet.has("active") && pet.get("active").getAsBoolean(), string(pet, "heldItem", null),
					(int) number(pet, "candyUsed"), string(pet, "skin", null)));
		}
		return List.copyOf(out);
	}

	private static Dungeons dungeons(JsonObject d) {
		JsonObject types = object(d, "dungeon_types");
		return new Dungeons((int) number(d, "secrets"), floors(object(types, "catacombs"), 0), floors(object(types, "master_catacombs"), 1));
	}

	private static List<Floor> floors(JsonObject t, int first) {
		List<Floor> out = new ArrayList<>();
		JsonObject done = object(t, "tier_completions"), played = object(t, "times_played"), score = object(t, "best_score"), fast = object(t, "fastest_time_s_plus");
		for (int tier = first; tier <= 7; tier++) {
			String k = String.valueOf(tier);
			if (!done.has(k) && !played.has(k)) continue;
			out.add(new Floor(tier, (int) number(done, k), (int) number(played, k), (int) number(score, k), (long) number(fast, k)));
		}
		return List.copyOf(out);
	}

	private static Accessories accessories(JsonObject a) {
		return new Accessories((int) number(a, "highest_magical_power"), string(a, "selected_power", null), array(a, "unlocked_powers").size());
	}

	private static final List<String> POWDERS = List.of("mithril", "gemstone", "glacite");

	private static Heart heart(JsonObject m) {
		JsonObject tree = object(m, "skill_tree"), nodes = object(tree, "nodes"), slots = object(tree, "selected_skill_tree_slot");
		Map<String, Long> powders = new LinkedHashMap<>();
		JsonObject mining = object(m, "mining_core");
		for (String p : POWDERS) {
			if (!mining.has("powder_" + p)) continue;
			powders.put(Character.toUpperCase(p.charAt(0)) + p.substring(1) + " Powder", (long) number(mining, "powder_" + p));
		}
		JsonObject whispers = object(object(m, "foraging_core"), "whispers");
		for (String w : List.of("forest", "desert")) {
			if (whispers.has(w)) powders.put(Character.toUpperCase(w.charAt(0)) + w.substring(1) + " Whispers", (long) number(object(whispers, w), "total"));
		}
		JsonObject ability = object(tree, "selected_ability");
		return new Heart(powders, levels(object(nodes, slot("mining", slots))), levels(object(nodes, slot("foraging", slots))),
				string(ability, slot("mining", slots), null), string(ability, slot("foraging", slots), null),
				SkyLevels.hotm(number(object(tree, "experience"), "mining")));
	}

	private static String slot(String tree, JsonObject slots) {
		int n = (int) number(slots, tree);
		return n <= 1 ? tree : tree + "_" + n;
	}

	private static Map<String, Integer> levels(JsonObject nodes) {
		Map<String, Integer> out = new LinkedHashMap<>();
		for (var e : nodes.entrySet()) {
			if (e.getKey().startsWith("toggle_") || !e.getValue().isJsonPrimitive() || !e.getValue().getAsJsonPrimitive().isNumber()) continue;
			out.put(e.getKey(), e.getValue().getAsInt());
		}
		return out;
	}

	private static List<Bag> bags(JsonObject inv) {
		List<Bag> out = new ArrayList<>();
		add(out, "Inventory", object(inv, "inv_contents"));
		add(out, "Ender Chest", object(inv, "ender_chest_contents"));
		add(out, "Wardrobe", object(inv, "wardrobe_contents"));
		JsonObject backpacks = object(inv, "backpack_contents");
		for (int i = 0; i < 18; i++) add(out, "Backpack " + (i + 1), object(backpacks, String.valueOf(i)));
		add(out, "Personal Vault", object(inv, "personal_vault_contents"));
		JsonObject bags = object(inv, "bag_contents");
		add(out, "Accessory Bag", object(bags, "talisman_bag"));
		add(out, "Quiver", object(bags, "quiver"));
		add(out, "Potion Bag", object(bags, "potion_bag"));
		return List.copyOf(out);
	}

	private static void add(List<Bag> out, String name, JsonObject o) {
		String data = string(o, "data", null);
		if (data != null && !data.isEmpty()) out.add(new Bag(name, data));
	}

	private static Map<String, Long> sacks(JsonObject counts) {
		Map<String, Long> out = new LinkedHashMap<>();
		for (var e : counts.entrySet()) {
			long n = e.getValue().isJsonPrimitive() ? e.getValue().getAsLong() : 0;
			if (n > 0) out.put(e.getKey(), n);
		}
		return out;
	}

	private static List<Stat> misc(JsonObject m) {
		List<Stat> out = new ArrayList<>();
		JsonObject data = object(m, "player_data");
		JsonArray tiers = array(data, "unlocked_coll_tiers");
		if (!tiers.isEmpty()) out.add(stat("Collection tiers", tiers.size()));
		JsonArray minions = array(data, "crafted_generators");
		if (!minions.isEmpty()) {
			java.util.Set<String> unique = new java.util.HashSet<>();
			for (JsonElement e : minions) unique.add(e.getAsString());
			out.add(stat("Minion crafts", unique.size()));
		}
		JsonObject nether = object(m, "nether_island_player_data"), kuudra = object(nether, "kuudra_completed_tiers");
		long runs = 0;
		for (String t : List.of("none", "hot", "burning", "fiery", "infernal")) runs += (long) number(kuudra, t);
		if (runs > 0) out.add(stat("Kuudra runs", runs));
		String faction = string(nether, "selected_faction", null);
		if (faction != null) out.add(new Stat("Faction", number(nether, faction + "_reputation"),
				Character.toUpperCase(faction.charAt(0)) + faction.substring(1) + " " + String.format(Locale.ROOT, "%,d", (long) number(nether, faction + "_reputation"))));
		JsonObject rift = object(m, "rift");
		int souls = array(object(rift, "enigma"), "found_souls").size();
		if (souls > 0) out.add(stat("Enigma souls", souls));
		int cats = array(object(rift, "dead_cats"), "found_cats").size();
		if (cats > 0) out.add(stat("Montezuma cats", cats));
		int charms = array(object(rift, "gallery"), "secured_trophies").size();
		if (charms > 0) out.add(stat("Timecharms", charms));
		double burgers = number(object(rift, "castle"), "grubber_stacks");
		if (burgers > 0) out.add(stat("McGrubber burgers", burgers));
		double trophies = number(object(m, "trophy_fish"), "total_caught");
		if (trophies > 0) out.add(stat("Trophy fish", trophies));
		double copper = number(object(m, "garden_player_data"), "copper");
		if (copper > 0) out.add(stat("Copper", copper));
		JsonObject currencies = object(m, "currencies");
		if (number(currencies, "motes_purse") > 0) out.add(stat("Motes", number(currencies, "motes_purse")));
		for (var e : object(currencies, "essence").entrySet()) {
			double n = number(e.getValue().getAsJsonObject(), "current");
			if (n > 0) out.add(stat(Character.toUpperCase(e.getKey().charAt(0)) + e.getKey().substring(1).toLowerCase(Locale.ROOT) + " essence", n));
		}
		return List.copyOf(out);
	}

	private static Stat stat(String label, double value) {
		return new Stat(label, value, String.format(Locale.ROOT, "%,d", (long) value));
	}


	private static JsonObject object(JsonObject o, String key) {
		JsonElement e = o == null ? null : o.get(key);
		return e != null && e.isJsonObject() ? e.getAsJsonObject() : new JsonObject();
	}

	private static Map<String, Long> counts(JsonObject o) {
		Map<String, Long> out = new LinkedHashMap<>();
		for (var e : o.entrySet())
			if (e.getValue().isJsonPrimitive() && e.getValue().getAsJsonPrimitive().isNumber() && e.getValue().getAsLong() > 0) out.put(e.getKey(), e.getValue().getAsLong());
		return out;
	}

	private static List<String> strings(JsonArray a) {
		List<String> out = new ArrayList<>();
		for (JsonElement e : a) if (e.isJsonPrimitive()) out.add(e.getAsString());
		return List.copyOf(out);
	}

	private static JsonArray array(JsonObject o, String key) {
		JsonElement e = o.get(key);
		return e != null && e.isJsonArray() ? e.getAsJsonArray() : new JsonArray();
	}

	private static double number(JsonObject o, String key) {
		JsonElement e = o.get(key);
		return e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isNumber() ? e.getAsDouble() : 0;
	}

	private static String string(JsonObject o, String key, String fallback) {
		JsonElement e = o.get(key);
		return e != null && e.isJsonPrimitive() ? e.getAsString() : fallback;
	}
}
