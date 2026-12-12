import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Icons {
	static final Path OUT = Path.of("src/main/resources/assets/loki/textures/gui/sprites");
	static final Map<Character, Integer> PALETTE = Map.ofEntries(
			Map.entry('k', 0xFF1A1008), Map.entry('g', 0xFFE0A82E), Map.entry('G', 0xFFFFD866), Map.entry('d', 0xFF8A5A14),
			Map.entry('w', 0xFF6B4423), Map.entry('W', 0xFF8F5F33), Map.entry('b', 0xFF3F2614),
			Map.entry('s', 0xFF9AA4AD), Map.entry('S', 0xFFD6DDE3), Map.entry('i', 0xFF5A6168),
			Map.entry('r', 0xFFC8283C), Map.entry('R', 0xFFFF6A6A),
			Map.entry('c', 0xFF35C8D8), Map.entry('C', 0xFFAEF6FF), Map.entry('n', 0xFF1F6A8A),
			Map.entry('e', 0xFF2FB34A), Map.entry('E', 0xFF8CF08C), Map.entry('o', 0xFF1A6B2A),
			Map.entry('l', 0xFF8B5A2B), Map.entry('L', 0xFFB07A40),
			Map.entry('f', 0xFF7A7A7A), Map.entry('F', 0xFFC8C8C8), Map.entry('h', 0xFFE8DCC0), Map.entry('y', 0xFFFFF3A0),
			Map.entry('p', 0xFFD84FC8), Map.entry('P', 0xFFFFA8F0), Map.entry('m', 0xFF7A2470),
			Map.entry('q', 0xFFC8703A), Map.entry('Q', 0xFFF4A878), Map.entry('u', 0xFF7A3A18));

	public static void main(String[] args) throws Exception {
		Map<String, BufferedImage> sprites = parse(Files.readAllLines(Path.of("art/icons.txt")));
		for (var e : sprites.entrySet()) {
			String name = e.getKey().endsWith("_small") || e.getKey().startsWith("hall/") ? e.getKey() : "menu_" + e.getKey();
			ImageIO.write(e.getValue(), "png", OUT.resolve(name + ".png").toFile());
		}
		sprites.putAll(generated());
		for (var e : sprites.entrySet()) {
			if (!e.getKey().endsWith("_small") && !e.getKey().startsWith("hall/") && !e.getKey().matches("(coin|bits)(_large)?")) ImageIO.write(e.getValue(), "png", OUT.resolve("menu_" + e.getKey() + ".png").toFile());
		}
		preview(sprites);
		bar();
	}

	static final Map<String, List<String>> SHEETS = Map.of(
			"icons", List.of("skyblock_menu", "character", "journal", "social", "skills", "collections", "pets", "storage",
					"wardrobe", "equipment", "heart_of_the_mountain", "calendar", "bazaar", "auction_house", "coin", "bits"),
			"icons2", List.of("heart_of_the_forest", "garden", "dungeons", "slayer", "fishing", "rift", "crimson_isle", "museum",
					"bestiary", "accessory_bag", "quiver", "fast_travel", "settings", "trades", "essence", "minions"));

	static Map<String, BufferedImage> generated() throws Exception {
		Map<String, BufferedImage> out = new LinkedHashMap<>();
		for (var sheetNames : SHEETS.entrySet()) {
			List<String> names = sheetNames.getValue();
			for (int size : new int[]{16, 24}) {
				File file = new File("art/raw/" + sheetNames.getKey() + "_" + size + ".png");
				if (!file.exists()) continue;
				BufferedImage sheet = ImageIO.read(file);
				for (int i = 0; i < names.size(); i++) {
					BufferedImage icon = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
					icon.getGraphics().drawImage(sheet.getSubimage(i % 4 * size, i / 4 * size, size, size), 0, 0, null);
					out.put(size == 16 ? names.get(i) : names.get(i) + "_large", icon);
				}
			}
		}
		return out;
	}

	static Map<String, BufferedImage> parse(List<String> lines) {
		Map<String, BufferedImage> out = new LinkedHashMap<>();
		String name = null;
		List<String> rows = new ArrayList<>();
		for (String raw : lines) {
			String line = raw.stripTrailing();
			if (line.startsWith("#")) continue;
			if (line.isEmpty()) {
				if (name != null) out.put(name, image(name, rows));
				name = null;
				rows = new ArrayList<>();
			} else if (name == null) {
				name = line;
			} else {
				rows.add(line);
			}
		}
		if (name != null) out.put(name, image(name, rows));
		return out;
	}

	static BufferedImage image(String name, List<String> rows) {
		int w = rows.getFirst().length();
		BufferedImage img = new BufferedImage(w, rows.size(), BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < rows.size(); y++) {
			String row = rows.get(y);
			if (row.length() != w) throw new IllegalArgumentException(name + " row " + y + " is " + row.length() + " wide, expected " + w);
			for (int x = 0; x < w; x++) {
				char c = row.charAt(x);
				if (c == '.') continue;
				Integer argb = PALETTE.get(c);
				if (argb == null) throw new IllegalArgumentException(name + ": unknown colour '" + c + "'");
				img.setRGB(x, y, argb);
			}
		}
		return img;
	}

	static void bar() throws Exception {
		File file = new File("art/raw/bar.png");
		if (!file.exists()) return;
		BufferedImage sheet = ImageIO.read(file);
		BufferedImage housing = clean(sheet.getSubimage(9, 3, 238, 43));
		int mid = housing.getWidth() / 2 + 30, wellTop = -1, wellBottom = -1;
		for (int y = 0; y < housing.getHeight(); y++) {
			if (dark(housing.getRGB(mid, y))) {
				if (wellTop < 0) wellTop = y;
				wellBottom = y;
			}
		}
		int extra = Math.max(0, 22 - (wellBottom - wellTop + 1)), row = (wellTop + wellBottom) / 2;
		BufferedImage grown = new BufferedImage(housing.getWidth(), housing.getHeight() + extra, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < grown.getHeight(); y++) {
			int src = y <= row ? y : y <= row + extra ? row : y - extra;
			for (int x = 0; x < housing.getWidth(); x++) grown.setRGB(x, y, housing.getRGB(x, src));
		}
		int wellLeft = 0, wellRight = 0;
		for (int x = 0; x < housing.getWidth(); x++) if (dark(housing.getRGB(x, row))) { if (wellLeft == 0) wellLeft = x; wellRight = x; }
		System.out.println("housing " + grown.getWidth() + "x" + grown.getHeight() + " well x " + wellLeft + ".." + wellRight + " y " + wellTop + ".." + (wellBottom + extra));
		write(grown, "bar_housing");

		BufferedImage wing = hollow(clean(sheet.getSubimage(134, 53, 118, 24)), 59, 12);
		write(wing, "bar_wing_right");
		write(mirror(wing), "bar_wing_left");
		for (String side : List.of("left", "right")) {
			int inner = 15, outer = 30;
			int l = side.equals("right") ? inner : outer, r = side.equals("right") ? outer : inner;
			Files.writeString(OUT.resolve("bar_wing_" + side + ".png.mcmeta"), "{\"gui\":{\"scaling\":{\"type\":\"nine_slice\",\"width\":118,\"height\":24,"
					+ "\"border\":{\"left\":" + l + ",\"top\":11,\"right\":" + r + ",\"bottom\":11},\"stretch_inner\":false}}}\n");
		}
		int[][] buttons = {{9, 80, 38, 38}, {79, 88, 25, 25}, {137, 89, 20, 22}};
		String[] sizes = {"large", "medium", "small"};
		for (int i = 0; i < 3; i++) {
			int[] b = buttons[i];
			write(clean(sheet.getSubimage(b[0], b[1], b[2], b[3])), "bar_button_" + sizes[i]);
			write(clean(sheet.getSubimage(b[0], b[1] + 41, b[2], b[3])), "bar_button_" + sizes[i] + "_on");
		}
	}

	static boolean dark(int argb) {
		int r = (argb >> 16) & 255, g = (argb >> 8) & 255, b = argb & 255;
		return argb >>> 24 != 0 && Math.min(r, Math.min(g, b)) >= 20 && Math.max(r, Math.max(g, b)) < 48 && Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) < 8;
	}

	static BufferedImage clean(BufferedImage src) {
		BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < src.getHeight(); y++) {
			for (int x = 0; x < src.getWidth(); x++) {
				int v = src.getRGB(x, y), r = (v >> 16) & 255, g = (v >> 8) & 255, b = v & 255;
				if (g > r + 16 && g > b + 16) v = 0;
				out.setRGB(x, y, v);
			}
		}
		return out;
	}

	static BufferedImage mirror(BufferedImage src) {
		BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < src.getHeight(); y++) for (int x = 0; x < src.getWidth(); x++) out.setRGB(src.getWidth() - 1 - x, y, src.getRGB(x, y));
		return out;
	}

	static void write(BufferedImage img, String name) throws Exception {
		ImageIO.write(img, "png", OUT.resolve(name + ".png").toFile());
	}

	static void preview(Map<String, BufferedImage> sprites) throws Exception {
		int scale = 6, cell = 26 * scale, cols = 8, rows = (sprites.size() + cols - 1) / cols;
		BufferedImage out = new BufferedImage(cols * cell, rows * cell, BufferedImage.TYPE_INT_ARGB);
		int i = 0;
		for (BufferedImage img : sprites.values()) {
			int ox = (i % cols) * cell + scale, oy = (i / cols) * cell + scale;
			for (int y = 0; y < cell; y++) for (int x = 0; x < cell; x++) out.setRGB((i % cols) * cell + x, (i / cols) * cell + y, 0xFF4A2F18);
			for (int y = 0; y < img.getHeight() * scale; y++) {
				for (int x = 0; x < img.getWidth() * scale; x++) {
					int argb = img.getRGB(x / scale, y / scale);
					if (argb >>> 24 != 0) out.setRGB(ox + x, oy + y, argb);
				}
			}
			i++;
		}
		new File("art/px").mkdirs();
		ImageIO.write(out, "png", new File("art/px/icons_preview.png"));
	}

	static BufferedImage hollow(BufferedImage img, int x, int y) {
		java.util.ArrayDeque<int[]> queue = new java.util.ArrayDeque<>();
		queue.add(new int[]{x, y});
		while (!queue.isEmpty()) {
			int[] p = queue.poll();
			if (p[0] < 0 || p[1] < 0 || p[0] >= img.getWidth() || p[1] >= img.getHeight()) continue;
			int c = img.getRGB(p[0], p[1]);
			if (c >>> 24 != 255 || Math.max(c >> 16 & 255, Math.max(c >> 8 & 255, c & 255)) >= 60) continue;
			img.setRGB(p[0], p[1], 0);
			queue.add(new int[]{p[0] + 1, p[1]});
			queue.add(new int[]{p[0] - 1, p[1]});
			queue.add(new int[]{p[0], p[1] + 1});
			queue.add(new int[]{p[0], p[1] - 1});
		}
		return img;
	}
}
