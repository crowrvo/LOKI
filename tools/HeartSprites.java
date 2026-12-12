import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayDeque;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public class HeartSprites {
	static final String OUT = "src/main/resources/assets/loki/textures/gui/sprites/heart";
	static final String BACKDROPS = "src/main/resources/assets/loki/textures/gui/heart";
	static final String[][] SHEETS = {
			{"forest", "seed", "leaf", "apple", "withered", "rune_locked", "rune", "rune_selected", "core_locked",
					"core", "stone", "stone_locked", "sprout", "oak_leaf", "apples", "squirrel", "raven"},
			{"mountain", "ore", "mithril", "gemstone", "glacite", "token", "maxed", "cracked", "rune_locked",
					"rune", "rune_selected", "core_locked", "core", "stone", "stone_locked", "lantern", "pickaxes"}};

	public static void main(String[] args) throws Exception {
		new File(OUT).mkdirs();
		new File(BACKDROPS).mkdirs();
		for (String[] sheet : SHEETS) {
			Files.copy(Path.of("art/raw/heart_" + sheet[0] + "_bg.png"), Path.of(BACKDROPS, sheet[0] + "_bg.png"), StandardCopyOption.REPLACE_EXISTING);
			BufferedImage img = ImageIO.read(new File("art/raw/heart_" + sheet[0] + ".png"));
			for (int i = 1; i < sheet.length; i++) {
				BufferedImage cell = img.getSubimage((i - 1) % 4 * 32, (i - 1) / 4 * 32, 32, 32);
				if (sheet[i].equals("raven")) unkey(cell);
				ImageIO.write(trim(despeck(cell)), "png", new File(OUT, sheet[0] + "_" + sheet[i] + ".png"));
			}
		}
	}

	static void unkey(BufferedImage img) {
		for (int y = 0; y < img.getHeight(); y++) for (int x = 0; x < img.getWidth(); x++) {
			int c = img.getRGB(x, y), r = c >> 16 & 0xFF, g = c >> 8 & 0xFF, b = c & 0xFF;
			if (g > 100 && g > r * 2 && g > b * 2) img.setRGB(x, y, 0);
		}
	}

	static BufferedImage despeck(BufferedImage src) {
		int w = src.getWidth(), h = src.getHeight();
		BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		boolean[] seen = new boolean[w * h];
		for (int start = 0; start < w * h; start++) {
			if (seen[start] || src.getRGB(start % w, start / w) >>> 24 == 0) continue;
			var part = new java.util.ArrayList<Integer>();
			var queue = new ArrayDeque<Integer>();
			queue.add(start);
			seen[start] = true;
			while (!queue.isEmpty()) {
				int p = queue.poll(), x = p % w, y = p / w;
				part.add(p);
				for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
					int nx = x + d[0], ny = y + d[1], n = ny * w + nx;
					if (nx < 0 || ny < 0 || nx >= w || ny >= h || seen[n] || src.getRGB(nx, ny) >>> 24 == 0) continue;
					seen[n] = true;
					queue.add(n);
				}
			}
			if (part.size() >= 8) for (int p : part) out.setRGB(p % w, p / w, src.getRGB(p % w, p / w));
		}
		return out;
	}

	static BufferedImage trim(BufferedImage src) {
		int x0 = src.getWidth(), y0 = src.getHeight(), x1 = -1, y1 = -1;
		for (int y = 0; y < src.getHeight(); y++) for (int x = 0; x < src.getWidth(); x++) if (src.getRGB(x, y) >>> 24 != 0) {
			x0 = Math.min(x0, x);
			y0 = Math.min(y0, y);
			x1 = Math.max(x1, x);
			y1 = Math.max(y1, y);
		}
		return src.getSubimage(x0, y0, x1 - x0 + 1, y1 - y0 + 1);
	}
}
