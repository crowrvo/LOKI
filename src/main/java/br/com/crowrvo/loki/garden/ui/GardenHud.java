package br.com.crowrvo.loki.garden.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.codex.infra.NeuRepo;
import br.com.crowrvo.loki.garden.GardenConfig;
import br.com.crowrvo.loki.garden.domain.GardenStatus;
import br.com.crowrvo.loki.garden.domain.GardenStatus.Offer;
import br.com.crowrvo.loki.garden.domain.GardenStatus.Stack;
import br.com.crowrvo.loki.hud.domain.HudElement;
import br.com.crowrvo.loki.hud.infra.HudLayouts;
import br.com.crowrvo.loki.hud.ui.HudPiece;
import br.com.crowrvo.loki.prices.domain.Prices;
import br.com.crowrvo.loki.prices.infra.PriceRepo;
import br.com.crowrvo.loki.shared.skyblock.domain.Islands;
import br.com.crowrvo.loki.shared.skyblock.infra.WorldInfo;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.shared.ui.Theme;
import br.com.crowrvo.loki.shared.ui.Toasts;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class GardenHud {
	private static final int PAD = 7, LINE = 10, MAX_W = 220;
	private static final Pattern STARTS = Pattern.compile("Starts In: (?:(\\d+)m)? ?(?:(\\d+)s)?");
	private static GardenStatus status = GardenStatus.EMPTY;
	private static boolean wasFull, contestWarned;

	public static void register() {
		WorldInfo.listen(reading -> {
			status = garden() ? GardenStatus.read(WorldInfo.tab(), WorldInfo.sidebar().groups()) : GardenStatus.EMPTY;
			alerts();
		});
		HudElementRegistry.attachElementAfter(VanillaHudElements.SCOREBOARD, Identifier.fromNamespaceAndPath("loki", "garden"), (g, d) -> render(g));
		ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
			if (!LokiClient.CONFIG.garden.offerValue || !stack.getHoverName().getString().equals("Accept Offer")) return;
			var lore = stack.get(DataComponents.LORE);
			if (lore == null) return;
			List<String> legacy = new ArrayList<>();
			for (Component line : lore.lines()) legacy.add(RawText.toLegacy(line));
			lines.addAll(offerLines(GardenStatus.offer(legacy)));
		});
	}

	private static boolean garden() {
		return Islands.GARDEN.contains(WorldInfo.area());
	}

	private static void alerts() {
		GardenConfig c = LokiClient.CONFIG.garden;
		boolean full = status.queueFull();
		if (c.alerts && full && !wasFull) Toasts.show("§aVisitors §7queue is §cfull", true);
		wasFull = full;
		Matcher m = STARTS.matcher(status.contest());
		if (m.find() && (m.group(1) != null || m.group(2) != null)) {
			int seconds = (m.group(1) == null ? 0 : Integer.parseInt(m.group(1)) * 60) + (m.group(2) == null ? 0 : Integer.parseInt(m.group(2)));
			if (seconds <= 60 && !contestWarned && c.alerts) Toasts.show("§eJacob's Contest §7starts in §e1 minute", true);
			contestWarned = seconds <= 60;
		}
	}

	static List<Component> offerLines(Offer o) {
		List<Component> out = new ArrayList<>();
		double cost = 0, rewards = 0;
		boolean missing = false;
		for (Stack s : o.required()) {
			double each = price(s.name(), true);
			if (each <= 0) missing = true;
			cost += each * s.count();
		}
		for (Stack s : o.items()) rewards += Math.max(0, price(s.name(), false)) * s.count();
		out.add(Component.empty());
		out.add(RawText.fromLegacy("§6§lOffer value", '§'));
		out.add(RawText.fromLegacy("§7Cost §6" + Prices.coins(cost) + (missing ? " §8(some unpriced)" : ""), '§'));
		if (rewards > 0) out.add(RawText.fromLegacy("§7Reward items §6" + Prices.coins(rewards), '§'));
		double net = cost - rewards;
		if (o.copper() > 0) out.add(RawText.fromLegacy("§7Copper §c" + o.copper() + " §8· §6" + Prices.coins(Math.max(0, net) / o.copper()) + " §7coins/copper", '§'));
		if (net < 0) out.add(RawText.fromLegacy("§aProfit §6" + Prices.coins(-net), '§'));
		return out;
	}

	private static double price(String name, boolean buy) {
		String id = NeuRepo.CODEX.idByName(name);
		Prices.Quote q = id == null ? null : PriceRepo.quote(id);
		return q == null ? 0 : buy ? q.buy() : q.sell() > 0 ? q.sell() : q.buy();
	}

	private static void render(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		GardenStatus s = status;
		if (!LokiClient.CONFIG.garden.panel || !LokiClient.CONFIG.hud.enabled || mc.player == null || !garden() || s == GardenStatus.EMPTY) {
			HudLayouts.forget(HudElement.GARDEN);
			return;
		}
		List<String> lines = new ArrayList<>();
		if (s.pests() >= 0) {
			lines.add((s.pests() > 0 ? "§cPests §f" + s.pests() : "§aNo pests") + (s.pestPlots().isEmpty() || s.pests() == 0 ? "" : " §8in §7" + String.join(", ", s.pestPlots())));
			lines.add("§7Spray §f" + s.spray() + " §8· §7Repellent §f" + s.repellent());
			if (!s.cooldown().isEmpty()) lines.add("§7Next pest §f" + s.cooldown() + (s.bonus().isEmpty() ? "" : " §8· §7Bonus §f" + s.bonus()));
		}
		StringBuilder v = new StringBuilder("§aVisitors §f" + s.visitors().size() + (s.queueFull() ? " §c(full)" : s.nextVisitor().isEmpty() ? "" : " §8· next §f" + s.nextVisitor()));
		lines.add(v.toString());
		StringBuilder names = new StringBuilder();
		for (GardenStatus.Visitor visitor : s.visitors()) {
			if (!names.isEmpty()) names.append("§8, ");
			names.append('§').append(visitor.color()).append(visitor.name());
		}
		if (!names.isEmpty()) lines.add(names.toString());
		if (!s.contestLines().isEmpty()) for (String l : s.contestLines()) lines.add(l);
		else if (!s.contest().isEmpty()) lines.add("§eJacob §7" + s.contest());
		Font font = Theme.font();
		List<Component> rendered = new ArrayList<>();
		int w = 120;
		for (String l : lines) {
			for (var part : font.split(RawText.fromLegacy(l, '§'), MAX_W - 2 * PAD)) w = Math.max(w, font.width(part) + 2 * PAD);
			rendered.add(RawText.fromLegacy(l, '§'));
		}
		w = Math.min(w, MAX_W);
		int count = 0;
		for (Component c : rendered) count += font.split(c, w - 2 * PAD).size();
		int h = 2 * PAD + 12 + count * LINE;
		int[] at = HudPiece.begin(g, HudElement.GARDEN, w, h);
		int x = at[0], y = at[1];
		Theme.inset(g, x, y, w, h);
		g.text(font, Theme.title("§6Garden"), x + PAD, y + PAD, Theme.WHITE, true);
		int ly = y + PAD + 12;
		for (Component c : rendered)
			for (var part : font.split(c, w - 2 * PAD)) {
				g.text(font, part, x + PAD, ly, Theme.WHITE, true);
				ly += LINE;
			}
		HudPiece.end(g);
	}

	private GardenHud() {}
}
