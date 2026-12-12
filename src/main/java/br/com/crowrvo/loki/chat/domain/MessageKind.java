package br.com.crowrvo.loki.chat.domain;

public enum MessageKind {
	PUBLIC("Public chat"),
	PARTY("Party"),
	GUILD("Guild"),
	OFFICER("Guild officer"),
	COOP("Co-op"),
	PRIVATE("Private messages"),
	BRIDGE("Discord bridge"),
	NPC("NPC dialogue"),
	SYSTEM("System");

	private final String label;

	MessageKind(String label) {
		this.label = label;
	}

	@Override
	public String toString() {
		return label;
	}
}
