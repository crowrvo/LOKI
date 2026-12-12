package br.com.crowrvo.loki.packs.infra;

import br.com.crowrvo.loki.packs.domain.CatsArchive;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import java.util.zip.ZipFile;

public final class CatsPacks {
	private static final Logger LOG = LoggerFactory.getLogger("loki");
	private static final String SUFFIX = ".cats.zip";
	private static final String MARKER = ".loki-cats";

	private CatsPacks() {}

	public static Path folder() {
		return FabricLoader.getInstance().getGameDir().resolve("resourcepacks");
	}

	public static void unpackAll() {
		Path dir = folder();
		if (!Files.isDirectory(dir)) return;
		try (Stream<Path> files = Files.list(dir)) {
			for (Path zip : files.filter(f -> f.getFileName().toString().endsWith(SUFFIX)).toList()) {
				try {
					unpack(zip);
				} catch (IOException e) {
					LOG.warn("Could not unpack {}: {}", zip.getFileName(), e.toString());
				}
			}
		} catch (IOException e) {
			LOG.warn("Could not list resource packs: {}", e.toString());
		}
	}

	private static void unpack(Path zip) throws IOException {
		String zipName = zip.getFileName().toString();
		String base = zipName.substring(0, zipName.length() - SUFFIX.length());
		Path target = zip.resolveSibling(base);
		if (Files.exists(target) && !Files.exists(target.resolve(MARKER))) target = zip.resolveSibling(base + " (LOKI)");
		String stamp = Files.size(zip) + ":" + Files.getLastModifiedTime(zip).toMillis();
		Path marker = target.resolve(MARKER);
		if (Files.exists(marker) && Files.readString(marker).equals(stamp)) return;

		byte[] cats;
		byte[] meta;
		try (ZipFile z = new ZipFile(zip.toFile())) {
			var entry = z.getEntry("pack.cats");
			if (entry == null) throw new IOException("no pack.cats inside");
			cats = z.getInputStream(entry).readAllBytes();
			var m = z.getEntry("pack.mcmeta");
			meta = m == null ? null : z.getInputStream(m).readAllBytes();
		}
		var files = CatsArchive.read(cats);
		if (Files.exists(marker)) clear(target);
		Path root = target.toAbsolutePath().normalize();
		for (var e : files.entrySet()) {
			Path out = root.resolve(e.getKey()).normalize();
			if (!out.startsWith(root)) throw new IOException("entry escapes the pack: " + e.getKey());
			Files.createDirectories(out.getParent());
			Files.write(out, e.getValue());
		}
		if (meta != null && !files.containsKey("pack.mcmeta")) Files.write(root.resolve("pack.mcmeta"), meta);
		Files.writeString(marker, stamp);
		LOG.info("Unpacked {} ({} files) into {}", zipName, files.size(), target.getFileName());
		swapInOptions(zipName, target.getFileName().toString());
	}

	private static void clear(Path dir) throws IOException {
		try (Stream<Path> walk = Files.walk(dir)) {
			for (Path p : walk.sorted(Comparator.reverseOrder()).toList()) {
				if (!p.equals(dir)) Files.delete(p);
			}
		}
	}

	private static void swapInOptions(String zipName, String folderName) throws IOException {
		Path options = FabricLoader.getInstance().getGameDir().resolve("options.txt");
		if (!Files.exists(options)) return;
		List<String> lines = Files.readAllLines(options, StandardCharsets.UTF_8);
		String from = "\"file/" + zipName + "\"", to = "\"file/" + folderName + "\"";
		boolean changed = false;
		for (int i = 0; i < lines.size(); i++) {
			String line = lines.get(i);
			if (line.startsWith("resourcePacks:") && line.contains(from) && !line.contains(to)) {
				lines.set(i, line.replace(from, to));
				changed = true;
			}
		}
		if (changed) Files.write(options, lines, StandardCharsets.UTF_8);
	}
}
