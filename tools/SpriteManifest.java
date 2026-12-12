import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public class SpriteManifest {
	static final Path SPRITES = Path.of("src/main/resources/assets/loki/textures/gui/sprites");
	static final Path TEXTURES = Path.of("src/main/resources/assets/loki/textures/gui");
	static final Path SRC = Path.of("src/main/java/br/com/crowrvo/loki");
	static final Path OUT = Path.of("docs/art-sprites.md");
	static final Pattern SCALING = Pattern.compile("\"type\"\\s*:\\s*\"(\\w+)\"(?:.*?\"border\"\\s*:\\s*(\\d+|\\{[^}]*}))?", Pattern.DOTALL);

	static final Map<String, String> GROUPS = new TreeMap<>(Map.ofEntries(
			Map.entry("bar_", "Barra inferior"), Map.entry("hotbar", "Hotbar"), Map.entry("hud_", "HUD"),
			Map.entry("icon_", "HUD"), Map.entry("menu_", "Ícones de menu"), Map.entry("inv_", "Inventário"),
			Map.entry("codex_", "Codex"), Map.entry("notice_", "Crônica"), Map.entry("hall/profile_card", "Perfis"),
			Map.entry("hall/crest_", "Perfis"), Map.entry("hall/pet_", "Salão: pets"), Map.entry("hall/icon", "Salão: ícones"),
			Map.entry("hall/", "Salão"), Map.entry("heart/forest", "HotF (Yggdrasil)"), Map.entry("heart/mountain", "HotM (Nidavellir)")));

	public static void main(String[] args) throws IOException {
		String code = readCode();
		Map<String, List<String>> byGroup = new TreeMap<>();
		int count = 0;
		try (Stream<Path> files = Files.walk(SPRITES)) {
			for (Path file : files.filter(f -> f.toString().endsWith(".png")).sorted().toList()) {
				String name = SPRITES.relativize(file).toString().replace('\\', '/').replaceAll("\\.png$", "");
				BufferedImage img = ImageIO.read(file.toFile());
				String scaling = scaling(file);
				String row = "| `" + name + "` | " + img.getWidth() + "x" + img.getHeight() + " | " + scaling + " | " + colors(img)
						+ " | " + (used(code, name) ? "" : "não achado no código") + " |";
				byGroup.computeIfAbsent(group(name), k -> new ArrayList<>()).add(row);
				count++;
			}
		}
		StringBuilder md = new StringBuilder("# Sprites do LOKI\n\n");
		md.append("Gerado por `java tools/SpriteManifest.java` (").append(count).append(" sprites de GUI). ");
		md.append("Tamanho = pixels da arte = pixels de GUI (1:1). Escala: `nine_slice` repete bordas e miolo em ciclo (nunca estica), ");
		md.append("`tile` repete inteiro, `fixo` = desenhado no tamanho nativo. Cores = cores distintas opacas. Regras em `docs/art-guide.md`.\n");
		for (var e : byGroup.entrySet()) {
			md.append("\n## ").append(e.getKey()).append("\n\n| Sprite | Tamanho | Escala | Cores | Obs. |\n|---|---|---|---|---|\n");
			e.getValue().forEach(r -> md.append(r).append('\n'));
		}
		md.append("\n## Texturas fora do atlas\n\n| Arquivo | Tamanho |\n|---|---|\n");
		try (Stream<Path> files = Files.walk(TEXTURES)) {
			for (Path file : files.filter(f -> f.toString().endsWith(".png") && !f.startsWith(SPRITES)).sorted().toList()) {
				BufferedImage img = ImageIO.read(file.toFile());
				md.append("| `").append(TEXTURES.relativize(file).toString().replace('\\', '/')).append("` | ")
						.append(img.getWidth()).append("x").append(img.getHeight()).append(" |\n");
			}
		}
		Files.writeString(OUT, md.toString());
		System.out.println(count + " sprites -> " + OUT);
	}

	static String group(String name) {
		String best = null;
		for (String prefix : GROUPS.keySet()) if (name.startsWith(prefix) && (best == null || prefix.length() > best.length())) best = prefix;
		if (best != null) return GROUPS.get(best);
		return name.endsWith("_small") ? "Glifos pequenos" : "Kit de UI";
	}

	static String scaling(Path png) throws IOException {
		Path meta = png.resolveSibling(png.getFileName() + ".mcmeta");
		if (!Files.exists(meta)) return "fixo";
		Matcher m = SCALING.matcher(Files.readString(meta));
		if (!m.find()) return "fixo";
		return m.group(2) != null ? m.group(1) + " " + m.group(2).replaceAll("\\s+", "") : m.group(1);
	}

	static int colors(BufferedImage img) {
		Set<Integer> set = new HashSet<>();
		for (int y = 0; y < img.getHeight(); y++) for (int x = 0; x < img.getWidth(); x++) {
			int c = img.getRGB(x, y);
			if (c >>> 24 > 0) set.add(c | 0xFF000000);
		}
		return set.size();
	}

	static String readCode() throws IOException {
		StringBuilder sb = new StringBuilder();
		try (Stream<Path> files = Files.walk(SRC)) {
			for (Path f : files.filter(f -> f.toString().endsWith(".java")).toList()) sb.append(Files.readString(f));
		}
		return sb.toString();
	}

	static boolean used(String code, String name) {
		if (code.contains("\"" + name + "\"") || code.contains("\"" + name.replaceFirst("^hall/", "") + "\"")) return true;
		String[] dynamic = {"menu_", "hall/icon", "hall/pet_", "hall/crest_", "hall/profile_card", "hall/banner", "heart/", "bar_button_",
				"inv_", "icon_", "codex_", "notice_", "button", "hotbar_", "_small"};
		for (String d : dynamic) if (name.startsWith(d) || name.endsWith(d)) return true;
		return false;
	}
}
