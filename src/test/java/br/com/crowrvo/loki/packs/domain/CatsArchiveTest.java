package br.com.crowrvo.loki.packs.domain;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.zip.GZIPOutputStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CatsArchiveTest {
	@Test
	void readsNestedDirectoriesPlainAndGzippedFiles() throws IOException {
		byte[] mcmeta = "{\"pack\":{}}".getBytes(StandardCharsets.UTF_8);
		byte[] model = gzip("{\"model\":{}}".getBytes(StandardCharsets.UTF_8));
		ByteArrayOutputStream index = new ByteArrayOutputStream();
		DataOutputStream out = new DataOutputStream(index);
		out.writeInt(0x43415453);
		out.writeByte(1);
		out.writeShort(2);
		file(out, "pack.mcmeta", 0, mcmeta.length, -1);
		out.writeByte(1);
		name(out, "assets");
		out.writeShort(1);
		out.writeByte(1);
		name(out, "skyblock");
		out.writeShort(1);
		file(out, "hyperion.json", mcmeta.length, model.length, -2);
		out.write(mcmeta);
		out.write(model);

		var files = CatsArchive.read(index.toByteArray());
		assertEquals(2, files.size());
		assertArrayEquals(mcmeta, files.get("pack.mcmeta"));
		assertEquals("{\"model\":{}}", new String(files.get("assets/skyblock/hyperion.json"), StandardCharsets.UTF_8));
	}

	@Test
	void rejectsOtherFilesAndPathsLeavingThePack() throws IOException {
		assertThrows(IOException.class, () -> CatsArchive.read("PK\3\4 not cats".getBytes(StandardCharsets.UTF_8)));
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		DataOutputStream out = new DataOutputStream(bytes);
		out.writeInt(0x43415453);
		out.writeByte(1);
		out.writeShort(1);
		file(out, "..", 0, 1, -1);
		out.writeByte(0);
		assertThrows(IOException.class, () -> CatsArchive.read(bytes.toByteArray()));
	}

	private static void file(DataOutputStream out, String name, int offset, int size, int compression) throws IOException {
		out.writeByte(0);
		name(out, name);
		out.writeInt(offset);
		out.writeInt(size);
		out.writeByte(compression);
	}

	private static void name(DataOutputStream out, String name) throws IOException {
		out.writeByte(name.length());
		out.write(name.getBytes(StandardCharsets.US_ASCII));
	}

	private static byte[] gzip(byte[] data) throws IOException {
		ByteArrayOutputStream b = new ByteArrayOutputStream();
		try (GZIPOutputStream g = new GZIPOutputStream(b)) {
			g.write(data);
		}
		return b.toByteArray();
	}
}
