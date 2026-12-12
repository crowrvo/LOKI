package br.com.crowrvo.loki.mining.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.hud.domain.HudElement;
import br.com.crowrvo.loki.hud.infra.HudLayouts;
import br.com.crowrvo.loki.hud.ui.HudPiece;
import br.com.crowrvo.loki.mining.domain.MiningSession;
import br.com.crowrvo.loki.mining.domain.MiningSession.Commission;
import br.com.crowrvo.loki.prices.domain.Prices;
import br.com.crowrvo.loki.shared.skyblock.domain.Islands;
import br.com.crowrvo.loki.shared.skyblock.infra.WorldInfo;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.shared.ui.Theme;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class MiningHud {
	private static final int PAD = 7, LINE = 10, BAR = 14;
	private static final Map<String, String> COLORS = Map.of("Mithril", "§2", "Gemstone", "§d", "Glacite", "§b");
	private static final MiningSession SESSION = new MiningSession();
	private static List<Commission> commissions = List.of();

	public static void register() {
		WorldInfo.listen(reading -> {
			if (!mines()) return;
			var tab = WorldInfo.tab();
			SESSION.update(MiningSession.powders(tab), System.currentTimeMillis());
			commissions = MiningSession.commissions(tab);
		});
		HudElementRegistry.attachElementAfter(VanillaHudElements.SCOREBOARD, Identifier.fromNamespaceAndPath("loki", "mining"), (g, d) -> render(g));
	}

	private static boolean mines() {
		return Islands.MINING.contains(WorldInfo.area());
	}

	private static void render(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		if (!LokiClient.CONFIG.mining.panel || !LokiClient.CONFIG.hud.enabled || mc.player == null || !mines()) {
			HudLayouts.forget(HudElement.MINING);
			return;
		}
		long now = System.currentTimeMillis();
		Font font = Theme.font();
		List<String> powders = new ArrayList<>();
		for (String p : MiningSession.POWDERS) {
			long value = SESSION.current(p);
			if (value < 0) continue;
			double rate = SESSION.perHour(p, now);
			powders.add(COLORS.get(p) + p + " §f" + String.format("%,d", value) + (rate > 0 ? " §8· §a+" + Prices.coins(rate) + "/h" : ""));
		}
		if (commissions.isEmpty() && powders.isEmpty()) {
			HudLayouts.forget(HudElement.MINING);
			return;
		}
		int w = 150;
		for (Commission c : commissions) w = Math.max(w, font.width(c.name()) + 50 + 2 * PAD);
		for (String p : powders) w = Math.max(w, font.width(RawText.fromLegacy(p, '§')) + 2 * PAD);
		int h = 2 * PAD + 12 + commissions.size() * BAR + (powders.isEmpty() ? 0 : 4 + powders.size() * LINE);
		int[] at = HudPiece.begin(g, HudElement.MINING, w, h);
		int x = at[0], y = at[1];
		Theme.inset(g, x, y, w, h);
		g.text(font, Theme.title("§6Mining"), x + PAD, y + PAD, Theme.WHITE, true);
		int ly = y + PAD + 12;
		for (Commission c : commissions) {
			String state = c.done() ? "§a✔" : "§e" + (c.percent() == Math.floor(c.percent()) ? String.valueOf((int) c.percent()) : String.valueOf(c.percent())) + "%";
			g.text(font, RawText.fromLegacy((c.done() ? "§a" : "§f") + c.name(), '§'), x + PAD, ly, Theme.WHITE, true);
			g.text(font, RawText.fromLegacy(state, '§'), x + w - PAD - font.width(RawText.fromLegacy(state, '§')), ly, Theme.WHITE, true);
			g.fill(x + PAD, ly + 10, x + w - PAD, ly + 11, 0x60000000);
			g.fill(x + PAD, ly + 10, x + PAD + (int) Math.round((w - 2 * PAD) * Math.min(100, c.percent()) / 100), ly + 11, c.done() ? 0xFF55FF55 : 0xFFE0B030);
			ly += BAR;
		}
		if (!powders.isEmpty()) ly += 4;
		for (String p : powders) {
			g.text(font, RawText.fromLegacy(p, '§'), x + PAD, ly, Theme.WHITE, true);
			ly += LINE;
		}
		HudPiece.end(g);
	}

	private MiningHud() {}
}
