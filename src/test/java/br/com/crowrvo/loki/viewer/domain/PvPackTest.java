package br.com.crowrvo.loki.viewer.domain;

import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class PvPackTest {
	private static final String KEY;
	private static final byte[] BOX = Base64.getDecoder().decode(
			"AaPY69nkn1hZlkhUDvHGLI2FgBD7ZF03/6C9xGc7+pkh1fx5DktLZCXY7quPHWDOj5HS0pT1Zx6NWYzhvoOUrAjuINGP83vbRrw5");

	static {
		byte[] key = new byte[32];
		for (int i = 0; i < 32; i++) key[i] = (byte) i;
		KEY = Base64.getEncoder().encodeToString(key);
	}

	@Test
	void opensWhatTheWorkerSealed() {
		assertEquals("{\"uuid\":\"abc\",\"profiles\":[{\"name\":\"Peach\"}]}", PvPack.open(BOX, KEY));
	}

	@Test
	void rejectsWrongKeyAndJunk() {
		assertThrows(IllegalArgumentException.class, () -> PvPack.open(BOX, Base64.getEncoder().encodeToString(new byte[32])));
		assertThrows(IllegalArgumentException.class, () -> PvPack.open(new byte[]{2, 0, 0}, KEY));
	}
}
