package br.com.crowrvo.loki.viewer.domain;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

public final class PvPack {
	private static final int VERSION = 1, IV = 12, TAG_BITS = 128;

	public static String open(byte[] box, String base64Key) {
		if (box.length <= 1 + IV || box[0] != VERSION) throw new IllegalArgumentException("unknown pack");
		try {
			Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
			cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(Base64.getDecoder().decode(base64Key.strip()), "AES"),
					new GCMParameterSpec(TAG_BITS, Arrays.copyOfRange(box, 1, 1 + IV)));
			return inflate(cipher.doFinal(box, 1 + IV, box.length - 1 - IV));
		} catch (java.security.GeneralSecurityException | DataFormatException e) {
			throw new IllegalArgumentException("bad pack", e);
		}
	}

	private static String inflate(byte[] data) throws DataFormatException {
		Inflater inflater = new Inflater(true);
		inflater.setInput(data);
		ByteArrayOutputStream out = new ByteArrayOutputStream(data.length * 4);
		byte[] buf = new byte[16384];
		try {
			while (!inflater.finished()) {
				int n = inflater.inflate(buf);
				if (n == 0 && inflater.needsInput()) break;
				out.write(buf, 0, n);
			}
		} finally {
			inflater.end();
		}
		return out.toString(StandardCharsets.UTF_8);
	}

	private PvPack() {}
}
