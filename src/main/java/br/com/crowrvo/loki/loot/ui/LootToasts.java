package br.com.crowrvo.loki.loot.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.chronicle.domain.Journal;
import br.com.crowrvo.loki.chronicle.infra.JournalLog;
import br.com.crowrvo.loki.codex.infra.NeuRepo;
import br.com.crowrvo.loki.codex.infra.SkyItems;
import br.com.crowrvo.loki.loot.LootConfig;
import br.com.crowrvo.loki.loot.domain.LootDrops.Drop;
import br.com.crowrvo.loki.loot.domain.LootDrops.Kind;
import br.com.crowrvo.loki.loot.domain.LootDrops.Tier;
import br.com.crowrvo.loki.loot.domain.LootDrops;
import br.com.crowrvo.loki.prices.domain.Prices;
import br.com.crowrvo.loki.prices.infra.PriceRepo;
import br.com.crowrvo.loki.shared.ui.Toasts;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

import java.util.HashSet;

import br.com.crowrvo.loki.chronicle.domain.Journal;
import br.com.crowrvo.loki.chronicle.infra.JournalLog;

public final class LootToasts {
	public static void show(Drop drop) {
		show(drop, false);
	}

	public static void show(Drop drop, boolean force) {
		LootConfig c = LokiClient.CONFIG.loot;
		if (!force && (drop.kind() == Kind.PEST && !c.pests || drop.kind() == Kind.CATCH && !c.catches)) return;
		String id = NeuRepo.CODEX.idByName(drop.name());
		ItemStack icon = id == null ? ItemStack.EMPTY : SkyItems.stack(id);
		if (drop.finder() != null && !force && !mine(drop.finder())) {
			if (c.othersDyes) Toasts.show("§6" + drop.finder() + " §7found §" + drop.color() + drop.name(), icon, Toasts.Sound.NONE);
			return;
		}
		Prices.Quote quote = id == null ? null : PriceRepo.quote(id);
		double value = quote == null ? 0 : quote.value() * drop.count();
		Tier tier = LootDrops.tier(drop, id, value, new HashSet<>(c.lifetime), c.lifetimeM * 1e6, c.fanfareK * 1e3);
		if (!force && tier == Tier.TOAST && value > 0 && value < c.minValueK * 1000.0) return;
		StringBuilder item = new StringBuilder();
		if (drop.count() > 1) item.append("§7").append(drop.count()).append("x ");
		item.append('§').append(drop.color()).append(drop.name());
		if (value > 0) item.append(" §8· §6").append(Prices.coins(value));
		if (drop.magicFind() > 0) item.append(" §b+").append(drop.magicFind()).append("% ✯");
		if (!force && tier.ordinal() >= Tier.NOTABLE.ordinal()) JournalLog.record(Journal.Kind.LOOT, item.toString());
		if (c.celebrations && tier.ordinal() >= Tier.CRAZY.ordinal()) {
			boolean dye = drop.kind() == Kind.DYE || id != null && id.startsWith("DYE_");
			String title = tier == Tier.LIFETIME ? "DROP OF A LIFETIME" : drop.header().replace("!", "");
			LootCelebration.show(tier, title, item.toString(), icon, accent(drop.kind(), drop.color()), dye, c.sound);
			return;
		}
		String text = headerColor(drop.kind()) + "§l" + drop.header() + " §r" + item;
		Toasts.Sound sound = !c.sound ? Toasts.Sound.NONE : tier == Tier.TOAST ? Toasts.Sound.BELL : Toasts.Sound.CHIME;
		Toasts.show(text, icon, tier.ordinal() >= Tier.CRAZY.ordinal() && c.sound ? Toasts.Sound.FANFARE : sound);
	}

	private static boolean mine(String finder) {
		var player = Minecraft.getInstance().player;
		return player != null && player.getGameProfile().name().equalsIgnoreCase(finder);
	}

	private static int accent(Kind kind, char rarity) {
		return switch (kind) {
			case PRAY, INSANE -> 0xE0503C;
			case CRAZY_RARE, PET -> 0xD86CE0;
			case VERY_RARE -> 0x6C8CE8;
			case DYE -> switch (rarity) {
				case '5', 'd' -> 0xD86CE0;
				case '6' -> 0xFFAA00;
				case 'c', '4' -> 0xE0503C;
				default -> 0x55FFFF;
			};
			default -> 0xE8B04C;
		};
	}

	private static String headerColor(Kind kind) {
		return switch (kind) {
			case PRAY, INSANE -> "§c";
			case CRAZY_RARE, PET, DYE -> "§d";
			case VERY_RARE -> "§9";
			case PEST -> "§2";
			case CATCH, RARE -> "§6";
		};
	}

	private LootToasts() {}
}
