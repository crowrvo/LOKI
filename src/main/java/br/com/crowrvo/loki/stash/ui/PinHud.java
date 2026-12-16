package br.com.crowrvo.loki.stash.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.codex.domain.Codex;
import br.com.crowrvo.loki.codex.domain.NeuData;
import br.com.crowrvo.loki.codex.domain.NeuData.Recipe;
import br.com.crowrvo.loki.codex.domain.NeuData.Type;
import br.com.crowrvo.loki.codex.infra.NeuRepo;
import br.com.crowrvo.loki.codex.infra.SkyItems;
import br.com.crowrvo.loki.codex.ui.UnlockLines;
import br.com.crowrvo.loki.hud.domain.HudElement;
import br.com.crowrvo.loki.hud.infra.HudLayouts;
import br.com.crowrvo.loki.hud.ui.HudPiece;
import br.com.crowrvo.loki.hud.ui.InfoHud;
import br.com.crowrvo.loki.prices.domain.Prices;
import br.com.crowrvo.loki.shared.skyblock.infra.WorldInfo;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.shared.ui.Theme;
import br.com.crowrvo.loki.stash.infra.Plans;
import br.com.crowrvo.loki.stash.infra.StashTracker;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

public final class PinHud {
	private static final int PAD = 7, LINE = 10, MAX_LINES = 7;

	private record Row(String id, String text, int color, boolean coin) {
		Row(String id, String text, int color) {
			this(id, text, color, false);
		}
	}

	public static void register() {
		HudElementRegistry.attachElementAfter(VanillaHudElements.SCOREBOARD, Identifier.fromNamespaceAndPath("loki", "pins"),
				(g, delta) -> render(g));
	}

	private static void render(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		Codex codex = NeuRepo.CODEX;
		if (!StashTracker.enabled() || !LokiClient.CONFIG.hud.enabled || mc.player == null
				|| !WorldInfo.skyBlockSidebar() || StashTracker.pins().isEmpty() || codex.isEmpty()) {
			HudLayouts.forget(HudElement.PINS);
			return;
		}
		Font font = Theme.font();
		List<Row> rows = new ArrayList<>();
		for (String key : StashTracker.pins()) {
			Recipe r = codex.pinned(key);
			if (r == null) continue;
			String id = r.output().id();
			long want = StashTracker.wanted(key, r), times = Codex.times(r, want);
			Codex.Plan plan = Plans.plan(codex, r, times);
			if (!rows.isEmpty()) rows.add(null);
			rows.add(new Row(id, codex.name(id) + (want > 1 ? " ×" + amount(want) : ""), Theme.GOLD));
			if (r.type() == Type.NPC_SHOP) rows.add(new Row(null, "from " + codex.name(r.extra()), Theme.GRAY));
			List<String> unlocks = UnlockLines.of(r);
			for (String unlock : unlocks) rows.add(new Row(null, unlock, Theme.WHITE));
			if (plan.complete()) {
				rows.add(UnlockLines.locked(unlocks) ? new Row(null, "✔ Materials ready, unlock it first", Theme.YELLOW) : new Row(null, r.type() == Type.CRAFTING || r.type() == Type.FORGE ? "✔ Ready to craft" : "✔ Ready to buy", Theme.GREEN));
				continue;
			}
			plan.raw().stream().filter(n -> n.id().equals(NeuData.COINS)).findFirst().ifPresent(n -> rows.add(coins(n)));
			List<Codex.Need> missing = plan.raw().stream().filter(n -> !n.done() && !n.id().equals(NeuData.COINS)).toList();
			for (int i = 0; i < Math.min(MAX_LINES, missing.size()); i++) {
				Codex.Need n = missing.get(i);
				rows.add(new Row(n.id(), amount(n.have()) + "/" + amount(n.need()) + " " + codex.name(n.id()), n.have() > 0 ? Theme.YELLOW : Theme.RED));
			}
			if (missing.isEmpty() && plan.raw().stream().allMatch(n -> n.done() || n.id().equals(NeuData.COINS))) rows.add(new Row(null, "✔ All materials owned", Theme.GREEN));
			if (missing.size() > MAX_LINES) rows.add(new Row(null, "+" + (missing.size() - MAX_LINES) + " more", Theme.GRAY));
			double finish = LokiClient.CONFIG.prices.craftCosts ? Plans.finish(codex, r, times, true) : Codex.Choice.UNKNOWN;
			for (Codex.Step s : plan.steps().subList(0, Math.min(3, plan.steps().size())))
				rows.add(new Row(null, "⚒ " + amount(s.make()) + " " + codex.name(s.id()) + UnlockLines.stepLock(s.id()), Theme.AQUA));
			if (plan.steps().size() > 3) rows.add(new Row(null, "+" + (plan.steps().size() - 3) + " subcrafts", Theme.GRAY));
			if (finish > 0) rows.add(new Row(null, Prices.coins(finish) + " §7to buy the rest", Theme.GOLD, true));
		}
		if (!rows.isEmpty()) {
			List<Codex.Need> shared = Plans.shared(codex).stream().filter(n -> !n.done()).toList();
			if (!shared.isEmpty()) {
				rows.add(null);
				rows.add(new Row(null, "Total", Theme.YELLOW));
				for (Codex.Need n : shared.subList(0, Math.min(MAX_LINES, shared.size())))
					rows.add(n.id().equals(NeuData.COINS) ? coins(n) : new Row(n.id(), amount(n.have()) + "/" + amount(n.need()) + " " + codex.name(n.id()), n.have() > 0 ? Theme.YELLOW : Theme.RED));
			}
		}
		if (rows.isEmpty()) {
			HudLayouts.forget(HudElement.PINS);
			return;
		}
		int w = 90;
		for (Row row : rows) if (row != null) w = Math.max(w, font.width(RawText.fromLegacy(row.text, '§')) + (row.coin ? 16 : row.color == Theme.GOLD ? 16 : 4));
		w += 2 * PAD;
		int h = 2 * PAD + 4;
		for (Row row : rows) h += row == null ? 5 : row.coin ? 13 : row.color == Theme.GOLD ? 14 : LINE;
		int[] at = HudPiece.begin(g, HudElement.PINS, w, h);
		int x = at[0], y = at[1];
		Theme.inset(g, x, y, w, h);
		InfoHud.title(g, font, "Crafts", x, y, w);
		int ty = y + PAD + 4;
		for (Row row : rows) {
			if (row == null) {
				g.fill(x + PAD, ty + 1, x + w - PAD, ty + 2, 0x60C99A2E);
				ty += 5;
				continue;
			}
			if (row.coin) {
				g.fill(x + PAD, ty - 1, x + w - PAD, ty + 11, 0x40C99A2E);
				Theme.glyph(g, "coin_small", x + PAD + 2, ty, 9);
				g.text(font, RawText.fromLegacy(row.text, '§'), x + PAD + 14, ty + 1, row.color, true);
				ty += 13;
				continue;
			}
			if (row.color == Theme.GOLD) {
				g.item(SkyItems.shown(row.id), x + PAD - 2, ty - 2);
				g.text(font, row.text, x + PAD + 16, ty + 2, Theme.GOLD, true);
				ty += 14;
				continue;
			}
			g.text(font, RawText.fromLegacy(row.text, '§'), x + PAD + 4, ty, row.color, true);
			ty += LINE;
		}
		HudPiece.end(g);
	}

	private static Row coins(Codex.Need n) {
		if (n.done()) return new Row(null, "✔ " + Prices.coins(n.need()) + " coins", Theme.GREEN, true);
		return new Row(null, Prices.coins(n.have()) + " §7/ §6" + Prices.coins(n.need()) + " coins §c(" + Prices.coins(n.need() - n.have()) + " short)", Theme.GOLD, true);
	}

	static String amount(long n) {
		if (n >= 10_000_000) return n / 1_000_000 + "M";
		if (n >= 10_000) return n / 1_000 + "k";
		return Long.toString(n);
	}

	private PinHud() {}
}
