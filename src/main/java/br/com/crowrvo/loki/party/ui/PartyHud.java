package br.com.crowrvo.loki.party.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.hud.domain.HudElement;
import br.com.crowrvo.loki.hud.infra.HudLayouts;
import br.com.crowrvo.loki.hud.ui.HudPiece;
import br.com.crowrvo.loki.party.domain.DungeonTeam;
import br.com.crowrvo.loki.party.domain.Party.Member;
import br.com.crowrvo.loki.party.domain.Party.Role;
import br.com.crowrvo.loki.party.infra.PartyTracker;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;
import br.com.crowrvo.loki.shared.skyblock.infra.WorldInfo;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.shared.ui.Theme;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.ResolvableProfile;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class PartyHud {
	private static DungeonTeam team = DungeonTeam.EMPTY;
	private static long teamAt;
	private static final int PAD = 6, ROW = 22, FACE = 16, MIN_W = 128;
	private static final Map<String, ResolvableProfile> FACES = new HashMap<>();

	public static void register() {
		HudElementRegistry.attachElementAfter(VanillaHudElements.SCOREBOARD, Identifier.fromNamespaceAndPath("loki", "party"), (g, delta) -> render(g));
	}

	private static void render(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		var party = PartyTracker.party();
		if (!LokiClient.CONFIG.party.enabled || !LokiClient.CONFIG.hud.enabled || mc.player == null || mc.level == null
				|| !WorldInfo.skyBlockSidebar() || !party.inParty()) {
			HudLayouts.forget(HudElement.PARTY);
			return;
		}
		List<Member> members = LokiClient.CONFIG.party.showSelf ? party.members() : party.others();
		if (members.isEmpty()) {
			HudLayouts.forget(HudElement.PARTY);
			return;
		}
		Font font = Theme.font();
		int w = MIN_W;
		for (Member m : members) w = Math.max(w, font.width(m.name()) + FACE + 54);
		int h = 2 * PAD + 14 + members.size() * ROW;
		int[] at = HudPiece.begin(g, HudElement.PARTY, w, h);
		int x = at[0], y = at[1];
		Theme.inset(g, x, y, w, h);
		g.text(font, Theme.title("§6Party §8" + (party.members().size()) + "/5"), x + PAD + 2, y + PAD, Theme.WHITE, true);
		int ry = y + PAD + 14;
		for (Member m : members) {
			row(g, font, mc, m, x + PAD, ry, w - 2 * PAD);
			ry += ROW;
		}
		HudPiece.end(g);
	}

	private static void row(GuiGraphicsExtractor g, Font font, Minecraft mc, Member m, int x, int y, int w) {
		Player player = find(mc, m.name());
		ResolvableProfile face = FACES.computeIfAbsent(m.name().toLowerCase(), n -> ResolvableProfile.createUnresolved(m.name()));
		Theme.frame(g, x, y, FACE + 4, FACE + 4);
		PlayerFaceExtractor.extractRenderState(g, face, x + 2, y + 2, FACE);
		int tx = x + FACE + 8;
		if (m.role() != Role.MEMBER) Theme.gem(g, tx, y + 1, m.role() == Role.LEADER ? 0xFFE8C040 : 0xFF6CA0E8);
		int nx = tx + (m.role() != Role.MEMBER ? 9 : 0);
		g.text(font, RawText.fromLegacy("§" + m.color() + m.name(), '§'), nx, y + 1, player == null ? 0xA0FFFFFF : Theme.WHITE, true);
		DungeonTeam.Slot slot = team().of(m.name());
		String status = slot != null ? slot.line() : player == null ? "§8elsewhere" : "§7in your lobby";
		g.text(font, RawText.fromLegacy(status, '§'), tx, y + 11, Theme.WHITE, true);
	}

	private static DungeonTeam team() {
		long now = System.currentTimeMillis();
		if (now - teamAt > 500) {
			teamAt = now;
			List<String> tab = new ArrayList<>(), sidebar = new ArrayList<>();
			for (TabWidgets.Section s : WorldInfo.tab()) tab.addAll(s.lines());
			for (List<String> group : WorldInfo.sidebar().groups()) sidebar.addAll(group);
			team = DungeonTeam.read(tab, sidebar);
		}
		return team;
	}

	private static Player find(Minecraft mc, String name) {
		for (Player p : mc.level.players()) if (p.getGameProfile().name().equalsIgnoreCase(name)) return p;
		return null;
	}

	private PartyHud() {}
}
