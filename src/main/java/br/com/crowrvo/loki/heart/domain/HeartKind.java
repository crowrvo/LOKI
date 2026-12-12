package br.com.crowrvo.loki.heart.domain;

public enum HeartKind {
	MOUNTAIN("Heart of the Mountain", "Nidavellir", 10),
	FOREST("Heart of the Forest", "Yggdrasil", 10);

	private final String title, realm;
	final int assumedTiers;

	HeartKind(String title, String realm, int assumedTiers) {
		this.title = title;
		this.realm = realm;
		this.assumedTiers = assumedTiers;
	}

	public String title() {
		return title;
	}

	public String realm() {
		return realm;
	}

	public static HeartKind of(String plainTitle) {
		for (HeartKind k : values()) if (k.title.equals(plainTitle.strip())) return k;
		return null;
	}
}
