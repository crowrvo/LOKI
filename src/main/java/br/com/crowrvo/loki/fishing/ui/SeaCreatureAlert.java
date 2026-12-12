package br.com.crowrvo.loki.fishing.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.chronicle.domain.Journal;
import br.com.crowrvo.loki.chronicle.infra.JournalLog;
import br.com.crowrvo.loki.fishing.FishingConfig;
import br.com.crowrvo.loki.fishing.domain.SeaCreatures.Creature;
import br.com.crowrvo.loki.fishing.domain.SeaCreatures.Rarity;
import br.com.crowrvo.loki.fishing.domain.SeaCreatures;
import br.com.crowrvo.loki.loot.domain.LootDrops.Tier;
import br.com.crowrvo.loki.loot.ui.LootCelebration;
import br.com.crowrvo.loki.shared.text.RawText;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.world.item.ItemStack;

import br.com.crowrvo.loki.chronicle.domain.Journal;
import br.com.crowrvo.loki.chronicle.infra.JournalLog;

public final class SeaCreatureAlert {
	private static final SeaCreatures CREATURES = new SeaCreatures();

	public static void register() {
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			if (!overlay) read(RawText.toLegacy(message), true);
		});
	}

	public static void read(String legacy) {
		read(legacy, false);
	}

	private static void read(String legacy, boolean real) {
		FishingConfig c = LokiClient.CONFIG.fishing;
		if (!c.rareAlert) return;
		Creature creature = CREATURES.read(legacy, System.currentTimeMillis());
		if (creature != null && real) JournalLog.record(Journal.Kind.SEA_CREATURE, (creature.rarity() == Rarity.MYTHIC ? "§d" : "§6") + creature.name() + (creature.doubleHook() ? " §bx2" : ""));
		if (creature == null || c.mythicOnly && creature.rarity() != Rarity.MYTHIC) return;
		boolean mythic = creature.rarity() == Rarity.MYTHIC;
		String title = (creature.doubleHook() ? "DOUBLE " : "") + (mythic ? "MYTHIC" : "LEGENDARY") + " CATCH";
		String subtitle = (mythic ? "§d" : "§6") + creature.name() + (creature.doubleHook() ? " §bx2" : "");
		LootCelebration.show(mythic ? Tier.INSANE : Tier.CRAZY, title, subtitle, ItemStack.EMPTY, mythic ? 0xD86CE0 : 0xE8B04C, false,
				LokiClient.CONFIG.loot.sound);
	}

	private SeaCreatureAlert() {}
}
