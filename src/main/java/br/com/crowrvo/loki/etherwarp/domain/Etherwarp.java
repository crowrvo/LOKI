package br.com.crowrvo.loki.etherwarp.domain;

import java.util.List;

public final class Etherwarp {
	public static final int BASE_RANGE = 57;

	public static boolean ability(List<String> plainLore) {
		for (String line : plainLore) if (line.contains("Ether Transmission")) return true;
		return false;
	}

	public static int range(int tunedTransmission) {
		return BASE_RANGE + Math.max(0, tunedTransmission);
	}

	public static boolean landable(boolean solid, boolean firstAboveFree, boolean secondAboveFree) {
		return solid && firstAboveFree && secondAboveFree;
	}

	public static boolean warped(double moved, long sinceUse) {
		return moved > 3 && sinceUse >= 0 && sinceUse < 1_500;
	}

	private Etherwarp() {}
}
