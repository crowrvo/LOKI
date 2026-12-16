package br.com.crowrvo.loki.slayer.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.hud.domain.HudElement;
import br.com.crowrvo.loki.hud.infra.HudLayouts;
import br.com.crowrvo.loki.hud.ui.HudPiece;
import br.com.crowrvo.loki.loot.domain.RngMeter;
import br.com.crowrvo.loki.prices.domain.Prices;
import br.com.crowrvo.loki.shared.skyblock.infra.WorldInfo;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.shared.ui.Theme;
import br.com.crowrvo.loki.slayer.domain.SlayerSession;
import br.com.crowrvo.loki.slayer.domain.SlayerSession.Quest;
import br.com.crowrvo.loki.slayer.domain.SlayerSession.State;
import br.com.crowrvo.loki.slayer.infra.SlayerTracker;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class SlayerHud {
	private static final int PAD = 7, LINE = 10, IDLE_MS = 5 * 60_000;

	public static void register() {
		HudElementRegistry.attachElementAfter(VanillaHudElements.SCOREBOARD, Identifier.fromNamespaceAndPath("loki", "slayer"), (g, delta) -> render(g));
	}

	public static void attach(LiteralArgumentBuilder<FabricClientCommandSource> root) {
		root.then(ClientCommands.literal("slayer").then(ClientCommands.literal("reset").executes(ctx -> {
			SlayerTracker.session().reset();
			ctx.getSource().sendFeedback(RawText.fromLegacy("§6Slayer §7session reset.", '§'));
			return 1;
		})));
	}

	private static void render(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		SlayerSession s = SlayerTracker.session();
		long now = System.currentTimeMillis();
		Quest q = s.quest();
		boolean recent = s.lastKillAt() > 0 && now - s.lastKillAt() < IDLE_MS;
		if (!LokiClient.CONFIG.slayer.enabled || !LokiClient.CONFIG.hud.enabled || mc.player == null || !WorldInfo.skyBlockSidebar()
				|| q.state() == State.NONE && !recent) {
			HudLayouts.forget(HudElement.SLAYER);
			return;
		}
		Font font = Theme.font();
		List<String> lines = new ArrayList<>();
		if (s.bosses() > 0) {
			lines.add("§7Kills §f" + s.bosses() + " §8· §7avg §f" + SlayerSession.time(s.averageKill()) + " §8· §7best §a" + SlayerSession.time(s.bestKill()));
			lines.add("§7Quest avg §f" + SlayerSession.time(s.averageQuest()));
			double perHour = s.perHour(now);
			if (perHour > 0) lines.add(String.format(Locale.ROOT, "§7≈ §f%.1f §7bosses/h §8· §d%s §7XP/h", perHour, Prices.coins(s.xpPerHour(now))));
		}
		SlayerSession.Level level = s.level();
		int perBoss = SlayerSession.xpPerBoss(q);
		if (level != null && level.toNext() > 0) {
			String bosses = perBoss > 0 ? " §8(~" + (int) Math.ceil(level.toNext() / (double) perBoss) + " bosses)" : "";
			lines.add("§7LVL " + level.level() + " → " + (level.level() + 1) + ": §d" + Prices.coins(level.toNext()) + " XP" + bosses);
		} else if (level != null) lines.add("§7" + level.type() + " Slayer §6LVL " + level.level() + " §8(max)");
		List<SlayerSession.Loot> loot = s.loot();
		for (int i = 0; i < Math.min(3, loot.size()); i++) {
			SlayerSession.Loot l = loot.get(i);
			String rate = s.bosses() > 0 ? String.format(Locale.ROOT, " §8(%.2f/boss)", l.count() / (double) s.bosses()) : "";
			lines.add((i == 0 ? "§7Drops " : "§7      ") + "§" + l.color() + l.name() + " §f×" + l.count() + rate);
		}
		RngMeter rng = RngMeter.read(WorldInfo.tab());
		if (rng != null) {
			String bosses = perBoss > 0 ? " §8(~" + (long) Math.ceil(rng.left() / (double) perBoss) + " bosses)" : "";
			lines.add(String.format(Locale.ROOT, "§dRNG §%s%s §d%.1f%%%s", rng.color(), rng.item(), rng.fraction() * 100, bosses));
		}
		String title = q.state() == State.NONE ? "§6Slayer" : "§c" + q.boss();
		int w = Math.max(150, font.width(Theme.title(title)) + 2 * PAD);
		for (String l : lines) w = Math.max(w, font.width(RawText.fromLegacy(l, '§')) + 2 * PAD);
		int h = 2 * PAD + 12 + (q.state() == State.NONE ? 0 : 16) + lines.size() * LINE;
		int[] at = HudPiece.begin(g, HudElement.SLAYER, w, h);
		int x = at[0], y = at[1];
		Theme.inset(g, x, y, w, h);
		g.text(font, Theme.title(title), x + PAD, y + PAD, Theme.WHITE, true);
		int ly = y + PAD + 12;
		switch (q.state()) {
			case GRINDING -> {
				float f = q.needed() <= 0 ? 0 : (float) (q.progress() / q.needed());
				Theme.hudBarThin(g, x + PAD - 7, ly, w - 2 * PAD + 14, f, 0xFFC83C3C);
				String text = Prices.coins(q.progress()) + "/" + Prices.coins(q.needed()) + " " + q.unit();
				g.text(font, RawText.fromLegacy("§7" + text, '§'), x + PAD, ly + 7, Theme.WHITE, true);
				ly += 16;
			}
			case BOSS -> {
				g.text(font, RawText.fromLegacy("§c§lBOSS §f" + SlayerSession.time(s.bossTime(now)), '§'), x + PAD, ly + 2, Theme.WHITE, true);
				ly += 16;
			}
			case SLAIN -> {
				g.text(font, RawText.fromLegacy("§a✔ Boss slain §7· talk to Maddox", '§'), x + PAD, ly + 2, Theme.WHITE, true);
				ly += 16;
			}
			case NONE -> {}
		}
		for (String l : lines) {
			g.text(font, RawText.fromLegacy(l, '§'), x + PAD, ly, Theme.WHITE, true);
			ly += LINE;
		}
		HudPiece.end(g);
	}

	private SlayerHud() {}
}
