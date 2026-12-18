package br.com.crowrvo.loki;

import br.com.crowrvo.loki.chat.bridge.infra.BridgeFormatter;
import br.com.crowrvo.loki.chat.dm.domain.Conversations;
import br.com.crowrvo.loki.chat.dm.ui.DmScreen;
import br.com.crowrvo.loki.chat.dm.ui.DmToast;
import br.com.crowrvo.loki.chat.image.infra.ImageMarkers;
import br.com.crowrvo.loki.chat.tabs.infra.TabManager;
import br.com.crowrvo.loki.chat.tabs.infra.ChatLog;
import br.com.crowrvo.loki.chat.ui.ChatOverlay;
import br.com.crowrvo.loki.chronicle.infra.ChronicleTracker;
import br.com.crowrvo.loki.codex.infra.NeuRepo;
import br.com.crowrvo.loki.codex.infra.LearnedRecipes;
import br.com.crowrvo.loki.codex.infra.SkyLooks;
import br.com.crowrvo.loki.codex.ui.CodexPanel;
import br.com.crowrvo.loki.commands.ui.HypixelCommands;
import br.com.crowrvo.loki.dev.infra.DataLog;
import br.com.crowrvo.loki.dev.infra.MenuRecorder;
import br.com.crowrvo.loki.dungeon.ui.DungeonMap;
import br.com.crowrvo.loki.hall.ui.HallScreen;
import br.com.crowrvo.loki.shared.skyblock.infra.TabHints;
import br.com.crowrvo.loki.shared.skyblock.infra.Menus;
import br.com.crowrvo.loki.heart.ui.HeartScreen;
import br.com.crowrvo.loki.profiles.ui.ProfilesScreen;
import br.com.crowrvo.loki.hud.infra.HudLayouts;
import br.com.crowrvo.loki.hud.ui.HudEditorScreen;
import br.com.crowrvo.loki.hud.ui.InfoHud;
import br.com.crowrvo.loki.hud.ui.MenuBar;
import br.com.crowrvo.loki.hud.ui.StatusHud;
import br.com.crowrvo.loki.inventory.infra.Equipment;
import br.com.crowrvo.loki.inventory.ui.InventoryScreens;
import br.com.crowrvo.loki.inventory.ui.EquipmentColumn;
import br.com.crowrvo.loki.inventory.ui.QuickAccess;
import br.com.crowrvo.loki.shared.config.Category;
import br.com.crowrvo.loki.shared.config.gui.ConfigScreen;
import br.com.crowrvo.loki.lock.ui.LockOverlay;
import br.com.crowrvo.loki.loot.infra.LootWatcher;
import br.com.crowrvo.loki.loot.ui.LootCelebration;
import br.com.crowrvo.loki.loot.ui.LootToasts;
import br.com.crowrvo.loki.nameplates.ui.Nameplates;
import br.com.crowrvo.loki.combat.ui.Combat;
import br.com.crowrvo.loki.party.infra.PartyTracker;
import br.com.crowrvo.loki.slayer.infra.SlayerTracker;
import br.com.crowrvo.loki.slayer.ui.SlayerHud;
import br.com.crowrvo.loki.etherwarp.ui.EtherwarpHelper;
import br.com.crowrvo.loki.garden.ui.GardenHud;
import br.com.crowrvo.loki.fishing.ui.SeaCreatureAlert;
import br.com.crowrvo.loki.mining.ui.CommissionQuests;
import br.com.crowrvo.loki.rift.ui.RiftHud;
import br.com.crowrvo.loki.quests.ui.ChapterQuests;
import br.com.crowrvo.loki.discovery.ui.AreaCinematic;
import br.com.crowrvo.loki.quests.ui.GoalQuests;
import br.com.crowrvo.loki.sacks.ui.SackMenus;
import br.com.crowrvo.loki.storage.ui.StorageMenus;
import br.com.crowrvo.loki.calendar.ui.CalendarView;
import br.com.crowrvo.loki.pets.ui.PetsView;
import br.com.crowrvo.loki.stats.ui.StatsView;
import br.com.crowrvo.loki.travel.ui.TravelView;
import br.com.crowrvo.loki.wardrobe.ui.Wardrobes;
import br.com.crowrvo.loki.inventory.ui.RarityBackground;
import br.com.crowrvo.loki.levelup.ui.LevelUpCinematic;
import br.com.crowrvo.loki.levelup.ui.SkillXpHud;
import br.com.crowrvo.loki.shared.ui.UiSounds;
import br.com.crowrvo.loki.waypoints.infra.SoulTracker;
import br.com.crowrvo.loki.waypoints.infra.RiftTracker;
import br.com.crowrvo.loki.waypoints.ui.NpcBeacon;
import br.com.crowrvo.loki.waypoints.ui.SoulWaypoints;
import br.com.crowrvo.loki.stash.ui.StorageSearch;
import br.com.crowrvo.loki.party.ui.PartyHud;
import br.com.crowrvo.loki.packs.ui.Packs;
import br.com.crowrvo.loki.prices.ui.PriceTooltip;
import br.com.crowrvo.loki.stash.infra.StashTracker;
import br.com.crowrvo.loki.dialogue.ui.DialogueBox;
import br.com.crowrvo.loki.shop.ui.Shops;
import br.com.crowrvo.loki.stash.ui.CraftWatch;
import br.com.crowrvo.loki.stash.ui.PinHud;
import br.com.crowrvo.loki.shared.ui.Toasts;
import br.com.crowrvo.loki.viewer.ui.ViewerCommands;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.Screen;

import java.time.LocalTime;

public class LokiClient implements ClientModInitializer {
	public static final TabManager TABS = new TabManager();
	public static final Conversations DMS = new Conversations();
	public static LokiConfig CONFIG;
	public static final KeyMapping.Category KEYS = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("loki", "main"));
	private static Runnable nextTick;

	@Override
	public void onInitializeClient() {
		CONFIG = LokiConfig.load();
		Packs.register();
		HudLayouts.register();
		applyConfig();
		if (CONFIG.inventory.codex) NeuRepo.load();
		CodexPanel.register();
		InventoryScreens.register();
		Equipment.register();
		QuickAccess.register();
		EquipmentColumn.register();
		EtherwarpHelper.register();
		SkyLooks.register();
		LearnedRecipes.register();
		StashTracker.register();
		PriceTooltip.register();
		PinHud.register();
		CraftWatch.register();
		ChronicleTracker.register();
		TabHints.register(() -> CONFIG.hud.tabHints);
		ChronicleTracker.onDue(text -> Toasts.show(text, true));
		Nameplates.register();
		Combat.register();
		LockOverlay.register();
		PartyTracker.register();
		SlayerTracker.register();
		SlayerHud.register();
		GardenHud.register();
		SeaCreatureAlert.register();
		CommissionQuests.register();
		RiftHud.register();
		ChapterQuests.register();
		GoalQuests.register();
		LevelUpCinematic.register();
		AreaCinematic.register();
		SkillXpHud.register();
		UiSounds.register();
		SoulTracker.register();
		RiftTracker.register();
		SoulWaypoints.register();
		NpcBeacon.register();
		StorageSearch.register();
		PartyHud.register();
		DungeonMap.register();
		LootCelebration.register();
		LootWatcher.register();
		LootWatcher.onDrop(LootToasts::show);
		DmToast.register();
		Toasts.register();
		StatusHud.register();
		InfoHud.register();
		MenuBar.register();
		MenuRecorder.register();
		HeartScreen.register();
		Menus.register();
		HallScreen.register();
		ProfilesScreen.register();
		Wardrobes.register();
		TravelView.register();
		PetsView.register();
		CalendarView.register();
		StatsView.register();
		SackMenus.register();
		StorageMenus.register();
		Shops.register();
		DialogueBox.register();
		RarityBackground.register();
		DataLog.register();
		ChatLog.register();

		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> TABS.reload(CONFIG));

		ClientSendMessageEvents.MODIFY_CHAT.register(message -> {
			String prefix = TABS.active().sendPrefix;
			if (prefix == null || prefix.isEmpty()) return message;
			return prefix + message;
		});

		ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
			if (screen instanceof ChatScreen chat) ChatOverlay.attach(chat);
			if (screen instanceof TitleScreen && Intro.pending()) nextTick = () -> client.gui.setScreen(Intro.screen(screen));
		});

		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registry) -> {
			LokiCommands.register(dispatcher);
			HypixelCommands.register(dispatcher);
			ViewerCommands.register(dispatcher);
		});

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			Runnable action = nextTick;
			nextTick = null;
			if (action != null) action.run();
		});
	}

	public static void runCommand(String command) {
		nextTick = () -> {
			Minecraft mc = Minecraft.getInstance();
			mc.gui.setScreen(null);
			if (mc.player != null) mc.player.connection.sendCommand(command);
		};
	}

	public static void openScreen(Screen screen) {
		nextTick = () -> Minecraft.getInstance().gui.setScreen(screen);
	}

	public static void openConfig() {
		nextTick = () -> Minecraft.getInstance().gui.setScreen(new ConfigScreen(null));
	}

	public static void openHudEditor() {
		nextTick = () -> Minecraft.getInstance().gui.setScreen(new HudEditorScreen(null));
	}

	public static void openDms(String player) {
		nextTick = () -> Minecraft.getInstance().gui.setScreen(new DmScreen(DMS, player));
	}

	public static void onDm(String text) {
		var conversation = DMS.record(text, LocalTime.now());
		if (conversation == null || DMS.isOpen(conversation.name)) return;
		var last = conversation.messages.getLast();
		var dms = CONFIG.chat.dms;
		if (last.incoming() && dms.enabled && dms.notifications) DmToast.show(conversation.name, last.body());
	}

	public static void applyConfig() {
		try {
			ImageMarkers.reload(CONFIG);
		} catch (Exception e) {
			System.err.println("[loki] invalid image regex: " + e.getMessage());
		}
		BridgeFormatter.reload(CONFIG);
		TABS.reload(CONFIG);
	}
}
