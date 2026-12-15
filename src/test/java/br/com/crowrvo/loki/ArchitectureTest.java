package br.com.crowrvo.loki;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ArchitectureTest {
	private static final String ROOT = "br.com.crowrvo.loki.";
	private static final Path SRC = Path.of("src/main/java/br/com/crowrvo/loki");
	private static final Pattern IMPORT = Pattern.compile("^import (?:static )?([\\w.]+);", Pattern.MULTILINE);
	private static final List<String> GAME = List.of("net.minecraft.", "com.mojang.", "net.fabricmc.", "org.lwjgl.",
			"java.nio.file.", "java.net.http.", ROOT + "LokiC", ROOT + "shared.text.", ROOT + "shared.ui.");

	@Test
	void domainIsPure() throws IOException {
		assertEquals(List.of(), violations(f -> layer(f, "domain"),
				i -> GAME.stream().anyMatch(i::startsWith) || i.contains(".infra.") || i.contains(".ui.")));
	}

	@Test
	void infraDoesNotDrawUi() throws IOException {
		assertEquals(List.of(), violations(f -> layer(f, "infra"),
				i -> i.contains(".ui.") && !i.startsWith(ROOT + "shared.ui.mixin.")));
	}

	@Test
	void sharedKnowsNoFeature() throws IOException {
		assertEquals(List.of(), violations(f -> SRC.relativize(f).startsWith("shared"),
				i -> i.startsWith(ROOT) && !i.startsWith(ROOT + "shared.") && !i.startsWith(ROOT + "LokiC")));
	}

	@Test
	void spritesGoThroughTheme() throws IOException {
		List<String> allowed = List.of("Theme.java", "VanillaSkin.java", "HallArt.java", "HeartScreen.java", "HudHotbarMixin.java");
		List<String> out = new ArrayList<>();
		try (Stream<Path> files = Files.walk(SRC)) {
			for (Path file : files.filter(f -> f.toString().endsWith(".java")).toList()) {
				if (!allowed.contains(file.getFileName().toString()) && Files.readString(file).contains("blitSprite(")) out.add(SRC.relativize(file).toString());
			}
		}
		assertEquals(List.of(), out);
	}

	private static boolean layer(Path file, String layer) {
		return file.getParent().getFileName().toString().equals(layer);
	}

	private static List<String> violations(Predicate<Path> scope, Predicate<String> forbidden) throws IOException {
		List<String> out = new ArrayList<>();
		try (Stream<Path> files = Files.walk(SRC)) {
			for (Path file : files.filter(f -> f.toString().endsWith(".java") && scope.test(f)).toList()) {
				Matcher m = IMPORT.matcher(Files.readString(file));
				while (m.find()) if (forbidden.test(m.group(1))) out.add(SRC.relativize(file) + " -> " + m.group(1));
			}
		}
		return out;
	}
}
