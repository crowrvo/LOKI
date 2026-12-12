package br.com.crowrvo.loki.chat.bridge;

import br.com.crowrvo.loki.shared.config.Option;
import br.com.crowrvo.loki.shared.config.Range;
import br.com.crowrvo.loki.shared.config.Regex;
import java.util.ArrayList;
import java.util.List;

public class BridgeConfig {
	@Option(name = "Enabled", desc = "Reformat messages from the bridge bots as [Bridge] Nick: message.")
	public boolean enabled = true;

	@Option(name = "Bridge Bots", desc = "Minecraft names of the bridge bots. Only their messages are reformatted and can show images.")
	public List<String> bots = new ArrayList<>();

	@Option(name = "Bridge Tag", desc = "Shown before the Discord nick.")
	public String tag = "[Bridge]";

	@Option(name = "Message Regex", desc = "Named groups: prefix (optional), bot, author, message. Matched against the uncolored text.")
	@Regex
	public String messageRegex =
			"^(?<prefix>(?:Guild|Officer) > )?(?:\\[[^\\]]+\\] )?(?<bot>[A-Za-z0-9_]{2,16})(?: \\[[^\\]]+\\])?: \\| ?(?<author>[^:]{1,40}): ?(?<message>.*)$";

	@Option(name = "Images", desc = "[img:ID] markers sent by the bridge.")
	public Images images = new Images();

	public List<String> botList() {
		return bots.stream().map(String::trim).filter(s -> !s.isEmpty()).toList();
	}

	public static class Images {
		@Option(name = "Enabled", desc = "Turn [img:ID] markers into a clickable label with a preview on hover.")
		public boolean enabled = true;

		@Option(name = "Marker Regex", desc = "Marker sent by the bridge; group 1 is the image id.")
		@Regex
		public String markerRegex = "\\[img:([a-z0-9]{1,3}/[A-Za-z0-9_-]{4,32})\\]";

		@Option(name = "Image URL", desc = "{id} = image id (d/abc); {sub} and {file} = its parts before/after the first /.")
		public String urlTemplate = "https://loki.crowrvo.com.br/{id}.png";

		@Option(name = "Chat Label", desc = "Text shown in place of the marker.")
		public String label = "[Image]";

		@Option(name = "Max Width", desc = "Hover preview width limit.")
		@Range(min = 50, max = 500, step = 10)
		public int maxWidth = 200;

		@Option(name = "Max Height", desc = "Hover preview height limit.")
		@Range(min = 50, max = 400, step = 10)
		public int maxHeight = 150;
	}
}
