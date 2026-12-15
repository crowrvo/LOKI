package br.com.crowrvo.loki.quests.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.chronicle.domain.Chronicle.Group;
import br.com.crowrvo.loki.chronicle.domain.Chronicle.Line;
import br.com.crowrvo.loki.chronicle.ui.ChronicleBoard;
import br.com.crowrvo.loki.commands.ui.HypixelCommands;
import br.com.crowrvo.loki.hud.ui.InfoHud;
import br.com.crowrvo.loki.quests.domain.Chapters;
import br.com.crowrvo.loki.quests.infra.ChapterTracker;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

public final class ChapterQuests {
	public static void register() {
		ChapterTracker.register();
		TaskCinematic.register();
		InfoHud.addQuests(() -> ChapterTracker.shown().stream()
				.map(c -> Chapters.lines(c, LokiClient.CONFIG.quests.maxTasks)).toList());
	}

	public static boolean enabled() {
		return ChapterTracker.enabled();
	}

	public static int board(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, int scroll, int mx, int my, ChronicleBoard.Hits hits) {
		List<Group> groups = new ArrayList<>();
		List<ChronicleBoard.Button> buttons = new ArrayList<>();
		for (Chapters.Chapter c : ChapterTracker.all()) {
			List<Line> lines = new ArrayList<>();
			for (Chapters.Task t : c.tasks()) lines.add(new Line(switch (t.state()) {
				case CLAIM -> "§a✔ " + t.name();
				case DONE -> "§8✔ " + t.name();
				case TODO -> "§0• " + t.name();
			}, ""));
			if (c.complete() && !c.rewardsClaimed()) lines.add(new Line("§6★ Chapter rewards", ""));
			groups.add(new Group(c.island() + " " + c.number() + " (" + c.done() + "/" + c.tasks().size() + ")", lines));
			String command = ChapterTracker.command(c.island());
			buttons.add(new ChronicleBoard.Button(Chapters.claimable(c) ? "§aClaim rewards" : "Open chapter", () -> HypixelCommands.sendToServer(command)));
		}
		if (groups.isEmpty()) {
			groups.add(new Group("No chapters yet", List.of(new Line("Open an island's chapter", ""), new Line("menu to track its tasks.", ""))));
			buttons.add(new ChronicleBoard.Button("Open /chapters", () -> HypixelCommands.sendToServer("chapters")));
		}
		return ChronicleBoard.render(g, font, x, y, w, h, scroll, "Chapters", groups, buttons, mx, my, hits);
	}

	private ChapterQuests() {}
}
