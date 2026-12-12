import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Font {
	static final int CELL = 8, COLUMNS = 16, BASELINE = 6;

	public static void main(String[] args) throws Exception {
		Map<Character, List<String>> glyphs = new LinkedHashMap<>();
		Character current = null;
		for (String line : Files.readAllLines(Path.of("art/font.txt"))) {
			if (line.startsWith("#") && current == null || line.isBlank()) {
				current = null;
				continue;
			}
			if (current == null) {
				current = line.charAt(0);
				glyphs.put(current, new ArrayList<>());
			} else glyphs.get(current).add(line);
		}

		int rows = (glyphs.size() + COLUMNS - 1) / COLUMNS;
		BufferedImage img = new BufferedImage(COLUMNS * CELL, rows * CELL, BufferedImage.TYPE_INT_ARGB);
		StringBuilder json = new StringBuilder("{\n\t\"providers\": [\n\t\t{\n\t\t\t\"type\": \"bitmap\",\n\t\t\t\"file\": \"loki:font/norse.png\",\n\t\t\t\"ascent\": 7,\n\t\t\t\"height\": 8,\n\t\t\t\"chars\": [\n");
		List<Character> chars = new ArrayList<>(glyphs.keySet());
		for (int r = 0; r < rows; r++) {
			StringBuilder row = new StringBuilder();
			for (int c = 0; c < COLUMNS; c++) {
				int i = r * COLUMNS + c;
				if (i >= chars.size()) {
					row.append("\\u0000");
					continue;
				}
				char ch = chars.get(i);
				List<String> g = glyphs.get(ch);
				if (g.size() > BASELINE + 1 || g.stream().anyMatch(s -> s.length() >= CELL)) throw new IllegalStateException("glyph too big: " + ch);
				int top = BASELINE + 1 - g.size();
				for (int y = 0; y < g.size(); y++)
					for (int x = 0; x < g.get(y).length(); x++)
						if (g.get(y).charAt(x) == '#') img.setRGB(c * CELL + x, r * CELL + top + y, 0xFFFFFFFF);
				row.append(ch == '"' || ch == '\\' ? "\\" + ch : String.valueOf(ch));
			}
			json.append("\t\t\t\t\"").append(row).append(r + 1 < rows ? "\",\n" : "\"\n");
		}
		json.append("\t\t\t]\n\t\t},\n\t\t{\n\t\t\t\"type\": \"reference\",\n\t\t\t\"id\": \"minecraft:default\"\n\t\t}\n\t]\n}\n");

		Path assets = Path.of("src/main/resources/assets/loki");
		Files.createDirectories(assets.resolve("textures/font"));
		Files.createDirectories(assets.resolve("font"));
		ImageIO.write(img, "png", assets.resolve("textures/font/norse.png").toFile());
		Files.writeString(assets.resolve("font/norse.json"), json);
		System.out.println(glyphs.size() + " glyphs");
	}
}
