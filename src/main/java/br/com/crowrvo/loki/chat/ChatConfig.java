package br.com.crowrvo.loki.chat;

import br.com.crowrvo.loki.chat.tabs.TabsConfig;
import br.com.crowrvo.loki.shared.config.Option;
import br.com.crowrvo.loki.shared.config.Range;

public class ChatConfig {
	@Option(name = "Timestamps", desc = "Adds [time] at the start of every message.")
	public boolean timestamps = true;

	@Option(name = "Timestamp Format", desc = "Java time pattern, e.g. HH:mm or HH:mm:ss.")
	public String timestampFormat = "HH:mm";

	@Option(name = "Anti Flood", desc = "A message equal to a recent one replaces it with an (xN) counter.")
	public boolean antiFlood = true;

	@Option(name = "Anti Flood Lines", desc = "How many recent messages are compared.")
	@Range(min = 1, max = 100)
	public int antiFloodLines = 10;

	@Option(name = "History Size", desc = "Messages kept, shared by all tabs (vanilla keeps 100). A bigger history lets quiet tabs keep their messages longer.")
	@Range(min = 100, max = 2000, step = 50)
	public int historySize = 1000;

	@Option(name = "Tabs", desc = "Chat tabs and how messages are sorted into them.")
	public TabsConfig tabs = new TabsConfig();

	@Option(name = "Direct Messages", desc = "DM screen and the note shown when a DM arrives.")
	public DmConfig dms = new DmConfig();

	@Option(name = "Right-click Menu", desc = "Menu on a chat line: profile, DM and copy.")
	public MenuConfig menu = new MenuConfig();

	public static class DmConfig {
		@Option(name = "Enabled", desc = "DMs button in the tab bar and the /loki dm screen.")
		public boolean enabled = true;

		@Option(name = "Notifications", desc = "Small note above the chat when a DM arrives.")
		public boolean notifications = true;
	}

	public static class MenuConfig {
		@Option(name = "Enabled", desc = "Right-click a chat line to open the menu.")
		public boolean enabled = true;

		@Option(name = "Profile Command", desc = "Run by \"View profile\" when Menus > Profile Viewer is off; {name} is the player.")
		public String profileCommand = "pv {name}";
	}
}
