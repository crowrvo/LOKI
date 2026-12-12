package br.com.crowrvo.loki.chat.tabs;

import br.com.crowrvo.loki.shared.config.Option;
import br.com.crowrvo.loki.shared.config.Regex;
import java.util.ArrayList;
import java.util.List;

import static br.com.crowrvo.loki.chat.domain.MessageKind.*;

public class TabsConfig {
	@Option(name = "Enabled", desc = "Tab bar above the chat input. Off: one plain chat, like vanilla.")
	public boolean enabled = true;

	@Option(name = "Detection", desc = "How chat lines are recognized.")
	public Detection detection = new Detection();

	@Option(name = "Tabs", desc = "Shown after \"All\", in this order.")
	public List<TabConfig> tabs = new ArrayList<>(List.of(
			TabConfig.of("Chat", "/ac ", PUBLIC),
			TabConfig.of("Party", "/pc ", PARTY, COOP),
			TabConfig.of("Guild", "/gc ", GUILD, OFFICER, BRIDGE),
			TabConfig.of("NPC", "", NPC),
			TabConfig.of("System", "", SYSTEM)));

	public List<TabConfig> enabled() {
		return tabs.stream().filter(t -> t.enabled && t.name != null && !t.name.isBlank()).toList();
	}

	public static class Detection {
		@Option(name = "Public Chat Regex", desc = "Uncolored text of a player talking in public chat. Party, guild, co-op and DMs are detected by their prefix.")
		@Regex
		public String publicChat =
				"^(?:\\[\\d+\\] (?:\\S ){0,3}(?:\\[[A-Z]+\\+*\\] )?|\\[[A-Z]+\\+*\\] )[A-Za-z0-9_]{2,16}(?: \\[[^\\]]+\\])?: ";

		@Option(name = "NPC Regex", desc = "Uncolored text of NPC dialogue (also dungeon bosses and statues).")
		@Regex
		public String npc = "^\\[(?:NPC|BOSS|STATUE)\\] [^:]+: ";
	}
}
