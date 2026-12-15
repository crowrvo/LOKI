package br.com.crowrvo.loki.mining.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.hud.ui.InfoHud;
import br.com.crowrvo.loki.mining.domain.Commissions;
import br.com.crowrvo.loki.shared.skyblock.domain.Islands;
import br.com.crowrvo.loki.shared.skyblock.infra.WorldInfo;

import java.util.List;
import java.util.Set;

public final class CommissionQuests {
	private static final Set<String> DWARVEN_MINES = Set.of("Dwarven Mines");
	private static List<Commissions.Commission> commissions = List.of();

	public static void register() {
		WorldInfo.listen(reading -> commissions = here() ? Commissions.read(WorldInfo.tab()) : List.of());
		InfoHud.addQuests(() -> LokiClient.CONFIG.mining.commissions && here() && !commissions.isEmpty()
				? List.of(Commissions.lines(commissions)) : List.of());
	}

	private static boolean here() {
		return Islands.in(DWARVEN_MINES, WorldInfo.area());
	}

	private CommissionQuests() {}
}
