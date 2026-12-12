package br.com.crowrvo.loki.prices.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.prices.PricesConfig;
import br.com.crowrvo.loki.prices.domain.Prices;
import br.com.crowrvo.loki.prices.infra.PriceRepo;
import br.com.crowrvo.loki.shared.text.RawText;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;

public final class PriceTooltip {
	public static void register() {
		ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
			PricesConfig c = LokiClient.CONFIG.prices;
			if (!c.tooltip) return;
			Prices.Quote q = PriceRepo.quote(stack);
			if (q == null) return;
			int n = c.stackTotal ? stack.getCount() : 1;
			String line = q.source() == Prices.Source.BAZAAR
					? "§7Bazaar: §6" + Prices.coins(q.buy()) + " §8buy · §6" + Prices.coins(q.sell()) + " §8sell" + (n > 1 ? " §8(×" + n + ": §6" + Prices.coins(q.buy() * n) + "§8/§6" + Prices.coins(q.sell() * n) + "§8)" : "")
					: "§7Lowest BIN: §6" + Prices.coins(q.buy()) + (n > 1 ? " §8(×" + n + ": §6" + Prices.coins(q.buy() * n) + "§8)" : "");
			lines.add(RawText.fromLegacy(line, '§'));
		});
	}

	private PriceTooltip() {}
}
