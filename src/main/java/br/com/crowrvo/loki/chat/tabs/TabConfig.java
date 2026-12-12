package br.com.crowrvo.loki.chat.tabs;

import br.com.crowrvo.loki.chat.domain.MessageKind;
import br.com.crowrvo.loki.shared.config.Option;
import br.com.crowrvo.loki.shared.config.Regex;

import java.util.ArrayList;
import java.util.List;

public class TabConfig {
	@Option(name = "Enabled", desc = "Show this tab.")
	public boolean enabled = true;

	@Option(name = "Name", desc = "Tab label.")
	public String name = "New Tab";

	@Option(name = "Message Types", desc = "Kinds of message shown in this tab.")
	public List<MessageKind> kinds = new ArrayList<>();

	@Option(name = "Extra Regex", desc = "Also show any message whose uncolored text matches one of these.")
	@Regex
	public List<String> patterns = new ArrayList<>();

	@Option(name = "Hide Regex", desc = "Never show a message whose uncolored text matches one of these, even if its type or an Extra Regex would.")
	@Regex
	public List<String> hide = new ArrayList<>();

	@Option(name = "Send Prefix", desc = "Prepended to chat messages typed in this tab, e.g. \"/pc \". Empty sends normally.")
	public String sendPrefix = "";

	static TabConfig of(String name, String sendPrefix, MessageKind... kinds) {
		TabConfig tab = new TabConfig();
		tab.name = name;
		tab.sendPrefix = sendPrefix;
		tab.kinds = new ArrayList<>(List.of(kinds));
		return tab;
	}
}
