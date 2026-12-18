package br.com.crowrvo.loki;

import br.com.crowrvo.loki.chat.ChatConfig;
import br.com.crowrvo.loki.chat.bridge.BridgeConfig;
import br.com.crowrvo.loki.dev.DevConfig;
import br.com.crowrvo.loki.hud.HudConfig;
import br.com.crowrvo.loki.inventory.InventoryConfig;
import br.com.crowrvo.loki.lock.LockConfig;
import br.com.crowrvo.loki.etherwarp.EtherwarpConfig;
import br.com.crowrvo.loki.garden.GardenConfig;
import br.com.crowrvo.loki.fishing.FishingConfig;
import br.com.crowrvo.loki.dungeon.DungeonConfig;
import br.com.crowrvo.loki.discovery.DiscoveryConfig;
import br.com.crowrvo.loki.levelup.LevelUpConfig;
import br.com.crowrvo.loki.loot.LootConfig;
import br.com.crowrvo.loki.shared.ui.SoundsConfig;
import br.com.crowrvo.loki.waypoints.WaypointsConfig;
import br.com.crowrvo.loki.mining.MiningConfig;
import br.com.crowrvo.loki.rift.RiftConfig;
import br.com.crowrvo.loki.quests.QuestsConfig;
import br.com.crowrvo.loki.slayer.SlayerConfig;
import br.com.crowrvo.loki.party.PartyConfig;
import br.com.crowrvo.loki.nameplates.NameplatesConfig;
import br.com.crowrvo.loki.packs.PacksConfig;
import br.com.crowrvo.loki.prices.PricesConfig;
import br.com.crowrvo.loki.combat.CombatConfig;
import br.com.crowrvo.loki.shared.config.Category;
import br.com.crowrvo.loki.shared.config.Option;
import br.com.crowrvo.loki.shared.skyblock.MenusConfig;
import br.com.crowrvo.loki.shared.ui.PerformanceConfig;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

public class LokiConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	@Category(name = "Performance", group = "General", desc = "How much LOKI animates: pick a preset or mix your own.")
	public PerformanceConfig performance = new PerformanceConfig();

	@Category(name = "Chat", group = "Interface", desc = "Everything in the chat; each feature can be turned off.")
	public ChatConfig chat = new ChatConfig();

	@Category(name = "HUD", group = "Interface", desc = "Status bars; each one can be turned off.")
	public HudConfig hud = new HudConfig();

	@Category(name = "Inventory", group = "Interface", desc = "The inventory and the Codex recipe browser.")
	public InventoryConfig inventory = new InventoryConfig();

	@Category(name = "Nameplates", group = "Interface", desc = "Plaques with level, name and health above SkyBlock mobs.")
	public NameplatesConfig nameplates = new NameplatesConfig();

	@Category(name = "Combat", group = "Interface", desc = "Target frame and damage numbers.")
	public CombatConfig combat = new CombatConfig();

	@Category(name = "Party", group = "Interface", desc = "MMO party frame.")
	public PartyConfig party = new PartyConfig();

	@Category(name = "Dungeons", group = "Islands", desc = "A clean screen inside dungeons and the dungeon map.")
	public DungeonConfig dungeon = new DungeonConfig();

	@Category(name = "Etherwarp", group = "Tools", desc = "Where an etherwarp will land, and a note when it does.")
	public EtherwarpConfig etherwarp = new EtherwarpConfig();

	@Category(name = "Item lock", group = "Tools", desc = "Lock items against dropping, selling and salvaging.")
	public LockConfig lock = new LockConfig();

	@Category(name = "Slayer", group = "Islands", desc = "Slayer quest tracker.")
	public SlayerConfig slayer = new SlayerConfig();

	@Category(name = "Garden", group = "Islands", desc = "Pests, visitors and Jacob's Contest.")
	public GardenConfig garden = new GardenConfig();

	@Category(name = "Fishing", group = "Islands", desc = "Rare sea creature alerts.")
	public FishingConfig fishing = new FishingConfig();

	@Category(name = "Mining", group = "Islands", desc = "Commissions in the Quests tracker.")
	public MiningConfig mining = new MiningConfig();

	@Category(name = "Rift", group = "Islands", desc = "Motes per hour, timecharms, effigies and the Rift Guide.")
	public RiftConfig rift = new RiftConfig();

	@Category(name = "Quests", group = "Progress", desc = "Island chapters and other objectives in the Quests tracker.")
	public QuestsConfig quests = new QuestsConfig();

	@Category(name = "Waypoints", group = "Progress", desc = "Fairy souls and other markers in the world.")
	public WaypointsConfig waypoints = new WaypointsConfig();

	@Category(name = "Level Up", group = "Progress", desc = "Skill and collection level ups.")
	public LevelUpConfig levelUp = new LevelUpConfig();

	@Category(name = "Discovery", group = "Progress", desc = "New areas you discover.")
	public DiscoveryConfig discovery = new DiscoveryConfig();

	@Category(name = "Sounds", group = "General", desc = "Interface sounds and the volume of everything LOKI plays.")
	public SoundsConfig sounds = new SoundsConfig();

	@Category(name = "Loot", group = "Progress", desc = "Pop-ups for rare drops and catches.")
	public LootConfig loot = new LootConfig();

	@Category(name = "Prices", group = "General", desc = "Bazaar and Auction House prices for every SkyBlock item.")
	public PricesConfig prices = new PricesConfig();

	@Category(name = "Packs", group = "General", desc = "Texture packs made for Catharsis, such as FurfSky Reborn.")
	public PacksConfig packs = new PacksConfig();

	@Category(name = "Menus", group = "Interface", desc = "Redesigned SkyBlock menus; each can be turned off.")
	public MenusConfig menus = new MenusConfig();

	@Category(name = "Discord Bridge", group = "Tools", desc = "Guild bridge bots and the images they relay.")
	public BridgeConfig bridge = new BridgeConfig();

	@Category(name = "Developer", group = "Tools", desc = "Tools for building LOKI itself.")
	public DevConfig dev = new DevConfig();

	public static LokiConfig load() {
		Path file = file();
		try {
			if (Files.exists(file)) {
				JsonObject json = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
				LokiConfig cfg = GSON.fromJson(migrate(json), LokiConfig.class);
				if (cfg != null) return cfg;
			}
		} catch (Exception e) {
			System.err.println("[loki] invalid config, using defaults: " + e);
		}
		LokiConfig cfg = new LokiConfig();
		cfg.save();
		return cfg;
	}

	private static final com.google.gson.JsonElement OLD_QUICK_BUTTONS = com.google.gson.JsonParser.parseString("""
			[{"button":"STORAGE","side":"BELOW"},{"button":"SACKS","side":"BELOW"},{"button":"FAST_TRAVEL","side":"BELOW"},
			{"button":"AUCTION_HOUSE","side":"BELOW"},{"button":"BAZAAR","side":"BELOW"},{"button":"PETS","side":"BELOW"},
			{"button":"LOADOUTS","side":"BELOW"},{"button":"ACCESSORY_BAG","side":"BELOW"},{"button":"TRADES","side":"ABOVE"},
			{"button":"CRAFTING","side":"ABOVE"}]""");

	static JsonObject migrate(JsonObject json) {
		JsonObject chat = json.has("chat") ? json.getAsJsonObject("chat") : new JsonObject();
		json.add("chat", chat);
		if (json.has("tabs") && !chat.has("tabs")) chat.add("tabs", json.remove("tabs"));
		if (chat.has("profileCommand")) {
			JsonObject menu = chat.has("menu") ? chat.getAsJsonObject("menu") : new JsonObject();
			if (!menu.has("profileCommand")) menu.add("profileCommand", chat.get("profileCommand"));
			chat.remove("profileCommand");
			chat.add("menu", menu);
		}
		JsonObject menus = json.has("menus") ? json.getAsJsonObject("menus") : null;
		if (menus != null && menus.has("skin") && menus.get("skin").getAsString().equals("NORSE")) menus.remove("skin");
		if (menus != null && menus.has("skyblockMenu") && menus.get("skyblockMenu").isJsonPrimitive() && menus.getAsJsonPrimitive("skyblockMenu").isString())
			menus.addProperty("skyblockMenu", !menus.get("skyblockMenu").getAsString().equals("OFF"));
		JsonObject images = json.has("bridge") && json.getAsJsonObject("bridge").has("images") ? json.getAsJsonObject("bridge").getAsJsonObject("images") : null;
		if (images != null && images.has("urlTemplate") && images.get("urlTemplate").getAsString().equals("https://{sub}.uguu.se/{file}.png")) images.remove("urlTemplate");
		JsonObject inventory = json.has("inventory") ? json.getAsJsonObject("inventory") : null;
		if (inventory != null && OLD_QUICK_BUTTONS.equals(inventory.get("quickButtons"))) inventory.remove("quickButtons");
		return json;
	}

	public String export() {
		return GSON.toJson(this);
	}

	public boolean importFrom(String text) {
		LokiConfig in;
		java.util.Set<String> present;
		try {
			JsonObject json = JsonParser.parseString(text).getAsJsonObject();
			present = new java.util.HashSet<>(json.keySet());
			if (categories().stream().noneMatch(f -> present.contains(f.getName()))) return false;
			in = GSON.fromJson(migrate(json), LokiConfig.class);
		} catch (RuntimeException e) {
			return false;
		}
		if (in == null) return false;
		for (Field f : categories()) {
			try {
				if (present.contains(f.getName()) && f.get(in) != null) copy(f.get(in), f.get(this), false);
			} catch (IllegalAccessException e) {
				throw new IllegalStateException(e);
			}
		}
		return true;
	}

	public void reset(Field category) {
		try {
			copy(category.get(new LokiConfig()), category.get(this), true);
		} catch (IllegalAccessException e) {
			throw new IllegalStateException(e);
		}
	}

	public static List<Field> categories() {
		List<Field> out = new ArrayList<>();
		for (Field f : LokiConfig.class.getFields()) if (f.isAnnotationPresent(Category.class)) out.add(f);
		return out;
	}

	private static void copy(Object from, Object to, boolean optionsOnly) throws IllegalAccessException {
		for (Field f : from.getClass().getFields()) {
			int m = f.getModifiers();
			if (Modifier.isStatic(m) || Modifier.isFinal(m) || optionsOnly && !f.isAnnotationPresent(Option.class)) continue;
			f.set(to, f.get(from));
		}
	}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("loki/config.json");
	}

	public void save() {
		Path file = file();
		try {
			Files.createDirectories(file.getParent());
			Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
			Files.writeString(tmp, GSON.toJson(this), StandardCharsets.UTF_8);
			Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (IOException e) {
			System.err.println("[loki] failed to save config: " + e);
		}
	}
}
