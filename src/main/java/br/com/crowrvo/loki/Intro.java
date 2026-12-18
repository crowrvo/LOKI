package br.com.crowrvo.loki;

import br.com.crowrvo.loki.shared.skyblock.MenusConfig.Skin;
import br.com.crowrvo.loki.shared.ui.IntroScreen;
import br.com.crowrvo.loki.shared.ui.IntroScreen.Choice;
import br.com.crowrvo.loki.shared.ui.IntroScreen.Question;
import br.com.crowrvo.loki.shared.ui.PerformanceConfig.Preset;
import net.minecraft.client.gui.screens.Screen;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

final class Intro {
	static boolean pending() {
		return !LokiClient.CONFIG.performance.introduced;
	}

	static Screen screen(Screen parent) {
		return new IntroScreen(parent, questions(), () -> {
			LokiClient.CONFIG.performance.chosen = true;
			LokiClient.CONFIG.performance.introduced = true;
			LokiClient.CONFIG.save();
		});
	}

	private static List<Question> questions() {
		LokiConfig c = LokiClient.CONFIG;
		return List.of(
				new Question("How should LOKI move?", "Change it any time in Config > Performance.", List.of(
						preset(Preset.QUALITY, "Quality", "Every flame, rune and ripple alive: liquid bars, live hearth fire, fireflies and stars."),
						preset(Preset.BALANCED, "Balanced", "The HUD you always see stands still; menus keep their fire and life. Recommended."),
						preset(Preset.LIGHT, "Light", "Everything still: the same look with no animation, for weaker machines."))),
				new Question("Which look?", "Config > Menus > Skin.", List.of(
						skin(Skin.SAGA, "Saga", "Dark bands with old-gold lines, gems and rune-carved titles. LOKI's own look."),
						skin(Skin.PLAIN, "Plain", "Every feature, drawn as flat boxes with the Minecraft font."),
						skin(Skin.VANILLA, "Vanilla", "Like Plain, with Minecraft's own buttons, slots, hotbar and tooltips."))),
				yesNo("The SkyBlock Menu star", "Config > HUD > Hide Menu Slot.",
						"Hide it", "8 slots on SkyBlock, centered. Escape (or the menu key) opens the SkyBlock Menu instead.",
						"Keep 9 slots", "The hotbar stays as the game draws it, star included.",
						() -> c.hud.hideMenuSlot, v -> c.hud.hideMenuSlot = v),
				yesNo("What should Escape do?", "Config > Menus > Escape Opens SkyBlock Menu.",
						"SkyBlock Menu", "On SkyBlock, Escape sends /sbmenu; the game's options sit at its bottom. Shift+Esc pauses.",
						"Pause menu", "Escape pauses the game as usual.",
						() -> c.menus.escapeMenu, v -> c.menus.escapeMenu = v),
				yesNo("The sidebar", "Config > HUD > Hide Sidebar.",
						"Hide it", "Its lines move to the character frame and the quest tracker.",
						"Keep it", "The scoreboard stays on the right, as the server sends it.",
						() -> c.hud.hideSidebar, v -> c.hud.hideSidebar = v),
				yesNo("The inventory", "Config > Inventory > Trim inventory.",
						"Trim it", "No off-hand slot, recipe book or potion effects: room for the Chronicle, the Codex and your equipment.",
						"Keep it vanilla", "The inventory exactly as Minecraft draws it.",
						() -> c.inventory.redesign, v -> c.inventory.redesign = v),
				yesNo("NPC conversations", "Config > HUD > NPC Dialogue.",
						"Dialogue box", "NPC lines become an RPG box; while it asks, number keys pick the answer instead of the slot.",
						"Chat only", "NPC lines stay in the chat, number keys always switch slots.",
						() -> c.hud.npcDialogue, v -> c.hud.npcDialogue = v));
	}

	private static Choice preset(Preset p, String name, String desc) {
		var perf = LokiClient.CONFIG.performance;
		return new Choice(name, desc, () -> perf.preset == p, () -> perf.apply(p));
	}

	private static Choice skin(Skin s, String name, String desc) {
		var menus = LokiClient.CONFIG.menus;
		return new Choice(name, desc, () -> menus.skin == s, () -> menus.skin = s);
	}

	private static Question yesNo(String title, String hint, String on, String onDesc, String off, String offDesc,
			Supplier<Boolean> get, Consumer<Boolean> set) {
		return new Question(title, hint, List.of(
				new Choice(on, onDesc, get::get, () -> set.accept(true)),
				new Choice(off, offDesc, () -> !get.get(), () -> set.accept(false))));
	}

	private Intro() {}
}
