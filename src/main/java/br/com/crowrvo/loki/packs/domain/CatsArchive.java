package br.com.crowrvo.loki.packs.domain;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.GZIPInputStream;

public final class CatsArchive {
	private static final int MAGIC = 0x43415453;
	private static final byte FILE = 0, DIRECTORY = 1, PLAIN = -1, GZIP = -2;

	private record Entry(int offset, int size, byte compression) {}

	private CatsArchive() {}

	public static Map<String, byte[]> read(byte[] data) throws IOException {
		ByteBuffer in = ByteBuffer.wrap(data);
		if (data.length < 5 || in.getInt() != MAGIC) throw new IOException("not a CATS archive");
		if (in.get() != 1) throw new IOException("unsupported CATS version");
		Map<String, Entry> entries = new LinkedHashMap<>();
		try {
			directory(in, "", entries);
		} catch (RuntimeException e) {
			throw new IOException("broken CATS index", e);
		}
		int base = in.position();
		Map<String, byte[]> files = new LinkedHashMap<>();
		for (var e : entries.entrySet()) {
			Entry f = e.getValue();
			if (f.offset < 0 || f.size <= 0 || (long) base + f.offset + f.size > data.length) throw new IOException("entry out of bounds: " + e.getKey());
			InputStream body = new ByteArrayInputStream(data, base + f.offset, f.size);
			files.put(e.getKey(), switch (f.compression) {
				case PLAIN -> body.readAllBytes();
				case GZIP -> new GZIPInputStream(body).readAllBytes();
				default -> throw new IOException("unknown compression " + f.compression + " in " + e.getKey());
			});
		}
		return files;
	}

	private static void directory(ByteBuffer in, String prefix, Map<String, Entry> out) throws IOException {
		int count = Short.toUnsignedInt(in.getShort());
		for (int i = 0; i < count; i++) {
			byte type = in.get();
			byte[] name = new byte[Byte.toUnsignedInt(in.get())];
			in.get(name);
			String part = new String(name, StandardCharsets.US_ASCII);
			if (part.isEmpty() || part.equals(".") || part.equals("..") || part.contains("/") || part.contains("\\")) throw new IOException("invalid entry name: " + prefix + part);
			String path = prefix + part;
			switch (type) {
				case DIRECTORY -> directory(in, path + "/", out);
				case FILE -> out.put(path, new Entry(in.getInt(), in.getInt(), in.get()));
				default -> throw new IOException("unknown entry type " + type);
			}
		}
	}
}
